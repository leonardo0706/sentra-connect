package br.com.sentraconnect.demo;
import android.app.Application;
import android.content.Context;
import android.util.Log;
import java.io.File;
/** Android 14+ dynamically loaded car SDK files must be read-only before loading. */
public final class SentraApp extends Application {
 @Override public void onCreate(){
  super.onCreate();
  AaDiagnostics.record(this,"Application.onCreate");
  final Thread.UncaughtExceptionHandler previous=Thread.getDefaultUncaughtExceptionHandler();
  Thread.setDefaultUncaughtExceptionHandler((thread,error)->{
   AaDiagnostics.failure(this,"Uncaught exception in "+thread.getName(),error);
   if(previous!=null)previous.uncaughtException(thread,error);
  });
  File dir=getDir("car_sdk_impl",Context.MODE_PRIVATE);
  File[] files=dir.listFiles();
  if(files==null)return;
  for(File f:files){
   File[] children=f.isDirectory()?f.listFiles():null;
   if(children!=null)for(File child:children)if(!child.setReadOnly())Log.w("SentraAA","Could not mark readonly: "+child.getName());
   if(!f.setReadOnly())Log.w("SentraAA","Could not mark readonly: "+f.getName());
  }
 }
}