package br.com.sentraconnect.demo;
import android.app.Activity;
import android.os.Bundle;
import android.graphics.*;
import android.view.*;
import android.app.AlertDialog;
import java.util.Locale;
public class MainActivity extends Activity {
 Dashboard dash;
 void immersive(){if(android.os.Build.VERSION.SDK_INT>=30){getWindow().setDecorFitsSystemWindows(false); WindowInsetsController ctl=getWindow().getInsetsController();if(ctl!=null){ctl.hide(WindowInsets.Type.systemBars());ctl.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);}}else getWindow().getDecorView().setSystemUiVisibility(5894);}
 @Override public void onCreate(Bundle b){super.onCreate(b);immersive();dash=new Dashboard();setContentView(dash);}
 @Override public void onWindowFocusChanged(boolean f){super.onWindowFocusChanged(f);if(f)immersive();}
 class Dashboard extends View {
 Paint p=new Paint(3); boolean running=true,metric=true; double elapsed=0;long last=0;float scale,ox,oy;
 Dashboard(){super(MainActivity.this);setContentDescription("Sentra Connect, painel de demonstração sem dados reais.");}
 void txt(Canvas c,String s,float x,float y,float size,int color,boolean bold){p.setColor(color);p.setTextSize(size);p.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));c.drawText(s,x,y,p);}
 void rect(Canvas c,float x,float y,float w,float h,int color){p.setColor(color);c.drawRoundRect(x,y,x+w,y+h,12,12,p);}
 void tile(Canvas c,float x,float y,float w,String label,String value){rect(c,x,y,w,70,0xff202630);txt(c,label,x+13,y+23,15,0xffaab4c3,false);txt(c,value,x+13,y+53,25,Color.WHITE,true);}
 void gauge(Canvas c,float x,float y,String label,String value,String unit,float frac,int max){p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(9);p.setColor(0xff303844);c.drawArc(x-91,y-91,x+91,y+91,140,260,false,p);p.setColor(0xffee414b);c.drawArc(x-91,y-91,x+91,y+91,140,260*frac,false,p);p.setStrokeWidth(2);for(int i=0;i<=10;i++){double a=Math.toRadians(140+26*i);p.setColor(0xff788391);c.drawLine(x+(float)Math.cos(a)*77,y+(float)Math.sin(a)*77,x+(float)Math.cos(a)*85,y+(float)Math.sin(a)*85,p);}p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);for(int i=0;i<=4;i++){double a=Math.toRadians(140+65*i);txt(c,""+Math.round(max*i/4f),x+(float)Math.cos(a)*108,y+(float)Math.sin(a)*108+4,12,0xffaab4c3,false);}txt(c,value,x,y+9,48,Color.WHITE,true);txt(c,unit,x,y+32,15,0xffaab4c3,false);txt(c,label,x,y+126,17,Color.WHITE,true);p.setTextAlign(Paint.Align.LEFT);}
 void car(Canvas c){p.setColor(0xff77818c);c.drawOval(397,245,563,256,p);p.setColor(0xff292f38);Path body=new Path();body.moveTo(393,234);body.lineTo(400,216);body.lineTo(425,209);body.lineTo(448,187);body.lineTo(505,187);body.lineTo(535,209);body.lineTo(558,216);body.lineTo(565,239);body.lineTo(393,239);body.close();c.drawPath(body,p);p.setColor(0xff8393a4);Path glass=new Path();glass.moveTo(433,209);glass.lineTo(451,191);glass.lineTo(503,191);glass.lineTo(524,209);glass.close();c.drawPath(glass,p);p.setColor(0xff11151c);c.drawCircle(425,239,15,p);c.drawCircle(535,239,15,p);p.setColor(0xff929aa4);c.drawCircle(425,239,7,p);c.drawCircle(535,239,7,p);p.setColor(0xffe94048);c.drawRect(395,219,408,225,p);p.setColor(0xffe6edf5);c.drawRect(550,219,561,225,p);}
 @Override protected void onDraw(Canvas c){super.onDraw(c);c.drawColor(0xff11151c);long now=android.os.SystemClock.elapsedRealtime();if(running&&last!=0)elapsed+=Math.min(now-last,500)/1000.0;last=now;double t=elapsed;int speed=(int)(65+18*Math.sin(t/5));double rpm=2.1+.4*Math.sin(t/5);scale=Math.min(getWidth()/960f,getHeight()/480f);ox=(getWidth()-960*scale)/2;oy=(getHeight()-480*scale)/2;c.save();c.translate(ox,oy);c.scale(scale,scale);
 txt(c,"SENTRA CONNECT",24,35,23,Color.WHITE,true);txt(c,"DEMO • SEM OBD2",390,35,16,0xffffb65c,true);rect(c,810,12,126,36,0xff303844);txt(c,"Configurações",820,35,15,Color.WHITE,false);
 gauge(c,190,179,"VELOCIDADE",""+speed,"km/h",speed/220f,220);gauge(c,770,179,"ROTAÇÃO",String.format(Locale.US,"%.1f",rpm),"x1000 rpm",(float)rpm/8,8);
 txt(c,"SENTRA SV",430,99,18,Color.WHITE,true);txt(c,"2015 • CVT",438,124,15,0xffaab4c3,false);car(c);txt(c,"D  •  SIMULADO",413,283,16,0xffffb65c,true);
 tile(c,24,324,220,"Motor",(int)(88+3*Math.sin(t/15))+" °C");tile(c,254,324,220,"Câmbio CVT",(int)(76+4*Math.sin(t/19))+" °C");tile(c,484,324,220,"Consumo",String.format(new Locale("pt","BR"),"%.1f km/l",12.4+1.5*Math.sin(t/7)));tile(c,714,324,222,"Autonomia","420 km");
 txt(c,"Combustível: 62%   •   Bateria: 13,9 V",24,441,17,0xffaab4c3,false);rect(c,744,410,192,46,0xffa92c37);txt(c,running?"Pausar simulação":"Retomar simulação",757,439,17,Color.WHITE,true);c.restore();if(running)postInvalidateDelayed(250);}
 @Override public boolean onTouchEvent(MotionEvent e){if(e.getAction()==MotionEvent.ACTION_UP&&scale>0){float x=(e.getX()-ox)/scale,y=(e.getY()-oy)/scale;if(x>=810&&x<=936&&y>=12&&y<=48){new AlertDialog.Builder(MainActivity.this).setTitle("Configurações").setMessage("Versão 0.2.1\nModo demonstração. Nenhuma conexão OBD2 ativa. Todos os valores são fictícios.").setNeutralButton("Reiniciar simulação",(d,w)->{elapsed=0;last=0;invalidate();}).setPositiveButton("Fechar",null).show();}else if(x>=744&&x<=936&&y>=410&&y<=456){running=!running;last=0;invalidate();}performClick();}return true;}
 @Override public boolean performClick(){super.performClick();return true;}
 }
}
