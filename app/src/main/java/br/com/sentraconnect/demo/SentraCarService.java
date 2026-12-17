package br.com.sentraconnect.demo;
import com.google.android.apps.auto.sdk.CarActivity;
import com.google.android.apps.auto.sdk.CarActivityService;
/** Experimental, unofficial Android Auto projection. */
public class SentraCarService extends CarActivityService {
 @Override public Class<? extends CarActivity> getCarActivity(){return SentraCarActivity.class;}
}