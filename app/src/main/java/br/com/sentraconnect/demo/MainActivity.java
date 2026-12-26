package br.com.sentraconnect.demo;
import android.app.Activity;
import android.os.Bundle;
import android.graphics.*;
import android.view.*;
import android.app.AlertDialog;
import java.util.Locale;
public class MainActivity extends Activity {
 
 static String decodeDtcDemo(String response,int mode){
 String prefix=String.format(Locale.US,"%02X",mode+64);java.util.LinkedHashSet<String> codes=new java.util.LinkedHashSet<>();
 for(String line:response.split("[\\r\\n]+")){String h=line.replaceAll("\\s","").toUpperCase(Locale.US);if(!h.startsWith(prefix)||!h.matches("[0-9A-F]+"))continue;String payload=h.substring(2);if(payload.length()%4!=0)continue;for(int i=0;i<payload.length();i+=4){int v=Integer.parseInt(payload.substring(i,i+4),16);if(v!=0)codes.add("PCBU".charAt(v>>>14)+String.format(Locale.US,"%04X",v&0x3fff));}}
 return codes.isEmpty()?"Nenhum código na amostra":String.join(", ",codes);
 }
 void dtcReal(){
 ObdLink l=link;
 if(l==null||!l.requestDtc()){new AlertDialog.Builder(this).setMessage("Conecte o scanner e aguarde a ECU. Se houver leitura em andamento, aguarde.").setPositiveButton("OK",null).show();return;}
 AlertDialog wait=new AlertDialog.Builder(this).setTitle("Consultando ECU").setMessage("Leitura somente consulta. Aguarde...").setNegativeButton("Fechar",null).create();wait.show();
 android.os.Handler h=new android.os.Handler(android.os.Looper.getMainLooper());
 long start=android.os.SystemClock.elapsedRealtime();
 Runnable poll=new Runnable(){public void run(){if(!wait.isShowing()||isFinishing()||isDestroyed())return;
 String result=l.dtcResult;
 if(result!=null&&!l.dtcBusy){wait.dismiss();new AlertDialog.Builder(MainActivity.this).setTitle("DTC • leitura real").setMessage(result).setNeutralButton("Salvar",(d,w)->saveRecord("dtc_history","REAL: "+result)).setNegativeButton("Compartilhar",(d,w)->shareText("Diagnóstico real",result)).setPositiveButton("Fechar",null).show();}
 else if(link!=l||l.stopped||android.os.SystemClock.elapsedRealtime()-start>60000){wait.dismiss();new AlertDialog.Builder(MainActivity.this).setMessage("Leitura não concluída. Consulte o relatório técnico.").setPositiveButton("OK",null).show();}
 else h.postDelayed(this,300);}};h.post(poll);
 }
 void cvtExperimental(){
 ObdLink l=link;
 if(l==null||!l.requestCvt()){new AlertDialog.Builder(this).setMessage("Conecte o ELM327 e aguarde OBD2 ONLINE. Não inicie outra leitura simultânea.").setPositiveButton("OK",null).show();return;}
 AlertDialog wait=new AlertDialog.Builder(this).setTitle("Verificação CVT experimental").setMessage("Consultando capacidades do adaptador. Não há leitura de temperatura CVT validada nesta versão.").setNegativeButton("Fechar",null).create();wait.show();
 android.os.Handler h=new android.os.Handler(android.os.Looper.getMainLooper());long start=android.os.SystemClock.elapsedRealtime();
 Runnable poll=new Runnable(){public void run(){if(!wait.isShowing()||isFinishing()||isDestroyed())return;
 String result=l.cvtResult;
 if(result!=null&&!l.cvtBusy){wait.dismiss();new AlertDialog.Builder(MainActivity.this).setTitle("CVT • relatório experimental").setMessage(result).setNeutralButton("Salvar",(d,w)->saveRecord("cvt_history",result)).setNegativeButton("Compartilhar",(d,w)->shareText("CVT experimental",result)).setPositiveButton("Fechar",null).show();}
 else if(link!=l||l.stopped||android.os.SystemClock.elapsedRealtime()-start>45000){wait.dismiss();new AlertDialog.Builder(MainActivity.this).setMessage("Verificação não concluída. Consulte o relatório técnico.").setPositiveButton("OK",null).show();}
 else h.postDelayed(this,300);}};h.post(poll);
 }
 void dtcDemo(){String a=decodeDtcDemo("43 04 20 01 71",3),b=decodeDtcDemo("47 03 01",7),c=decodeDtcDemo("4A 00 00",10);new AlertDialog.Builder(this).setTitle("DTC • SIMULAÇÃO").setMessage("Confirmados: "+a+"\nP0420: eficiência do catalisador abaixo do limite (banco 1).\nP0171: mistura pobre (banco 1).\n\nPendentes: "+b+"\nP0301: falha de combustão no cilindro 1.\n\nPermanentes: "+c+"\n\nAmostras fictícias. Nenhum comando enviado ao veículo.").setNeutralButton("Salvar amostra",(d,w)->saveRecord("dtc_history","DEMO: "+a+" | pendentes: "+b)).setPositiveButton("Fechar",null).show();}
 void dtcTest(){boolean[] ok={decodeDtcDemo("4304200171",3).equals("P0420, P0171"),decodeDtcDemo("470301",7).equals("P0301"),decodeDtcDemo("4A0000",10).equals("Nenhum código na amostra"),decodeDtcDemo("43C123",3).equals("U0123"),decodeDtcDemo("43042",3).equals("Nenhum código na amostra"),decodeDtcDemo("NO DATA",3).equals("Nenhum código na amostra"),decodeDtcDemo("430420\r430420",3).equals("P0420")};int n=0;for(boolean v:ok)if(v)n++;new AlertDialog.Builder(this).setTitle("Teste DTC simulado").setMessage(n+"/"+ok.length+" testes aprovados. Formato de amostra sem cabeçalho e sem contador; protocolo real ainda não validado.").setPositiveButton("OK",null).show();}
 
