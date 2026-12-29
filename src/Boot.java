package com.ghanem.chargeme;
import android.content.*;
public class Boot extends BroadcastReceiver {
 public void onReceive(Context c, Intent i){
  if(c.getSharedPreferences("battery",0).getBoolean("on",false))
   c.startForegroundService(new Intent(c,Watch.class));
 }
}
