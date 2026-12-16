package br.com.sentraconnect.demo;
import android.bluetooth.*;
import java.io.*;
import java.util.UUID;
import android.os.SystemClock;
class ObdLink extends Thread {
 final BluetoothDevice device; volatile BluetoothSocket socket; volatile boolean stopped=false;
 volatile String status="Conectando"; volatile double speed=Double.NaN,rpm=Double.NaN,temp=Double.NaN,volts=Double.NaN; volatile long updated=0;
 ObdLink(BluetoothDevice d){device=d;}
 boolean fresh(){return !stopped&&updated>0&&SystemClock.elapsedRealtime()-updated<6000;}
 void close(){stopped=true;BluetoothSocket s=socket;if(s!=null)try{s.close();}catch(IOException ignored){}interrupt();}
 String cmd(String command)throws IOException{
 BluetoothSocket s=socket;OutputStream out=s.getOutputStream();InputStream in=s.getInputStream();out.write((command+"\r").getBytes(java.nio.charset.StandardCharsets.US_ASCII));out.flush();
 StringBuilder b=new StringBuilder();long deadline=SystemClock.elapsedRealtime()+4000;
 while(!stopped&&SystemClock.elapsedRealtime()<deadline){if(in.available()>0){int ch=in.read();if(ch<0)throw new IOException("EOF");if(ch=='>')return b.toString();if(b.length()>4096)throw new IOException("Resposta longa");b.append((char)ch);}else try{Thread.sleep(20);}catch(InterruptedException e){throw new IOException(e);}}
 throw new IOException("Timeout");
 }
 double pid(String id,int bytes,double divisor,int offset)throws IOException{
 String response=cmd("01"+id);for(String line:response.split("[\\r\\n]+")){String hex=line.replaceAll("\\s","").toUpperCase(java.util.Locale.US);String prefix="41"+id; if(hex.startsWith(prefix)&&hex.length()>=4+bytes*2){try{return Integer.parseInt(hex.substring(4,4+bytes*2),16)/divisor+offset;}catch(NumberFormatException ignored){}}}return Double.NaN;
 }
 public void run(){try{socket=device.createRfcommSocketToServiceRecord(UUID.fromString("00001101-0000-1000-8000-00805F9B34FB"));if(stopped){socket.close();return;}socket.connect();if(stopped)return;cmd("ATZ");cmd("ATE0");cmd("ATL0");cmd("ATS0");cmd("ATH0");cmd("ATSP0");status="Conectado";while(!stopped){speed=pid("0D",1,1,0);rpm=pid("0C",2,4,0);temp=pid("05",1,1,-40);String v=cmd("ATRV").trim();try{volts=Double.parseDouble(v.replace("V","").trim());}catch(NumberFormatException e){volts=Double.NaN;}updated=SystemClock.elapsedRealtime();status=Double.isNaN(speed)&&Double.isNaN(rpm)&&Double.isNaN(temp)?"Sem dados ECU":"Conectado";Thread.sleep(500);}}catch(Exception e){if(!stopped)status="Falha de conexão";}finally{close();}}
}
