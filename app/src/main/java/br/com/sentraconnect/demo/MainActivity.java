package br.com.sentraconnect.demo;
import android.app.Activity;
import android.os.Bundle;
import android.graphics.*;
import android.view.View;
import android.view.MotionEvent;

public class MainActivity extends Activity {
 @Override public void onCreate(Bundle b) { super.onCreate(b); setContentView(new Dashboard()); }
 class Dashboard extends View {
  Paint p = new Paint(3); boolean running=true; long start=android.os.SystemClock.elapsedRealtime();
  Dashboard(){super(MainActivity.this); setContentDescription("Painel demonstrativo Sentra Connect. Toque para pausar ou retomar.");}
  void text(Canvas c,String s,float x,float y,float size,int color){p.setColor(color);p.setTextSize(size);p.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));c.drawText(s,x,y,p);}
  void tile(Canvas c,float x,float y,float w,float h,String label,String value){p.setColor(0xff20242b);c.drawRoundRect(x,y,x+w,y+h,12,12,p);text(c,label,x+18,y+30,18,0xffaab2bd);text(c,value,x+18,y+72,32,Color.WHITE);}
  void gauge(Canvas c,float x,float y,String label,String value,String unit,float fraction){p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(12);p.setColor(0xff303640);c.drawArc(x-100,y-100,x+100,y+100,145,250,false,p);p.setColor(0xffed4149);c.drawArc(x-100,y-100,x+100,y+100,145,250*fraction,false,p);p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);text(c,value,x,y+8,52,Color.WHITE);text(c,unit,x,y+36,18,0xffaab2bd);text(c,label,x,y+125,20,Color.WHITE);p.setTextAlign(Paint.Align.LEFT);}
  @Override protected void onDraw(Canvas c){super.onDraw(c);c.drawColor(0xff101318);float scale=Math.min(getWidth()/960f,getHeight()/480f);c.save();c.translate((getWidth()-960*scale)/2,(getHeight()-480*scale)/2);c.scale(scale,scale);double t=(android.os.SystemClock.elapsedRealtime()-start)/1000.0;int speed=running? (int)(65+18*Math.sin(t/5)):0;double rpm=running?2.1+0.4*Math.sin(t/5):0.8;text(c,"SENTRA CONNECT",24,38,26,Color.WHITE);text(c,"DEMONSTRAÇÃO • SEM OBD2",620,36,18,0xffffb65c);gauge(c,190,190,"VELOCIDADE",""+speed,"km/h",speed/220f);gauge(c,480,190,"ROTAÇÃO",String.format(java.util.Locale.US,"%.1f",rpm),"x1000 rpm",(float)rpm/7);tile(c,650,76,280,92,"Motor","88 °C");tile(c,650,180,280,92,"Câmbio CVT","76 °C");tile(c,24,338,280,100,"Consumo simulado","12,4 km/l");tile(c,320,338,300,100,"Marcha simulada",running?"D":"P");tile(c,636,338,294,100,"Simulação",running?"Pausar":"Retomar");c.restore();if(running)postInvalidateDelayed(250);}
  @Override public boolean onTouchEvent(MotionEvent e){if(e.getAction()==MotionEvent.ACTION_UP){running=!running;performClick();invalidate();}return true;}
  @Override public boolean performClick(){super.performClick();return true;}
 }
}
