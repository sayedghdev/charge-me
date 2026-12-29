package com.ghanem.chargeme;
import android.app.*;
import android.content.*;
import android.os.*;
public class Watch extends Service {
 static final String ALERT="charge", STATUS="monitor";
 static void channels(Context c){
  NotificationManager n=c.getSystemService(NotificationManager.class);
  NotificationChannel a=new NotificationChannel(ALERT,"تنبيه الشحن",4);
  a.enableVibration(true);
  n.createNotificationChannel(a);
  NotificationChannel s=new NotificationChannel(STATUS,"متابعة البطارية",2);
  s.setSound(null,null); s.setShowBadge(false);
  n.createNotificationChannel(s);
 }
 static Notification.Builder note(Context c,String ch){
  return new Notification.Builder(c,ch).setSmallIcon(R.drawable.bolt).setColor(0xff008565)
   .setContentIntent(PendingIntent.getActivity(c,0,new Intent(c,Main.class),PendingIntent.FLAG_IMMUTABLE));
 }
 static void alert(Context c,int p,boolean test){
  c.getSystemService(NotificationManager.class).notify(test?3:2,note(c,ALERT)
   .setContentTitle(test?"اشحنّي ⚡ · تجربة":"اشحنّي ⚡")
   .setContentText("البطارية "+p+"٪ — وصّل الشاحن").setAutoCancel(true)
   .setTimeoutAfter(test?12000:300000).build());
 }
 static int level(Intent i){
  if(i==null)return -1;
  int s=i.getIntExtra("scale",0),l=i.getIntExtra("level",-1);
  return s>0 && l>=0 ? Math.round(100f*l/s):-1;
 }
 Handler h=new Handler(Looper.getMainLooper());
 AlarmManager alarms;
 PendingIntent wake;
 Runnable tick=()->check(registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED)));
 BroadcastReceiver battery=new BroadcastReceiver(){
  public void onReceive(Context c,Intent i){check(i);}
 };
 public void onCreate(){
  super.onCreate(); channels(this);
  startForeground(1,note(this,STATUS).setContentTitle("Charge Me").setContentText("المتابعة شغّالة • التنبيه عند 20٪").setOngoing(true).setShowWhen(false).build());
  alarms=getSystemService(AlarmManager.class);
  wake=PendingIntent.getService(this,1,new Intent(this,Watch.class),PendingIntent.FLAG_IMMUTABLE);
  registerReceiver(battery,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
 }
 void check(Intent i){
  int p=level(i);
  if(p<0)return;
  SharedPreferences prefs=getSharedPreferences("battery",0);
  h.removeCallbacks(tick);
  if(p>20 || i.getIntExtra("plugged",0)!=0 || !prefs.getBoolean("on",false)){
   alarms.cancel(wake);
   getSystemService(NotificationManager.class).cancel(2);
   prefs.edit().remove("due").apply();
   return;
  }
  long now=SystemClock.elapsedRealtime(),due=prefs.getLong("due",0);
  if(now>=due || due>now+300000){
   alert(this,p,false);
   due=now+300000;
   prefs.edit().putLong("due",due).apply();
  }
  h.postDelayed(tick,due-now);
  alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP,due,wake);
 }
 public int onStartCommand(Intent i,int f,int id){
  tick.run(); return START_STICKY;
 }
 public void onDestroy(){
  unregisterReceiver(battery); h.removeCallbacks(tick); alarms.cancel(wake);
  getSystemService(NotificationManager.class).cancel(2); super.onDestroy();
 }
 public IBinder onBind(Intent i){return null;}
}
