package com.nextlesson.app;
import android.app.*;
import android.appwidget.AppWidgetManager;
import android.content.*;
import android.os.*;
import java.time.ZonedDateTime;

public final class WidgetRefreshService extends Service {
 private final Handler handler=new Handler(Looper.getMainLooper());
 private String lastState=null;
 private boolean registered=false;
 private final Runnable poll=new Runnable(){
  @Override public void run(){
   if(!hasWidgets(WidgetRefreshService.this)){stopSelf();return;}
   PowerManager power=(PowerManager)getSystemService(POWER_SERVICE);
   if(power==null||power.isInteractive()){
    ZonedDateTime now=ZonedDateTime.now();
    StringBuilder state=new StringBuilder(now.toLocalDate().toString());
    for(LessonWidget.Slot slot:LessonWidget.slots(WidgetRefreshService.this,now)){
     state.append('|').append(slot.start.toInstant()).append('/').append(slot.end.toInstant()).append('/').append(!now.isBefore(slot.start)).append('/').append(slot.lesson.name).append('/').append(slot.lesson.room);
    }
    String next=state.toString();
    if(!next.equals(lastState)){LessonWidget.refresh(WidgetRefreshService.this);lastState=next;}
    handler.postDelayed(this,5000);
   }
  }
 };
 private final BroadcastReceiver screen=new BroadcastReceiver(){
  @Override public void onReceive(Context context,Intent intent){
   handler.removeCallbacks(poll);
   if(Intent.ACTION_SCREEN_ON.equals(intent.getAction())){lastState=null;handler.post(poll);}
  }
 };
 private static boolean hasWidgets(Context c){
  return AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c,LessonWidget.class)).length>0;
 }
 static void ensure(Context c){
  if(!hasWidgets(c))return;
  Intent i=new Intent(c,WidgetRefreshService.class);
  try{if(Build.VERSION.SDK_INT>=26)c.startForegroundService(i);else c.startService(i);}catch(RuntimeException ignored){}
 }
 @Override public void onCreate(){
  super.onCreate();
  NotificationManager manager=getSystemService(NotificationManager.class);
  if(Build.VERSION.SDK_INT>=26){NotificationChannel channel=new NotificationChannel("widget_refresh","Оновлення віджета",NotificationManager.IMPORTANCE_LOW);channel.setShowBadge(false);manager.createNotificationChannel(channel);}
  PendingIntent open=PendingIntent.getActivity(this,921,new Intent(this,MainActivity.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  Notification.Builder builder=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,"widget_refresh"):new Notification.Builder(this);
  Notification notification=builder.setSmallIcon(android.R.drawable.ic_menu_today).setContentTitle("NextLesson").setContentText("Автоматичне оновлення розкладу").setContentIntent(open).setOngoing(true).setShowWhen(false).setPriority(Notification.PRIORITY_LOW).build();
  startForeground(921,notification);
  IntentFilter filter=new IntentFilter();filter.addAction(Intent.ACTION_SCREEN_ON);filter.addAction(Intent.ACTION_SCREEN_OFF);
  if(Build.VERSION.SDK_INT>=33)registerReceiver(screen,filter,Context.RECEIVER_NOT_EXPORTED);else registerReceiver(screen,filter);
  registered=true;
 }
 @Override public int onStartCommand(Intent intent,int flags,int startId){
  handler.removeCallbacks(poll);lastState=null;handler.post(poll);return START_STICKY;
 }
 @Override public void onDestroy(){
  handler.removeCallbacks(poll);if(registered)unregisterReceiver(screen);super.onDestroy();
 }
 @Override public IBinder onBind(Intent intent){return null;}
}
