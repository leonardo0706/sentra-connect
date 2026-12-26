package br.com.sentraconnect.demo;
import android.os.Bundle;
import android.os.SystemClock;
import android.graphics.*;
import android.view.View;
import android.view.MotionEvent;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.Context;
import com.google.android.apps.auto.sdk.CarActivity;
import java.util.Locale;
/** Android Auto full dashboard. Reads the active phone-started OBD session, when available. */
public class SentraCarActivity extends CarActivity {
 @Override public void onCreate(Bundle state){
  AaDiagnostics.record(this,"CarActivity.onCreate before super");
  super.onCreate(state);
  AaDiagnostics.record(this,"CarActivity.onCreate after super");
  setContentView(new CarDashboard());
  AaDiagnostics.record(this,"CarActivity.setContentView full dashboard OK");
 }
 private volatile String connectionHint="";
 private void connectFromCar(){
  try{
   ObdLink existing=ObdSession.get();
   if(existing!=null&&!existing.stopped){connectionHint="Sessão já iniciada: "+existing.status;return;}
   BluetoothManager manager=(BluetoothManager)getSystemService(Context.BLUETOOTH_SERVICE);
   BluetoothAdapter adapter=manager==null?null:manager.getAdapter();
   if(adapter==null||!adapter.isEnabled()){connectionHint="Ative o Bluetooth no celular";return;}
   if(android.os.Build.VERSION.SDK_INT>=31&&checkSelfPermission("android.permission.BLUETOOTH_CONNECT")!=android.content.pm.PackageManager.PERMISSION_GRANTED){connectionHint="Autorize Bluetooth no app do celular";return;}
   java.util.Set<BluetoothDevice> bonded=adapter.getBondedDevices();
   String last=getSharedPreferences("sentra_local",MODE_PRIVATE).getString("last_obd_address","");
   BluetoothDevice selected=null;
   for(BluetoothDevice d:bonded){if(d.getAddress().equals(last)){selected=d;break;}}
   if(selected==null&&bonded.size()==1)selected=bonded.iterator().next();
   if(selected==null){connectionHint="Selecione o ELM327 uma vez no celular";return;}
   ObdLink link=new ObdLink(selected);ObdSession.attach(link);link.start();
   connectionHint="Conectando ao ELM327...";
  }catch(Exception e){connectionHint="Falha na conexão: "+e.getClass().getSimpleName();AaDiagnostics.record(this,"AA connect: "+e);}
 }
 private final class CarDashboard extends View {
  final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
  long start=SystemClock.elapsedRealtime();
  @Override public boolean onTouchEvent(MotionEvent event){
   if(event.getAction()==MotionEvent.ACTION_UP){
    float scale=Math.min(getWidth()/960f,getHeight()/440f);
    if(scale<=0)return true;
    float x=(event.getX()-(getWidth()-960*scale)/2)/scale;
    float y=(event.getY()-(getHeight()-440*scale)/2)/scale;
    if(x>=12&&x<=150&&y>=330&&y<=430){
     ObdLink current=ObdSession.get();
     if(current!=null&&!current.stopped){ObdSession.disconnect();connectionHint="Desconectado";}else connectFromCar();
     invalidate();
    }
    performClick();return true;
   }
   return true;
  }
  @Override public boolean performClick(){super.performClick();return true;}
  CarDashboard(){super(SentraCarActivity.this);setContentDescription("Painel completo Sentra Connect. Dados OBD2 quando conectados; campos não suportados indisponíveis.");}
  void txt(Canvas c,String s,float x,float y,float size,int color,boolean bold){
   p.setStyle(Paint.Style.FILL);p.setShader(null);p.setColor(color);p.setTextSize(size);
   p.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));p.setTextAlign(Paint.Align.LEFT);c.drawText(s,x,y,p);
  }
  void rect(Canvas c,float x,float y,float w,float h,int color){
   p.setStyle(Paint.Style.FILL);p.setShader(null);p.setColor(color);c.drawRoundRect(x,y,x+w,y+h,12,12,p);
  }
  void tile(Canvas c,float x,float y,float w,String label,String value){
   rect(c,x,y,w,70,0xff181e27);txt(c,label,x+13,y+23,15,0xffaab4c3,false);
   txt(c,value,x+13,y+53,25,Color.WHITE,true);
  }
  void gauge(Canvas c,float x,float y,String label,String value,String unit,float frac,int max){
   p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(13);
   p.setColor(0xff303844);c.drawArc(x-91,y-91,x+91,y+91,140,260,false,p);
   if(max==8){p.setColor(0xff80313a);c.drawArc(x-91,y-91,x+91,y+91,140+260*6.5f/8,260*1.5f/8,false,p);}
   int accent=getSharedPreferences("sentra_local",MODE_PRIVATE).getInt("accent",0);
   int[] colors=accent==1?new int[]{0xff174b92,0xff38aaff,0xffb1e0ff}:accent==2?new int[]{0xffa65c15,0xffffb13b,0xffffe1a1}:new int[]{0xffa51d32,0xffff344c,0xffffa0a5};
   p.setShader(new LinearGradient(x-95,y+90,x+95,y-90,colors,null,Shader.TileMode.CLAMP));
   c.drawArc(x-91,y-91,x+91,y+91,140,260*Math.max(0,Math.min(1,frac)),false,p);p.setShader(null);
   p.setStrokeCap(Paint.Cap.BUTT);int n=max==220?11:8;
   for(int i=0;i<=n*2;i++){double a=Math.toRadians(140+260.0*i/(n*2));p.setStrokeWidth(i%2==0?2:1);
    p.setColor(i%2==0?0xffc0cad5:0xff64717e);float inner=i%2==0?72:79;
    c.drawLine(x+(float)Math.cos(a)*inner,y+(float)Math.sin(a)*inner,x+(float)Math.cos(a)*84,y+(float)Math.sin(a)*84,p);}
   p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);
   for(int i=0;i<=n;i++){double a=Math.toRadians(140+260.0*i/n);p.setColor(0xffaab4c3);p.setTextSize(12);
    c.drawText(""+Math.round(max*i/(float)n),x+(float)Math.cos(a)*108,y+(float)Math.sin(a)*108+4,p);}
   p.setTextSize(48);p.setTypeface(Typeface.DEFAULT_BOLD);p.setColor(Color.WHITE);c.drawText(value,x,y+9,p);
   p.setTextSize(15);p.setTypeface(Typeface.DEFAULT);p.setColor(0xffaab4c3);c.drawText(unit,x,y+32,p);
   p.setTextSize(17);p.setColor(Color.WHITE);c.drawText(label,x,y+126,p);p.setTextAlign(Paint.Align.LEFT);
  }
  void car(Canvas c){
   p.setStyle(Paint.Style.FILL);p.setColor(0xff77818c);c.drawOval(397,245,563,256,p);
   p.setColor(0xff171b21);Path body=new Path();body.moveTo(393,234);body.lineTo(400,216);body.lineTo(425,209);
   body.quadTo(440,188,455,185);body.lineTo(495,185);body.quadTo(515,188,535,209);
   body.lineTo(558,216);body.lineTo(565,239);body.lineTo(393,239);body.close();c.drawPath(body,p);
   p.setColor(0xff8393a4);Path glass=new Path();glass.moveTo(433,209);glass.lineTo(451,191);
   glass.lineTo(503,191);glass.lineTo(524,209);glass.close();c.drawPath(glass,p);
   p.setColor(0xff11151c);c.drawCircle(425,239,15,p);c.drawCircle(535,239,15,p);
   p.setColor(0xff929aa4);c.drawCircle(425,239,7,p);c.drawCircle(535,239,7,p);
   p.setColor(0xffe94048);c.drawRect(395,219,408,225,p);
   p.setColor(0xffe6edf5);c.drawRect(550,219,561,225,p);
  }
  @Override protected void onDraw(Canvas c){
   super.onDraw(c);c.drawColor(0xff080b10);
   float w=getWidth(),h=getHeight(),scale=Math.min(w/960f,h/440f);
   if(scale<=0)return;
   c.save();c.translate((w-960*scale)/2,(h-440*scale)/2);c.scale(scale,scale);
   // V0.9.7-A: hybrid Nissan cockpit, presentation only.
   rect(c,0,0,158,440,0xff11151c);
   rect(c,0,0,5,440,0xffb82335);
   txt(c,"SENTRA",18,36,24,Color.WHITE,true);
   txt(c,"CONNECT",18,58,16,0xffff4355,true);
   rect(c,12,90,134,56,0xff84212f);
   txt(c,"◉  PAINEL",24,125,17,Color.WHITE,true);
   txt(c,"MONITOR OBD2",20,186,13,0xff9ba5b3,false);
   txt(c,"Motor",20,217,15,0xffd5dce5,false);
   txt(c,"Transmissão",20,245,15,0xffd5dce5,false);
   txt(c,"Sensores",20,273,15,0xffd5dce5,false);
   rect(c,12,345,134,83,0xff243342);
   txt(c,ObdSession.get()==null?"CONECTAR":"DESCONECTAR",19,381,15,Color.WHITE,true);
   txt(c,"OBD2",19,406,15,0xff63dda2,true);
   txt(c,"PAINEL DIGITAL",177,34,21,Color.WHITE,true);
   txt(c,"SENTRA CONNECT  •  TELEMETRIA",178,54,12,0xffaab4c3,false);
   ObdLink link=ObdSession.get();
   boolean connected=link!=null&&link.fresh();
   String status=connected?"● OBD2 CONECTADO":link!=null?"● OBD2 SEM DADOS":"● AGUARDANDO OBD2";
   rect(c,721,14,223,34,0xff202630);
   txt(c,status,731,36,13,connected?0xff63dda2:0xffffb65c,true);
   double sp=connected?link.speed:Double.NaN;
   double rpm=connected?link.rpm/1000:Double.NaN;
   rect(c,173,70,771,244,0xff141922);
   // RPM: secondary round dial.
   gauge(c,358,181,"ROTAÇÃO",Double.isNaN(rpm)?"—":String.format(new Locale("pt","BR"),"%.1f",rpm),"x1000 rpm",Double.isNaN(rpm)?0:(float)(rpm/8),8);
   // Large, central speed readout: prominent at a glance.
   rect(c,497,100,228,155,0xff0b1018);
   rect(c,497,100,228,5,0xffd52b42);
   p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);
   p.setColor(Color.WHITE);p.setTypeface(Typeface.DEFAULT_BOLD);p.setTextSize(86);
   c.drawText(Double.isNaN(sp)?"—":""+(int)sp,611,199,p);
   p.setColor(0xffb7c2ce);p.setTypeface(Typeface.DEFAULT);p.setTextSize(19);
   c.drawText("km/h",611,231,p);p.setTextAlign(Paint.Align.LEFT);
   txt(c,"VELOCIDADE",550,282,16,0xffb7c2ce,true);
   // Visual status on right; no invented gear position.
   rect(c,757,111,164,59,0xff202630);
   txt(c,"LEITURA REAL",769,135,12,0xff9ba5b3,false);
   txt(c,connected?"ATIVA":"INDISPONÍVEL",769,158,16,connected?0xff63dda2:0xffffb65c,true);
   rect(c,757,185,164,91,0xff202630);
   txt(c,"TRANSMISSÃO",769,208,12,0xff9ba5b3,false);
   txt(c,"CVT",769,237,23,Color.WHITE,true);
   txt(c,"Sensor não validado",769,260,12,0xff9ba5b3,false);
   String motor=connected&&!Double.isNaN(link.temp)?(int)link.temp+" °C":"—";
   String voltage=connected&&!Double.isNaN(link.volts)?String.format(new Locale("pt","BR"),"%.1f V",link.volts):"—";
   String fuel=connected&&!Double.isNaN(link.value(47))?String.format(new Locale("pt","BR"),"%.0f %%",link.value(47)):"—";
   tile(c,173,324,185,"TEMP. MOTOR",motor);
   tile(c,368,324,185,"TENSÃO ELM327",voltage);
   tile(c,563,324,185,"COMBUSTÍVEL",fuel);
   tile(c,758,324,186,"CONSUMO MÉDIO","—");
   txt(c,connectionHint.isEmpty()?"AUTONOMIA —  •  Consumo pendente de validação  •  Somente leitura":connectionHint,177,423,13,0xffaab4c3,false);
   c.restore();postInvalidateDelayed(250);
  }
 }
}
