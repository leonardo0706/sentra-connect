package br.com.sentraconnect.demo;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.google.android.apps.auto.sdk.CarActivity;
/** Static projection-only proof of concept: no OBD connection and no fabricated live values. */
public class SentraCarActivity extends CarActivity {
 @Override public void onCreate(Bundle state){
  AaDiagnostics.record(this,"CarActivity.onCreate before super");
  super.onCreate(state);
  AaDiagnostics.record(this,"CarActivity.onCreate after super");
  LinearLayout root=new LinearLayout(this);
  root.setOrientation(LinearLayout.VERTICAL);
  root.setGravity(Gravity.CENTER);
  root.setPadding(24,16,24,16);
  root.setBackgroundColor(Color.rgb(13,17,24));
  TextView title=new TextView(this);
  title.setText("SENTRA CONNECT");
  title.setTextSize(26);title.setTextColor(Color.WHITE);title.setGravity(Gravity.CENTER);
  root.addView(title);
  TextView metric=new TextView(this);
  metric.setText("90 °C");metric.setTextSize(52);metric.setTextColor(Color.rgb(242,75,73));metric.setGravity(Gravity.CENTER);
  root.addView(metric);
  TextView note=new TextView(this);
  note.setText("VALOR FIXO DE TESTE • NÃO É LEITURA DO VEÍCULO");
  note.setTextSize(12);note.setTextColor(Color.LTGRAY);note.setGravity(Gravity.CENTER);
  root.addView(note);
  setContentView(root);
  AaDiagnostics.record(this,"CarActivity.setContentView OK");
 }
}