 android.content.SharedPreferences prefs(){return getSharedPreferences("sentra_local",MODE_PRIVATE);}
 void shareText(String title,String content){android.content.Intent i=new android.content.Intent(android.content.Intent.ACTION_SEND);i.setType("text/plain");i.putExtra(android.content.Intent.EXTRA_SUBJECT,title);i.putExtra(android.content.Intent.EXTRA_TEXT,content);startActivity(android.content.Intent.createChooser(i,title));}
 void history(String key,String title){String h=prefs().getString(key,"");new AlertDialog.Builder(this).setTitle(title).setMessage(h.isEmpty()?"Nenhum registro salvo.":h).setNeutralButton("Compartilhar",(d,w)->shareText(title,h)).setNegativeButton("Fechar",null).setPositiveButton("Excluir histórico",(d,w)->new AlertDialog.Builder(this).setMessage("Excluir todos os registros desta categoria?").setNegativeButton("Cancelar",null).setPositiveButton("Excluir",(a,b)->prefs().edit().remove(key).apply()).show()).show();}
 void saveRecord(String key,String value){String h=prefs().getString(key,"");String stamp=new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm",new Locale("pt","BR")).format(new java.util.Date());String next=stamp+" • "+value+"\n"+h;if(next.length()>24000)next=next.substring(0,24000);prefs().edit().putString(key,next).apply();android.widget.Toast.makeText(this,"Registro salvo",android.widget.Toast.LENGTH_SHORT).show();}
 void appearance(){String[] labels={"Vermelho","Azul","Âmbar"};new AlertDialog.Builder(this).setTitle("Cor dos indicadores").setSingleChoiceItems(labels,prefs().getInt("accent",0),(d,i)->{prefs().edit().putInt("accent",i).apply();dash.invalidate();d.dismiss();}).setNegativeButton("Cancelar",null).show();}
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
 new AlertDialog.Builder(this).setTitle("Adaptador OBD2 pareado").setItems(names,(d,i)->{stopLink();real=true;status="Conectando";link=new ObdLink(devices.get(i));ObdSession.attach(link);prefs().edit().putString("last_obd_address",devices.get(i).getAddress()).apply();link.start();dash.invalidate();}).setNegativeButton("Cancelar",null).show();
 }
 void stopLink(){ObdLink old=link;link=null;if(old!=null){previousLog=old.report();}ObdSession.disconnect();status="Desconectado";}
 @Override protected void onDestroy(){/* Keep the OBD session alive while Android Auto is projected. */super.onDestroy();}
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==42&&g.length>0&&g[0]==0)chooseDevice();}
 void aaReport(){String report=AaDiagnostics.report(this);new AlertDialog.Builder(this).setTitle("Diagnóstico Android Auto").setMessage(report).setNeutralButton("Compartilhar",(d,w)->shareText("Sentra Connect - diagnóstico Android Auto",report)).setNegativeButton("Fechar",null).setPositiveButton("Limpar",(d,w)->{AaDiagnostics.clear(this);}).show();}
 void settings(){new AlertDialog.Builder(this).setTitle("Sentra Connect 0.9.2 AA Diagnóstico").setItems(new String[]{"Conectar ELM327 Bluetooth Classic","Voltar ao modo demonstração","Desconectar OBD2","Diagnóstico da comunicação","Teste simulado de respostas","Monitoramento técnico","CVT • verificação experimental","Android Auto • relatório de falha"},(d,i)->{if(i==0)chooseDevice();else if(i==3)diagnostics();else if(i==4)parserTest();else if(i==5)sensors();else if(i==6)cvtExperimental();else if(i==7)aaReport();else{stopLink();real=i==2;dash.invalidate();}}).setNegativeButton("Fechar",null).show();}

 @Override public void onCreate(Bundle b){super.onCreate(b);link=ObdSession.get();real=link!=null;dash=new Dashboard();setContentView(dash);if(android.os.Build.VERSION.SDK_INT>=30){dash.setOnApplyWindowInsetsListener((v,insets)->{android.graphics.Insets i=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(i.left,i.top,i.right,i.bottom);return insets;});dash.requestApplyInsets();}}
 class Dashboard extends View {
 int page=0; double demoKm=0,demoLiters=0,demoSeconds=0; Paint p=new Paint(3); boolean running=true,alerts=true; double elapsed=0;long last=0;float scale,ox,oy;
 Dashboard(){super(MainActivity.this);setContentDescription("Sentra Connect, painel de demonstração sem dados reais.");}
 void txt(Canvas c,String s,float x,float y,float size,int color,boolean bold){p.setColor(color);p.setTextSize(size);p.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));c.drawText(s,x,y,p);}
 void rect(Canvas c,float x,float y,float w,float h,int color){p.setColor(color);c.drawRoundRect(x,y,x+w,y+h,12,12,p);}
 void tile(Canvas c,float x,float y,float w,String label,String value){rect(c,x,y,w,70,0xff181e27);txt(c,label,x+13,y+23,15,0xffaab4c3,false);txt(c,value,x+13,y+53,25,Color.WHITE,true);}
 void gauge(Canvas c,float x,float y,String label,String value,String unit,float frac,int max){
 p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(13);p.setColor(0xff303844);c.drawArc(x-91,y-91,x+91,y+91,140,260,false,p);
 if(max==8){p.setColor(0xff80313a);c.drawArc(x-91,y-91,x+91,y+91,140+260*6.5f/8,260*1.5f/8,false,p);}
 p.setShader(new LinearGradient(x-95,y+90,x+95,y-90,prefs().getInt("accent",0)==1?new int[]{0xff174b92,0xff38aaff,0xffb1e0ff}:prefs().getInt("accent",0)==2?new int[]{0xffa65c15,0xffffb13b,0xffffe1a1}:new int[]{0xffa51d32,0xffff344c,0xffffa0a5},null,Shader.TileMode.CLAMP));c.drawArc(x-91,y-91,x+91,y+91,140,260*frac,false,p);p.setShader(null);
 p.setStrokeCap(Paint.Cap.BUTT);int n=max==220?11:8;for(int i=0;i<=n*2;i++){double a=Math.toRadians(140+260.0*i/(n*2));p.setStrokeWidth(i%2==0?2:1);p.setColor(i%2==0?0xffc0cad5:0xff64717e);float inner=i%2==0?72:79;c.drawLine(x+(float)Math.cos(a)*inner,y+(float)Math.sin(a)*inner,x+(float)Math.cos(a)*84,y+(float)Math.sin(a)*84,p);}
 p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);for(int i=0;i<=n;i++){double a=Math.toRadians(140+260.0*i/n);txt(c,""+Math.round(max*i/(float)n),x+(float)Math.cos(a)*108,y+(float)Math.sin(a)*108+4,12,0xffaab4c3,false);}
 txt(c,value,x,y+9,48,Color.WHITE,true);txt(c,unit,x,y+32,15,0xffaab4c3,false);txt(c,label,x,y+126,17,Color.WHITE,true);p.setTextAlign(Paint.Align.LEFT);
 }
 void car(Canvas c){p.setColor(0xff77818c);c.drawOval(397,245,563,256,p);p.setColor(0xff171b21);Path body=new Path();body.moveTo(393,234);body.lineTo(400,216);body.lineTo(425,209);body.quadTo(440,188,455,185);body.lineTo(495,185);body.quadTo(515,188,535,209);body.lineTo(558,216);body.lineTo(565,239);body.lineTo(393,239);body.close();c.drawPath(body,p);p.setColor(0xff8393a4);Path glass=new Path();glass.moveTo(433,209);glass.lineTo(451,191);glass.lineTo(503,191);glass.lineTo(524,209);glass.close();c.drawPath(glass,p);p.setColor(0xff11151c);c.drawCircle(425,239,15,p);c.drawCircle(535,239,15,p);p.setColor(0xff929aa4);c.drawCircle(425,239,7,p);c.drawCircle(535,239,7,p);p.setColor(0xffe94048);c.drawRect(395,219,408,225,p);p.setColor(0xffe6edf5);c.drawRect(550,219,561,225,p);}
 
 void nav(Canvas c,float y,String symbol,String label,boolean selected){rect(c,12,y,138,52,selected?0xffa92536:0xff151b23);txt(c,symbol,24,y+32,22,Color.WHITE,true);txt(c,label,55,y+31,15,Color.WHITE,true);}
 String fmt(double v,String unit){return Double.isNaN(v)?"—":String.format(new Locale("pt","BR"),"%.1f %s",v,unit);}
 @Override protected void onDraw(Canvas c){
 super.onDraw(c);c.drawColor(0xff080b10);long now=android.os.SystemClock.elapsedRealtime();if(running&&last!=0){double dt=Math.min(now-last,500)/1000.0;elapsed+=dt;if(!real){double km=(65+18*Math.sin(elapsed/5))*dt/3600;demoKm+=km;demoLiters+=km/(12.4+1.5*Math.sin(elapsed/7));demoSeconds+=dt;}}last=now;
 float aw=getWidth()-getPaddingLeft()-getPaddingRight(),ah=getHeight()-getPaddingTop()-getPaddingBottom();scale=Math.min(aw/960f,ah/440f);if(scale<=0)return;ox=getPaddingLeft()+(aw-960*scale)/2;oy=getPaddingTop()+(ah-440*scale)/2;c.save();c.translate(ox,oy);c.scale(scale,scale);
 rect(c,0,0,162,440,0xff10151d);txt(c,"SENTRA",18,32,21,Color.WHITE,true);txt(c,"CONNECT",18,53,17,0xffff3949,true);
 nav(c,76,"◉","Painel",page==0);nav(c,136,"≋","Sensores",page==1);nav(c,196,"!","Diagnóstico",page==2);nav(c,256,"⚙","Config.",page==3);nav(c,316,"↗","Viagens",page==4);nav(c,378,"Ⅱ",real?"Desconectar":running?"Pausar":"Retomar",false);
 ObdLink l=link;boolean live=real&&l!=null&&l.fresh();double t=elapsed;double sp=real?(live?l.speed:Double.NaN):65+18*Math.sin(t/5);double rr=real?(live?l.rpm/1000:Double.NaN):2.1+.4*Math.sin(t/5);
 txt(c,new String[]{"PAINEL DO VEÍCULO","SENSORES EM TEMPO REAL","DIAGNÓSTICO OBD2","CONFIGURAÇÕES","VIAGENS E CONSUMO"}[page],180,31,19,Color.WHITE,true);txt(c,"SV 2.0 CVT  •  2015",180,51,13,0xffaab4c3,false);
 String state=real?(live?"OBD2 ONLINE":"OBD2 SEM DADOS"):"DEMO • SEM OBD2";rect(c,744,13,200,32,0xff202630);txt(c,state,756,34,13,live?0xff66d9a2:0xffffb65c,true);
 if(page!=0){
 if(page==1){double[] demo={35,32,8.5,19,62,13.9,2,-3,12,45};for(int i=0;i<ObdLink.IDS.length;i++){int id=ObdLink.IDS[i];float x=176+(i%2)*386,y=68+(i/2)*69;double v=real?(live?l.value(id):Double.NaN):demo[i];rect(c,x,y,376,62,0xff181e27);txt(c,ObdLink.LABELS[i],x+12,y+22,15,0xffaab4c3,false);txt(c,fmt(v,ObdLink.UNITS[i]),x+12,y+48,22,Color.WHITE,true);txt(c,!real?"DEMO":!live?"SEM DADOS":!l.available(id)?"NÃO SUPORTADO":Double.isNaN(v)?"AGUARDANDO":"OBD2",x+236,y+45,11,0xffaab4c3,false);}}
 else if(page==2){tile(c,176,76,768,"Comunicação",""+(live?"Conectado":real?"Sem dados":"Modo demonstração"));tile(c,176,156,768,"Relatório técnico","Abrir / copiar relatório");tile(c,176,236,768,"Teste de interpretação","Executar teste simulado");rect(c,176,316,376,70,0xff181e27);txt(c,real?"DTC • leitura real":"DTC • amostras simuladas",190,343,17,Color.WHITE,true);txt(c,real?"Consultar ECU":"Visualizar códigos",190,368,15,0xffaab4c3,false);rect(c,568,316,376,70,0xff181e27);txt(c,"Testar decodificador DTC",582,343,17,Color.WHITE,true);txt(c,"Sem comandos ao veículo",582,368,15,0xffaab4c3,false);txt(c,"Histórico DTC",180,420,14,0xffffb65c,false);txt(c,"CVT experimental",580,420,14,0xffffb65c,false);}
 else if(page==3){String[] options={"Conectar ELM327 Bluetooth Classic","Voltar ao modo demonstração","Desconectar OBD2","Diagnóstico da comunicação","Teste simulado de respostas","Personalizar cor dos indicadores","Android Auto • relatório de falha"};for(int i=0;i<options.length;i++){float y=68+i*51;rect(c,176,y,768,46,0xff181e27);txt(c,options[i],194,y+30,18,Color.WHITE,true);}}
 else {tile(c,176,76,376,"Consumo instantâneo",real?"—":fmt(12.4+1.5*Math.sin(t/7),"km/l"));tile(c,568,76,376,"Autonomia",real?"—":"420 km");rect(c,176,158,768,235,0xff121820);txt(c,real?"Histórico ainda indisponível":"Perfil de consumo • demonstração",192,184,16,Color.WHITE,true);if(!real){p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1);p.setColor(0xff303844);for(int j=0;j<4;j++)c.drawLine(198,208+j*47,922,208+j*47,p);Path curve=new Path();for(int j=0;j<=80;j++){float xx=198+j*9f,yy=290-(float)(Math.sin(j/9.0)*24+Math.cos(j/4.0)*12+j*.45);if(j==0)curve.moveTo(xx,yy);else curve.lineTo(xx,yy);}p.setColor(0xffff3949);p.setStrokeWidth(3);c.drawPath(curve,p);p.setStyle(Paint.Style.FILL);txt(c,"Sessão DEMO: "+fmt(demoKm,"km")+"  •  "+fmt(demoSeconds/60,"min")+"  •  média "+fmt(demoLiters>0?demoKm/demoLiters:Double.NaN,"km/l"),192,376,13,0xffaab4c3,false);}rect(c,176,398,376,38,0xff202630);txt(c,real?"Registro real indisponível":"Salvar / reiniciar viagem DEMO",190,422,14,Color.WHITE,true);rect(c,568,398,376,38,0xff202630);txt(c,"Histórico / compartilhar",582,422,14,Color.WHITE,true);}
 c.restore();if(running||real)postInvalidateDelayed(250);return;
 }
 rect(c,176,66,768,250,0xff121820);
 gauge(c,347,177,"VELOCIDADE",Double.isNaN(sp)?"—":""+(int)sp,"km/h",Double.isNaN(sp)?0:(float)Math.max(0,Math.min(1,sp/220)),220);
 gauge(c,773,177,"ROTAÇÃO",Double.isNaN(rr)?"—":String.format(new Locale("pt","BR"),"%.1f",rr),"x1000 rpm",Double.isNaN(rr)?0:(float)Math.max(0,Math.min(1,rr/8)),8);
 rect(c,524,85,72,60,0xff242c37);p.setTextAlign(Paint.Align.CENTER);txt(c,real?"—":"D",560,116,30,Color.WHITE,true);txt(c,"CVT",560,135,12,0xffaab4c3,false);p.setTextAlign(Paint.Align.LEFT);
 c.save();c.translate(560,211);c.scale(.82f,.82f);c.translate(-480,-220);car(c);c.restore();
 tile(c,176,326,184,"Motor",real?(live&&!Double.isNaN(l.temp)?(int)l.temp+" °C":"—"):"90 °C");
 tile(c,370,326,184,"CVT",real?"—":"84 °C");
 tile(c,564,326,184,"Tensão adaptador",real?(live?fmt(l.volts,"V"):"—"):"13,9 V");
 tile(c,758,326,186,"Combustível",real?(live?fmt(l.value(47),"%"):"—"):"62 %");
 txt(c,real?"Consumo —   •   Autonomia —":"DEMO  •  Consumo "+fmt(12.4+1.5*Math.sin(t/7),"km/l")+"   •   Autonomia 420 km",180,423,13,0xffaab4c3,false);
 c.restore();if(running||real)postInvalidateDelayed(250);
 }
 @Override public boolean onTouchEvent(MotionEvent e){if(e.getAction()==MotionEvent.ACTION_UP&&scale>0){float x=(e.getX()-ox)/scale,y=(e.getY()-oy)/scale;if(x>=12&&x<=150){if(y>=76&&y<=128)page=0;else if(y>=136&&y<=188)page=1;else if(y>=196&&y<=248)page=2;else if(y>=256&&y<=308)page=3;else if(y>=316&&y<=368)page=4;else if(y>=378&&y<=430){if(real)stopLink();else running=!running;last=0;}}else if(x>=176&&x<=944){if(page==2){if(y>=156&&y<=226)diagnostics();else if(y>=236&&y<=306)parserTest();else if(y>=316&&y<=386){if(x<560){if(real)dtcReal();else dtcDemo();}else dtcTest();}else if(y>=396&&y<=440){if(x<560)history("dtc_history","Histórico DTC • real e demo");else cvtExperimental();}}else if(page==3&&y>=68&&y<425){int i=(int)((y-68)/51);if(i==0)chooseDevice();else if(i==1||i==2){stopLink();real=i==2;}else if(i==3)diagnostics();else if(i==4)parserTest();else if(i==5)appearance();else if(i==6)aaReport();}else if(page==4&&y>=395&&y<=440){if(x<560&&!real){saveRecord("trip_history","DEMO: "+fmt(demoKm,"km")+" | "+fmt(demoSeconds/60,"min")+" | "+fmt(demoLiters>0?demoKm/demoLiters:Double.NaN,"km/l"));demoKm=demoLiters=demoSeconds=0;}else if(x>=560)history("trip_history","Viagens • registros simulados");}}invalidate();performClick();}return true;}
 @Override public boolean performClick(){super.performClick();return true;}
 }
}
