package br.com.sentraconnect.demo;
import android.app.Activity;
import android.os.Bundle;
import android.graphics.*;
import android.view.*;
import android.app.AlertDialog;
import java.util.Locale;
public class MainActivity extends Activity {
 Dashboard dash;
 volatile boolean real=false;
 volatile String status="Desconectado";
 volatile ObdLink link;
 String previousLog="Nenhuma conexão iniciada.";
 void diagnostics(){ObdLink l=link;String report=l==null?previousLog:l.report();new AlertDialog.Builder(this).setTitle("Diagnóstico OBD2").setMessage(report).setNeutralButton("Copiar",(d,w)->{android.content.ClipboardManager cm=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);cm.setPrimaryClip(android.content.ClipData.newPlainText("Diagnóstico OBD2",report));}).setPositiveButton("Fechar",null).show();}
 void sensors(){
 android.widget.ScrollView scroll=new android.widget.ScrollView(this);android.widget.LinearLayout rows=new android.widget.LinearLayout(this);rows.setOrientation(1);rows.setPadding(24,12,24,12);scroll.addView(rows);
 AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Monitoramento técnico").setView(scroll).setPositiveButton("Fechar",null).create();
 android.os.Handler handler=new android.os.Handler(android.os.Looper.getMainLooper());Runnable refresh=new Runnable(){public void run(){if(!dialog.isShowing())return;rows.removeAllViews();ObdLink l=link;double[] demo={35,32,8.5,19,62,13.9,2,-3,12,45};for(int i=0;i<ObdLink.IDS.length;i++){int id=ObdLink.IDS[i];double v=real?(l==null?Double.NaN:l.value(id)):demo[i];String state=!real?"Simulado":l==null||!l.fresh()||!l.discovered?"Sem conexão/dados":!l.available(id)?"Não anunciado pela ECU":Double.isNaN(v)?"Aguardando leitura":"Leitura OBD2";android.widget.TextView tv=new android.widget.TextView(MainActivity.this);tv.setText(ObdLink.LABELS[i]+"   "+(Double.isNaN(v)?"—":String.format(new Locale("pt","BR"),"%.1f %s",v,ObdLink.UNITS[i]))+"\n"+state);tv.setTextSize(18);tv.setPadding(8,12,8,12);rows.addView(tv);}handler.postDelayed(this,1000);}};
 dialog.setOnDismissListener(d->handler.removeCallbacks(refresh));dialog.show();refresh.run();
 }
 void parserTest(){new AlertDialog.Builder(this).setTitle("Teste simulado — sem scanner").setMessage(ObdLink.selfTest()).setPositiveButton("OK",null).show();}
 void chooseDevice(){
 if(android.os.Build.VERSION.SDK_INT>=31 && checkSelfPermission("android.permission.BLUETOOTH_CONNECT")!=android.content.pm.PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{"android.permission.BLUETOOTH_CONNECT"},42);return;}
 android.bluetooth.BluetoothManager manager=getSystemService(android.bluetooth.BluetoothManager.class);
 android.bluetooth.BluetoothAdapter adapter=manager==null?null:manager.getAdapter();
 if(adapter==null||!adapter.isEnabled()){new AlertDialog.Builder(this).setMessage("Ative o Bluetooth nas configurações do Android.").setPositiveButton("OK",null).show();return;}
 java.util.ArrayList<android.bluetooth.BluetoothDevice> devices=new java.util.ArrayList<>(adapter.getBondedDevices());
 if(devices.isEmpty()){new AlertDialog.Builder(this).setMessage("Pareie o ELM327 nas configurações Bluetooth do Android primeiro.").setPositiveButton("OK",null).show();return;}
 String[] names=new String[devices.size()];for(int i=0;i<names.length;i++)names[i]=devices.get(i).getName()+" • "+devices.get(i).getAddress();
 new AlertDialog.Builder(this).setTitle("Adaptador OBD2 pareado").setItems(names,(d,i)->{stopLink();real=true;status="Conectando";link=new ObdLink(devices.get(i));link.start();dash.invalidate();}).setNegativeButton("Cancelar",null).show();
 }
 void stopLink(){ObdLink old=link;link=null;if(old!=null){old.close();previousLog=old.report();}status="Desconectado";}
 @Override protected void onDestroy(){stopLink();super.onDestroy();}
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==42&&g.length>0&&g[0]==0)chooseDevice();}
 void settings(){new AlertDialog.Builder(this).setTitle("Sentra Connect 0.4.1").setItems(new String[]{"Conectar ELM327 Bluetooth Classic","Voltar ao modo demonstração","Desconectar OBD2","Diagnóstico da comunicação","Teste simulado de respostas","Monitoramento técnico"},(d,i)->{if(i==0)chooseDevice();else if(i==3)diagnostics();else if(i==4)parserTest();else if(i==5)sensors();else{stopLink();real=i==2;dash.invalidate();}}).setNegativeButton("Fechar",null).show();}

 @Override public void onCreate(Bundle b){super.onCreate(b);dash=new Dashboard();setContentView(dash);if(android.os.Build.VERSION.SDK_INT>=30){dash.setOnApplyWindowInsetsListener((v,insets)->{android.graphics.Insets i=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(i.left,i.top,i.right,i.bottom);return insets;});dash.requestApplyInsets();}}
 class Dashboard extends View {
 Paint p=new Paint(3); boolean running=true,alerts=true; double elapsed=0;long last=0;float scale,ox,oy;
 Dashboard(){super(MainActivity.this);setContentDescription("Sentra Connect, painel de demonstração sem dados reais.");}
 void txt(Canvas c,String s,float x,float y,float size,int color,boolean bold){p.setColor(color);p.setTextSize(size);p.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));c.drawText(s,x,y,p);}
 void rect(Canvas c,float x,float y,float w,float h,int color){p.setColor(color);c.drawRoundRect(x,y,x+w,y+h,12,12,p);}
 void tile(Canvas c,float x,float y,float w,String label,String value){rect(c,x,y,w,70,0xff181e27);txt(c,label,x+13,y+23,15,0xffaab4c3,false);txt(c,value,x+13,y+53,25,Color.WHITE,true);}
 void gauge(Canvas c,float x,float y,String label,String value,String unit,float frac,int max){p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(13);p.setColor(0xff303844);c.drawArc(x-91,y-91,x+91,y+91,140,260,false,p);p.setStrokeCap(Paint.Cap.ROUND);p.setColor(0xffff3949);c.drawArc(x-91,y-91,x+91,y+91,140,260*frac,false,p);p.setStrokeCap(Paint.Cap.BUTT);p.setStrokeWidth(2);for(int i=0;i<=10;i++){double a=Math.toRadians(140+26*i);p.setColor(0xff788391);c.drawLine(x+(float)Math.cos(a)*77,y+(float)Math.sin(a)*77,x+(float)Math.cos(a)*85,y+(float)Math.sin(a)*85,p);}p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);for(int i=0;i<=4;i++){double a=Math.toRadians(140+65*i);txt(c,""+Math.round(max*i/4f),x+(float)Math.cos(a)*108,y+(float)Math.sin(a)*108+4,12,0xffaab4c3,false);}txt(c,value,x,y+9,48,Color.WHITE,true);txt(c,unit,x,y+32,15,0xffaab4c3,false);txt(c,label,x,y+126,17,Color.WHITE,true);p.setTextAlign(Paint.Align.LEFT);}
 void car(Canvas c){p.setColor(0xff77818c);c.drawOval(397,245,563,256,p);p.setColor(0xff171b21);Path body=new Path();body.moveTo(393,234);body.lineTo(400,216);body.lineTo(425,209);body.quadTo(440,188,455,185);body.lineTo(495,185);body.quadTo(515,188,535,209);body.lineTo(558,216);body.lineTo(565,239);body.lineTo(393,239);body.close();c.drawPath(body,p);p.setColor(0xff8393a4);Path glass=new Path();glass.moveTo(433,209);glass.lineTo(451,191);glass.lineTo(503,191);glass.lineTo(524,209);glass.close();c.drawPath(glass,p);p.setColor(0xff11151c);c.drawCircle(425,239,15,p);c.drawCircle(535,239,15,p);p.setColor(0xff929aa4);c.drawCircle(425,239,7,p);c.drawCircle(535,239,7,p);p.setColor(0xffe94048);c.drawRect(395,219,408,225,p);p.setColor(0xffe6edf5);c.drawRect(550,219,561,225,p);}
 @Override protected void onDraw(Canvas c){super.onDraw(c);c.drawColor(0xff090c11);long now=android.os.SystemClock.elapsedRealtime();if(running&&last!=0)elapsed+=Math.min(now-last,500)/1000.0;last=now;double t=elapsed;int speed=(int)(65+18*Math.sin(t/5));double rpm=2.1+.4*Math.sin(t/5);scale=Math.min((getWidth()-getPaddingLeft()-getPaddingRight())/960f,(getHeight()-getPaddingTop()-getPaddingBottom())/480f);if(scale<=0)return;ox=getPaddingLeft()+(getWidth()-getPaddingLeft()-getPaddingRight()-960*scale)/2;oy=getPaddingTop()+(getHeight()-getPaddingTop()-getPaddingBottom()-480*scale)/2;c.save();c.translate(ox,oy);c.scale(scale,scale);
 txt(c,"SENTRA",24,35,23,Color.WHITE,true);txt(c,"CONNECT",124,35,23,0xffff3949,true);txt(c,real?"OBD2 • "+(link==null?status:link.status):"DEMO • SEM OBD2",390,35,16,0xffffb65c,true);rect(c,810,12,126,36,0xff303844);txt(c,"Configurações",820,35,15,Color.WHITE,false);
 ObdLink l=link; boolean live=real&&l!=null&&l.fresh(); double sp=real?(live?l.speed:Double.NaN):speed;double rr=real?(live?l.rpm/1000:Double.NaN):rpm;
 gauge(c,190,179,"VELOCIDADE",Double.isNaN(sp)?"—":""+(int)sp,"km/h",Double.isNaN(sp)?0:(float)Math.min(1,sp/220),220);gauge(c,770,179,"ROTAÇÃO",Double.isNaN(rr)?"—":String.format(Locale.US,"%.1f",rr),"x1000 rpm",Double.isNaN(rr)?0:(float)Math.min(1,rr/8),8);
 txt(c,"SENTRA SV",430,99,18,Color.WHITE,true);txt(c,"2015 • CVT",438,124,15,0xffaab4c3,false);car(c);rect(c,448,259,64,45,0xff303844);txt(c,real?"—":"D",469,292,32,Color.WHITE,true);
 tile(c,24,324,220,"Motor",real?(live&&!Double.isNaN(l.temp)?(int)l.temp+" °C":"—"):(int)(88+3*Math.sin(t/15))+" °C");tile(c,254,324,220,"Câmbio CVT",real?"—":(int)(76+4*Math.sin(t/19))+" °C");tile(c,484,324,220,"Consumo",real?"—":String.format(new Locale("pt","BR"),"%.1f km/l",12.4+1.5*Math.sin(t/7)));tile(c,714,324,222,"Autonomia",real?"—":"420 km");
 txt(c,real?(live&&!Double.isNaN(l.value(47))?String.format(Locale.US,"Combustível %.0f%%",l.value(47)):"Combustível  —"):"Combustível  62%",24,421,15,0xffaab4c3,false);rect(c,24,432,260,13,0xff303844);if(!real)rect(c,24,432,161,13,0xff58b68a);else if(live&&!Double.isNaN(l.value(47)))rect(c,24,432,(float)(260*l.value(47)/100),13,0xff58b68a);txt(c,real?(live&&!Double.isNaN(l.volts)?String.format(Locale.US,"Adaptador %.1f V",l.volts):"Bateria  —"):"Bateria  13,9 V",320,421,15,0xffaab4c3,false);rect(c,320,432,260,13,0xff303844);if(!real)rect(c,320,432,226,13,0xff58b68a);rect(c,744,410,192,46,0xffa92c37);txt(c,real?"Desconectar":running?"Pausar simulação":"Retomar simulação",757,439,17,Color.WHITE,true);rect(c,600,410,132,46,0xff202630);txt(c,"Sensores",628,439,17,Color.WHITE,true);rect(c,600,62,132,35,0xff202630);txt(c,"Diagnóstico",614,85,16,Color.WHITE,true);c.restore();if(running||real)postInvalidateDelayed(250);}
 @Override public boolean onTouchEvent(MotionEvent e){if(e.getAction()==MotionEvent.ACTION_UP&&scale>0){float x=(e.getX()-ox)/scale,y=(e.getY()-oy)/scale;if(x>=810&&x<=936&&y>=12&&y<=48){settings();}else if(x>=600&&x<=732&&y>=410&&y<=456){sensors();}else if(x>=600&&x<=732&&y>=62&&y<=97){diagnostics();}else if(x>=744&&x<=936&&y>=410&&y<=456){if(real)stopLink();else running=!running;last=0;invalidate();}performClick();}return true;}
 @Override public boolean performClick(){super.performClick();return true;}
 }
}
