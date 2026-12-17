package br.com.sentraconnect.demo;
import android.bluetooth.*;
import java.io.*;
import java.util.UUID;
import android.os.SystemClock;
import java.util.Locale;
class ObdLink extends Thread {
 final BluetoothDevice device; volatile BluetoothSocket socket; volatile boolean stopped=false;
 volatile String status="Conectando",stage="Bluetooth"; volatile double speed=Double.NaN,rpm=Double.NaN,temp=Double.NaN,volts=Double.NaN; volatile long updated=0;
 static final int[] IDS={4,15,16,17,47,66,6,7,14,11};
 static final String[] LABELS={"Carga do motor","Ar de admissão","Fluxo MAF","Posição da borboleta","Combustível","Tensão ECU","STFT banco 1","LTFT banco 1","Avanço ignição","Pressão coletor"};
 static final String[] UNITS={"%","°C","g/s","%","%","V","%","%","°","kPa"};
 final java.util.concurrent.ConcurrentHashMap<Integer,Reading> readings=new java.util.concurrent.ConcurrentHashMap<>();
 static class Reading {final double value;final long time;Reading(double v){value=v;time=SystemClock.elapsedRealtime();}}
 volatile long mask1=0,mask2=0,mask3=0;volatile boolean discovered=false;
 boolean available(int id){return discovered&&supports(id<=32?mask1:id<=64?mask2:mask3,((id-1)%32)+1);}
 double value(int id){Reading r=readings.get(id);return fresh()&&r!=null&&SystemClock.elapsedRealtime()-r.time<30000?r.value:Double.NaN;}
 static double decode(String response,int id){String h=String.format(Locale.US,"%02X",id);switch(id){case 4:case 17:case 47:return parse(response,h,1,255.0/100,0);case 15:return parse(response,h,1,1,-40);case 16:return parse(response,h,2,100,0);case 66:return parse(response,h,2,1000,0);case 6:case 7:return (parse(response,h,1,1,0)-128)*100/128;case 14:return parse(response,h,1,2,-64);case 11:return parse(response,h,1,1,0);default:return Double.NaN;}}
 void extra(int id)throws IOException{if(available(id))readings.put(id,new Reading(decode(cmd(String.format(Locale.US,"01%02X",id)),id)));}
 volatile boolean cvtRequested=false,cvtBusy=false;
 volatile String cvtResult=null;
 synchronized boolean requestCvt(){if(stopped||!fresh()||dtcBusy||cvtBusy)return false;cvtResult=null;cvtBusy=true;cvtRequested=true;return true;}
 void readCvt() {
 StringBuilder b=new StringBuilder("CVT • verificação experimental, somente leitura\nData: "+new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm:ss",new Locale("pt","BR")).format(new java.util.Date())+"\n");
 try{
  String[] commands={"ATI","ATDP","ATDPN","0105"};
  String[] labels={"Identificação ELM327","Protocolo ativo","Código do protocolo","Temperatura do motor (controle OBD2, NÃO CVT)"};
  for(int i=0;i<commands.length;i++){
   String raw=cmd(commands[i]);b.append(labels[i]).append(": ").append(raw.trim().replaceAll("[\\r\\n]+"," / ")).append("\n");
   if(i==3){double t=parse(raw,"05",1,1,-40);b.append("Motor: ").append(Double.isNaN(t)?"sem leitura válida":String.format(Locale.US,"%.1f °C",t)).append("\n");}
  }
  b.append("\nTemperatura CVT: INDISPONÍVEL (nenhum comando Nissan validado nesta versão).\n");
  b.append("A comunicação OBD2 com o motor NÃO confirma acesso ao módulo CVT.\n");
  b.append("Não foram enviados comandos de escrita, reset ou calibração.\n");
 }catch(Exception e){b.append("\nVerificação incompleta: ").append(e.getClass().getSimpleName()).append(" ").append(e.getMessage());}
 finally{cvtResult=b.toString();cvtBusy=false;}
 }
 volatile boolean dtcRequested=false;
 volatile String dtcResult=null;
 volatile boolean dtcBusy=false;
 synchronized boolean requestDtc(){if(stopped||!fresh()||dtcBusy)return false;dtcResult=null;dtcBusy=true;dtcRequested=true;return true;}
 void readDtc() throws IOException {
 StringBuilder report=new StringBuilder("Leitura real • somente consulta\nData: "+new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm:ss",new Locale("pt","BR")).format(new java.util.Date())+"\n");
 try {
 String protocol=cmd("ATDPN").trim();report.append("Protocolo: ").append(protocol).append("\n");
 String[] commands={"03","07","0A","0101","0902"};
 String[] names={"Confirmadas","Pendentes","Permanentes","MIL / contagem","VIN (resposta bruta para validação)"};
 for(int i=0;i<commands.length;i++){
 String raw=cmd(commands[i]);report.append("\n").append(names[i]).append(": ").append(raw.trim().replaceAll("[\\r\\n]+"," / ")).append("\n");
 if(i<3)report.append(decodeRealDtc(raw,commands[i],protocol)).append("\n");
 else if(i==3) {double v=parse(raw,"01",1,1,0);if(!Double.isNaN(v))report.append("MIL: ").append(((int)v&128)!=0?"ligada":"desligada").append("; contagem ECU: ").append((int)v&127).append("\n");else report.append("MIL indisponível; não presumir luz apagada.\n");} else report.append("VIN ainda não decodificado automaticamente; compare a resposta bruta.\n");
 }
 }catch(IOException e){report.append("\nLeitura interrompida: ").append(e.getMessage());throw e;}
 finally{dtcResult=report.toString();dtcBusy=false;}
 }
 static String decodeRealDtc(String raw,String command,String protocol){
 String p=protocol.trim().toUpperCase(Locale.US);if(p.startsWith("A")&&p.length()>1)p=p.substring(1);
 boolean can=p.matches("[6789A]"),legacy=p.matches("[1-5]");
 if(!can&&!legacy)return "Protocolo não interpretado; verificar resposta bruta.";
 String prefix=String.format(Locale.US,"%02X",Integer.parseInt(command,16)+64);
 java.util.LinkedHashSet<String> codes=new java.util.LinkedHashSet<>();boolean valid=false,uncertain=false;
 for(String line:raw.split("[\\r\\n]+")){
 String h=line.replaceAll("\\s","").toUpperCase(Locale.US);
 if(h.isEmpty()||h.equals(command))continue;
 if(!h.startsWith(prefix)||!h.matches("[0-9A-F]+")){uncertain=true;continue;}
 String data=h.substring(2);int count;
 if(can){if(data.length()<2){uncertain=true;continue;}count=Integer.parseInt(data.substring(0,2),16);data=data.substring(2);if(data.length()<count*4||!data.substring(count*4).matches("(00)*")){uncertain=true;continue;}}
 else {if(data.length()%4!=0){uncertain=true;continue;}count=data.length()/4;}
 valid=true;
 for(int i=0;i<count;i++){int v=Integer.parseInt(data.substring(i*4,i*4+4),16);if(v!=0)codes.add("PCBU".charAt(v>>>14)+String.format(Locale.US,"%04X",v&0x3fff));}
 }
 if(!valid)return "Sem resposta interpretável; não significa ausência de falhas.";
 return (codes.isEmpty()?"Nenhum código na resposta válida":String.join(", ",codes))+(uncertain?" • resposta parcial; verificar dados brutos.":"");
 }
 final java.util.ArrayDeque<String> log=new java.util.ArrayDeque<>();
 ObdLink(BluetoothDevice d){device=d;}
 synchronized void note(String s){if(log.size()>=60)log.removeFirst();log.addLast(s);}
 synchronized String report(){return "Estado: "+status+"\nEtapa: "+stage+"\n\n"+String.join("\n",log);}
 boolean fresh(){return !stopped&&updated>0&&SystemClock.elapsedRealtime()-updated<6000;}
 void disconnectSocket(){BluetoothSocket s=socket;if(s!=null)try{s.close();}catch(IOException ignored){}}
 void close(){stopped=true;dtcRequested=false;dtcBusy=false;cvtRequested=false;cvtBusy=false;disconnectSocket();interrupt();}
 String cmd(String command)throws IOException{
 BluetoothSocket s=socket;OutputStream out=s.getOutputStream();InputStream in=s.getInputStream();out.write((command+"\r").getBytes(java.nio.charset.StandardCharsets.US_ASCII));out.flush();
 StringBuilder b=new StringBuilder();long deadline=SystemClock.elapsedRealtime()+("0100".equals(command)?15000:5000);
 while(!stopped&&SystemClock.elapsedRealtime()<deadline){if(in.available()>0){int ch=in.read();if(ch<0)throw new IOException("EOF");if(ch=='>'){String result=b.toString();note(command+" → "+result.trim().replaceAll("[\\r\\n]+"," / "));return result;}if(b.length()>4096)throw new IOException("Resposta longa");b.append((char)ch);}else try{Thread.sleep(20);}catch(InterruptedException e){throw new IOException(e);}}
 throw new IOException("Timeout "+command);
 }
 static double parse(String response,String id,int bytes,double divisor,int offset){
 for(String line:response.split("[\\r\\n]+")){String hex=line.replaceAll("\\s","").toUpperCase(Locale.US);String prefix="41"+id;if(hex.startsWith(prefix)&&hex.length()>=4+bytes*2){try{return Long.parseLong(hex.substring(4,4+bytes*2),16)/divisor+offset;}catch(NumberFormatException ignored){}}}return Double.NaN;
 }
 static String selfTest(){boolean[] checks={parse("41 0D 38","0D",1,1,0)==56,parse("410C1F40","0C",2,4,0)==2000,parse("410582","05",1,1,-40)==90,Double.isNaN(parse("NO DATA","0D",1,1,0)),Double.isNaN(parse("410C1F","0C",2,4,0)),parse("SEARCHING...\r410D38","0D",1,1,0)==56,decode("4104FF",4)==100,decode("410F50",15)==40,decode("411003E8",16)==10,decode("412FFF",47)==100,decode("4142364C",66)==13.9,decode("410680",6)==0,Double.isNaN(decode("NO DATA",17))};String[] labels={"Velocidade 56 km/h","RPM 2000","Motor 90 °C","Sem dados","Resposta truncada","Resposta com SEARCHING","Carga 100%","Admissão 40 °C","MAF 10 g/s","Combustível 100%","ECU 13,9 V","STFT 0%","Sensor sem dados"};StringBuilder out=new StringBuilder();int pass=0;for(int i=0;i<checks.length;i++){if(checks[i])pass++;out.append(checks[i]?"OK: ":"FALHA: ").append(labels[i]).append("\n");}return pass+"/"+checks.length+" testes aprovados\n\n"+out;}
 double pid(String id,int bytes,double divisor,int offset)throws IOException{return parse(cmd("01"+id),id,bytes,divisor,offset);}
 boolean supports(long mask,int pid){return (mask&(1L<<(32-pid)))!=0;}
 public void run(){int failures=0;while(!stopped&&failures<3){try{
 stage="Bluetooth";status="Conectando";note("Tentativa "+(failures+1));socket=device.createRfcommSocketToServiceRecord(UUID.fromString("00001101-0000-1000-8000-00805F9B34FB"));if(stopped){disconnectSocket();return;}
 final BluetoothSocket pending=socket;java.util.concurrent.ScheduledExecutorService timer=java.util.concurrent.Executors.newSingleThreadScheduledExecutor();try{timer.schedule(()->{try{pending.close();}catch(IOException ignored){}},12,java.util.concurrent.TimeUnit.SECONDS);pending.connect();}finally{timer.shutdownNow();}
 if(stopped)return;stage="ELM327";status="Inicializando";cmd("ATZ");cmd("ATE0");cmd("ATL0");cmd("ATS0");cmd("ATH0");cmd("ATSP0");String version=cmd("ATI");note("Versão informada: "+version.trim());
 stage="ECU";status="Consultando ECU";double raw=parse(cmd("0100"),"00",4,1,0);if(Double.isNaN(raw))throw new IOException("ECU sem resposta válida ao PID 00");long mask=(long)raw;mask1=mask;mask2=0;mask3=0;readings.clear();discovered=false;if(supports(mask1,32)){double m=parse(cmd("0120"),"20",4,1,0);if(!Double.isNaN(m))mask2=(long)m;}if(supports(mask2,32)){double m=parse(cmd("0140"),"40",4,1,0);if(!Double.isNaN(m))mask3=(long)m;}discovered=true;int extraIndex=0;note("PIDs 01–20: "+Long.toHexString(mask));note("Protocolo: "+cmd("ATDP").trim());
 while(!stopped){speed=supports(mask,13)?pid("0D",1,1,0):Double.NaN;rpm=supports(mask,12)?pid("0C",2,4,0):Double.NaN;temp=supports(mask,5)?pid("05",1,1,-40):Double.NaN;String v=cmd("ATRV").trim();try{volts=Double.parseDouble(v.replace("V","").trim());}catch(NumberFormatException e){volts=Double.NaN;}if(Double.isNaN(speed)&&Double.isNaN(rpm)&&Double.isNaN(temp))throw new IOException("Sem dados dos PIDs principais");updated=SystemClock.elapsedRealtime();status="Conectado";failures=0;extra(IDS[extraIndex++%IDS.length]);if(dtcRequested){dtcRequested=false;readDtc();}if(cvtRequested){cvtRequested=false;readCvt();}Thread.sleep(250);}
 }catch(Exception e){updated=0;discovered=false;readings.clear();if(!stopped){failures++;note(stage+": "+e.getClass().getSimpleName()+" "+e.getMessage());status=failures<3?"Reconectando":"Falha "+stage;}}finally{disconnectSocket();}if(!stopped&&failures<3)try{Thread.sleep(2000);}catch(InterruptedException e){break;}}}
}
