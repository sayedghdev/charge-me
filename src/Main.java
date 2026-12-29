package com.ghanem.chargeme;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
public class Main extends Activity {
 final int bg=0xff09191d,mint=0xff68f4be,white=0xfff2fbfa,gray=0xffaac5c5;
 LinearLayout box;
 TextView status,mode;
 SharedPreferences prefs;
 int percent=-1;
 View dial;
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 TextView label(String s,int size,int color,int gap){
  TextView v=new TextView(this);v.setText(s);v.setTextColor(color);v.setTextSize(size);
  v.setGravity(17);v.setPadding(dp(8),dp(5),dp(8),dp(5));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(gap);
  box.addView(v,lp);return v;
 }
 TextView button(String s,int color,View.OnClickListener click){
  TextView v=label(s,18,color==mint?bg:white,12);
  GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(17));
  v.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x55000000),g,null));
  v.setMinHeight(dp(56));v.setTypeface(Typeface.DEFAULT_BOLD);v.setOnClickListener(click);return v;
 }
 public void onCreate(Bundle b){
  super.onCreate(b);Watch.channels(this);prefs=getSharedPreferences("battery",0);
  getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(bg);
  box=new LinearLayout(this);box.setOrientation(1);box.setGravity(17);box.setPadding(dp(26),dp(24),dp(26),dp(24));
  scroll.addView(box);setContentView(scroll);
  label("Charge Me",28,white,0).setTypeface(Typeface.DEFAULT_BOLD);
  status=label("",15,mint,0);
  dial=new View(this){
   Paint pen=new Paint(1);
   protected void onDraw(Canvas c){
    float x=getWidth()/2f,y=getHeight()/2f,r=Math.min(x,y)-dp(14);
    pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(dp(11));pen.setStrokeCap(Paint.Cap.ROUND);
    pen.setColor(0xff20383d);c.drawCircle(x,y,r,pen);
    pen.setColor(percent<=20?0xffffb579:mint);c.drawArc(x-r,y-r,x+r,y+r,-90,Math.max(0,percent)*3.6f,false,pen);
    pen.setStyle(Paint.Style.FILL);pen.setTextAlign(Paint.Align.CENTER);pen.setColor(white);
    pen.setTypeface(Typeface.DEFAULT_BOLD);pen.setTextSize(r*.52f);c.drawText(percent<0?"—":percent+"%",x,y+r*.11f,pen);
    pen.setTextSize(r*.15f);pen.setColor(gray);c.drawText("البطارية الآن",x,y+r*.42f,pen);
   }
  };box.addView(dial,-1,dp(224));
  label("اشحنّي عند 20٪ أو أقل",21,white,9).setTypeface(Typeface.DEFAULT_BOLD);
  label("كل 5 دقايق لحد ما توصل الشاحن",16,gray,0);
  mode=button("",mint,v->{if(enabled())toggle(false);else if(allowed(1))toggle(true);});
  button("جرّب التنبيه",0xff20383d,v->{if(allowed(2))test();});
  label("إعدادات صوت التنبيه",15,mint,10).setOnClickListener(v->settings());
 }
 boolean enabled(){return prefs.getBoolean("on",false);}
 void settings(){
  startActivity(new Intent("android.settings.CHANNEL_NOTIFICATION_SETTINGS")
   .putExtra("android.provider.extra.APP_PACKAGE",getPackageName())
   .putExtra("android.provider.extra.CHANNEL_ID",Watch.ALERT));
 }
 boolean ready(){
  NotificationManager n=getSystemService(NotificationManager.class);
  return n.areNotificationsEnabled() && n.getNotificationChannel(Watch.ALERT).getImportance()>0;
 }
 boolean allowed(int code){
  if(Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0){
   requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},code);return false;
  }
  if(!ready()){settings();return false;}return true;
 }
 public void onRequestPermissionsResult(int code,String[] p,int[] result){
  if(ready()){if(code==1)toggle(true);else test();}
  else new AlertDialog.Builder(this).setMessage("فعّل الإشعارات عشان يوصلك التنبيه").setPositiveButton("الإعدادات",(d,w)->startActivity(new Intent("android.settings.APP_NOTIFICATION_SETTINGS").putExtra("android.provider.extra.APP_PACKAGE",getPackageName()))).setNegativeButton("رجوع",null).show();
 }
 void test(){if(percent>=0)Watch.alert(this,percent,true);}
 void toggle(boolean on){
  prefs.edit().putBoolean("on",on).remove("due").apply();
  Intent i=new Intent(this,Watch.class);
  if(on)startForegroundService(i);else stopService(i);
  refresh();
 }
 void refresh(){
  mode.setText(enabled()?"إيقاف المتابعة":"تشغيل المتابعة");
  status.setText(!enabled()?"المتابعة متوقفة":ready()?"المتابعة شغّالة":"الإشعارات مقفولة");
 }
 BroadcastReceiver receiver=new BroadcastReceiver(){public void onReceive(Context c,Intent i){
  percent=Watch.level(i);dial.invalidate();dial.setContentDescription("البطارية "+percent+"٪");
 }};
 protected void onResume(){super.onResume();refresh();registerReceiver(receiver,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
  if(enabled())startForegroundService(new Intent(this,Watch.class));}
 protected void onPause(){unregisterReceiver(receiver);super.onPause();}
}
