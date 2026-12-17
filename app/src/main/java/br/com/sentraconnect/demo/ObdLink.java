package br.com.sentraconnect.demo;
import android.bluetooth.*;
import java.io.*;
import java.util.UUID;
import android.os.SystemClock;
import java.util.Locale;
class ObdLink extends Thread {
 final BluetoothDevice device; volatile BluetoothSocket socket; volatile boolean stopped=false;
 volatile String status="Conectando",stage="Bluetooth"; volatile double speed=Double.NaN,rpm=Double.NaN,temp=Double.NaN,volts=Double.NaN; volatile long updated=0;
 final java.util.ArrayDeque<String> log=new java.util.ArrayDeque<>();
 ObdLink(BluetoothDevice d){device=d;}
 synchronized void note(String s){if(log.size()>=60)log.removeFirst();log.addLast(s);}
 synchronized String report(){return "Estado: "+status+"\nEtapa: "+stage+"\n\n"+String.join("\n",log);}
 boolean fresh(){return !stopped&&updated>0&&SystemClock.elapsedRealtime()-updated<6000;}
 void disconnectSocket(){BluetoothSocket s=socket;if(s!=null)try{s.close();}catch(IOException ignored){}}
 void close(){stopped=true;disconnectSocket();interrupt();}
 String cmd(String command)throws IOException{
 BluetoothSocket s=socket;OutputStream out=s.getOutputStream();InputStream in=s.getInputStream();out.write((command+"\r").getBytes(java.nio.charset.StandardCharsets.US_ASCII));out.flush();
 StringBuilder b=new StringBuilder();long deadline=SystemClock.elapsedRealtime()+("0100".equals(command)?15000:5000);
 while(!stopped&&SystemClock.elapsedRealtime()<deadline){if(in.available()>0){int ch=in.read();if(ch<0)throw new IOException("EOF");if(ch=='>'){String result=b.toString();note(command+" → "+result.trim().replaceAll("[\\r\\n]+"," / "));return result;}if(b.length()>4096)throw new IOException("Resposta longa");b.append((char)ch);}else try{Thread.sleep(20);}catch(InterruptedException e){throw new IOException(e);}}
 throw new IOException("Timeout "+command);
 }
 static double parse(String response,String id,int bytes,double divisor,int offset){
 for(String line:response.split("[\\r\\n]+")){String hex=line.replaceAll("\\s","").toUpperCase(Locale.US);String prefix="41"+id;if(hex.startsWith(prefix)&&hex.length()>=4+bytes*2){try{return Long.parseLong(hex.substring(4,4+bytes*2),16)/divisor+offset;}catch(NumberFormatException ignored){}}}return Double.NaN;
 }
 static String selfTest(){boolean[] checks={parse("41 0D 38","0D",1,1,0)==56,parse("410C1F40","0C",2,4,0)==2000,parse("410582","05",1,1,-40)==90,Double.isNaN(parse("NO DATA","0D",1,1,0)),Double.isNaN(parse("410C1F","0C",2,4,0)),parse("SEARCHING...\r410D38","0D",1,1,0)==56};String[] labels={"Velocidade 56 km/h","RPM 2000","Motor 90 °C","Sem dados","Resposta truncada","Resposta com SEARCHING"};StringBuilder out=new StringBuilder();int pass=0;for(int i=0;i<checks.length;i++){if(checks[i])pass++;out.append(checks[i]?"OK: ":"FALHA: ").append(labels[i]).append("\n");}return pass+"/"+checks.length+" testes aprovados\n\n"+out;}
 double pid(String id,int bytes,double divisor,int offset)throws IOException{return parse(cmd("01"+id),id,bytes,divisor,offset);}
 boolean supports(long mask,int pid){return (mask&(1L<<(32-pid)))!=0;}
 public void run(){int failures=0;while(!stopped&&failures<3){try{
 stage="Bluetooth";status="Conectando";note("Tentativa "+(failures+1));socket=device.createRfcommSocketToServiceRecord(UUID.fromString("00001101-0000-1000-8000-00805F9B34FB"));if(stopped){disconnectSocket();return;}
 final BluetoothSocket pending=socket;java.util.concurrent.ScheduledExecutorService timer=java.util.concurrent.Executors.newSingleThreadScheduledExecutor();try{timer.schedule(()->{try{pending.close();}catch(IOException ignored){}},12,java.util.concurrent.TimeUnit.SECONDS);pending.connect();}finally{timer.shutdownNow();}
 if(stopped)return;stage="ELM327";status="Inicializando";cmd("ATZ");cmd("ATE0");cmd("ATL0");cmd("ATS0");cmd("ATH0");cmd("ATSP0");String version=cmd("ATI");note("Versão informada: "+version.trim());
 stage="ECU";status="Consultando ECU";double raw=parse(cmd("0100"),"00",4,1,0);if(Double.isNaN(raw))throw new IOException("ECU sem resposta válida ao PID 00");long mask=(long)raw;note("PIDs 01–20: "+Long.toHexString(mask));note("Protocolo: "+cmd("ATDP").trim());
 while(!stopped){speed=supports(mask,13)?pid("0D",1,1,0):Double.NaN;rpm=supports(mask,12)?pid("0C",2,4,0):Double.NaN;temp=supports(mask,5)?pid("05",1,1,-40):Double.NaN;String v=cmd("ATRV").trim();try{volts=Double.parseDouble(v.replace("V","").trim());}catch(NumberFormatException e){volts=Double.NaN;}if(Double.isNaN(speed)&&Double.isNaN(rpm)&&Double.isNaN(temp))throw new IOException("Sem dados dos PIDs principais");updated=SystemClock.elapsedRealtime();status="Conectado";failures=0;Thread.sleep(500);}
 }catch(Exception e){updated=0;if(!stopped){failures++;note(stage+": "+e.getClass().getSimpleName()+" "+e.getMessage());status=failures<3?"Reconectando":"Falha "+stage;}}finally{disconnectSocket();}if(!stopped&&failures<3)try{Thread.sleep(2000);}catch(InterruptedException e){break;}}}
}
