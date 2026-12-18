package br.com.sentraconnect.demo;
import android.os.Bundle;
import android.os.SystemClock;
import android.graphics.*;
import android.view.View;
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
 private final class CarDashboard extends View {
  final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
  long start=SystemClock.elapsedRealtime();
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
   rect(c,0,0,162,440,0xff10151d);txt(c,"SENTRA",18,32,21,Color.WHITE,true);
   txt(c,"CONNECT",18,53,17,0xffff3949,true);
   rect(c,12,76,138,52,0xffa92536);txt(c,"◉  Painel",24,108,18,Color.WHITE,true);
   rect(c,12,136,138,52,0xff151b23);txt(c,"≋  Sensores",24,168,16,0xffaab4c3,false);
   rect(c,12,196,138,52,0xff151b23);txt(c,"!  Diagnóstico",24,228,15,0xffaab4c3,false);
   rect(c,12,256,138,52,0xff151b23);txt(c,"⚙  Config.",24,288,16,0xffaab4c3,false);
   rect(c,12,316,138,52,0xff151b23);txt(c,"↗  Viagens",24,348,16,0xffaab4c3,false);
   txt(c,"PAINEL DO VEÍCULO",180,31,19,Color.WHITE,true);
   txt(c,"SV 2.0 CVT  •  2015",180,51,13,0xffaab4c3,false);
   ObdLink link=ObdSession.get();
   boolean connected=link!=null&&link.fresh();
   String status=connected?"OBD2 ONLINE":link!=null?"OBD2 SEM DADOS":"SEM OBD2 • CONECTE NO CELULAR";
   rect(c,680,13,264,32,0xff202630);
   txt(c,status,691,34,13,connected?0xff66d9a2:0xffffb65c,true);
   double t=(SystemClock.elapsedRealtime()-start)/1000.0;
   double sp=connected?link.speed:Double.NaN;
   double rpm=connected?link.rpm/1000:Double.NaN;
   rect(c,176,66,768,250,0xff121820);
   gauge(c,347,177,"VELOCIDADE",Double.isNaN(sp)?"—":""+(int)sp,"km/h",Double.isNaN(sp)?0:(float)(sp/220),220);
   gauge(c,773,177,"ROTAÇÃO",Double.isNaN(rpm)?"—":String.format(new Locale("pt","BR"),"%.1f",rpm),"x1000 rpm",Double.isNaN(rpm)?0:(float)(rpm/8),8);
   rect(c,524,85,72,60,0xff242c37);txt(c,"—",551,116,30,Color.WHITE,true);
   txt(c,"CVT",541,135,12,0xffaab4c3,false);
   c.save();c.translate(560,211);c.scale(.82f,.82f);c.translate(-480,-220);car(c);c.restore();
   tile(c,176,326,184,"Motor",connected&&!Double.isNaN(link.temp)?(int)link.temp+" °C":"—");tile(c,370,326,184,"CVT","—");
   tile(c,564,326,184,"Tensão adaptador",connected&&!Double.isNaN(link.volts)?String.format(new Locale("pt","BR"),"%.1f V",link.volts):"—");tile(c,758,326,186,"Combustível",connected&&!Double.isNaN(link.value(47))?String.format(new Locale("pt","BR"),"%.0f %%",link.value(47)):"—");
   txt(c,"OBD2 • Consumo —   •   Autonomia —   •   CVT não validado",180,423,13,0xffaab4c3,false);
   c.restore();postInvalidateDelayed(250);
  }
 }
}
