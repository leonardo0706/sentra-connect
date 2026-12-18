package br.com.sentraconnect.demo;
import android.content.Context;
import android.os.Build;
import android.util.Log;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
/** Persistent, local-only Android Auto startup diagnostics. No OBD data recorded. */
public final class AaDiagnostics {
 private static final String FILE="aa_diagnostics.txt";
 private AaDiagnostics(){}
 public static synchronized void record(Context context,String event){
  try{
   File file=new File(context.getFilesDir(),FILE);
   if(file.exists()&&file.length()>48000){
    FileInputStream in=new FileInputStream(file);byte[] bytes=new byte[(int)Math.min(file.length(),48000)];int n=in.read(bytes);in.close();
    String s=n>0?new String(bytes,0,n,"UTF-8"):"";
    FileOutputStream out=new FileOutputStream(file,false);out.write(s.substring(Math.max(0,s.length()-20000)).getBytes("UTF-8"));out.close();
   }
   String line=new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS",Locale.US).format(new Date())+" | "+event+"\n";
   FileOutputStream out=new FileOutputStream(file,true);out.write(line.getBytes("UTF-8"));out.close();
   Log.i("SentraAA",event);
  }catch(Exception e){Log.e("SentraAA","Cannot save diagnostic",e);}
 }
 public static void failure(Context c,String where,Throwable t){
  StringWriter w=new StringWriter();t.printStackTrace(new PrintWriter(w));record(c,where+" | "+w.toString());
 }
 public static String report(Context c){
  try{
   File file=new File(c.getFilesDir(),FILE);
   if(!file.exists())return "Nenhum evento registrado. Abra o Sentra Connect pelo Android Auto e tente novamente.";
   ByteArrayOutputStream b=new ByteArrayOutputStream();FileInputStream in=new FileInputStream(file);
   byte[] chunk=new byte[4096];int n;while((n=in.read(chunk))!=-1)b.write(chunk,0,n);in.close();
   return "Sentra Connect AA diagnostic\nAndroid "+Build.VERSION.RELEASE+" (SDK "+Build.VERSION.SDK_INT+")\nModelo "+Build.MODEL+"\n\n"+b.toString("UTF-8");
  }catch(Exception e){return "Erro ao ler diagnóstico: "+e;}
 }
 public static void clear(Context c){new File(c.getFilesDir(),FILE).delete();}
}