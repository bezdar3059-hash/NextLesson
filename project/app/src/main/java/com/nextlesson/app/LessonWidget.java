package com.nextlesson.app;
import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.os.*;
import android.widget.*;
import java.time.*;
import java.util.*;

public class LessonWidget extends AppWidgetProvider {
 static final String TICK="com.nextlesson.app.WIDGET_TICK";
 static final String[] DAYS={"Пн","Вт","Ср","Чт","Пт","Сб","Вс"};
 static class Slot {
  Store.Lesson lesson; ZonedDateTime start,end; boolean isBreak;
  Slot(Store.Lesson l,ZonedDateTime s,ZonedDateTime e){this(l,s,e,false);}
   Slot(Store.Lesson l,ZonedDateTime s,ZonedDateTime e,boolean br){lesson=l;start=s;end=e;isBreak=br;}
 }
 static ArrayList<Slot> slots(Context c,ZonedDateTime now){
  ArrayList<Slot> a=new ArrayList<>();
  LocalDate date=now.toLocalDate();
  for(Store.Lesson l:Store.load(c))if(l.day==date.getDayOfWeek().getValue()){
   ZonedDateTime start=date.atStartOfDay().plusMinutes(l.start).atZone(now.getZone());
   ZonedDateTime end=date.atStartOfDay().plusMinutes(l.end).atZone(now.getZone());
   if(end.isAfter(start))a.add(new Slot(l,start,end));
  }
  a.sort(Comparator.comparing(s->s.start));
  ArrayList<Slot> result=new ArrayList<>();Slot prev=null;
   for(Slot item:a){
    if(prev!=null&&item.start.isAfter(prev.end)){
     Store.Lesson br=new Store.Lesson(item.lesson.day,prev.lesson.end,item.lesson.start,"Перерва","");
     if(item.start.isAfter(now))result.add(new Slot(br,prev.end,item.start,true));
    }
    if(item.end.isAfter(now))result.add(item);
    if(prev==null||item.end.isAfter(prev.end))prev=item;
   }
   return result;
 }
 static boolean hasToday(Context c,ZonedDateTime now){
  for(Store.Lesson l:Store.load(c))if(l.day==now.getDayOfWeek().getValue())return true;
  return false;
 }
 static String shortName(String name,boolean compact){
  String n=name.trim(),k=n.toLowerCase(Locale.ROOT);
  if(k.startsWith("радіоелектроніка")||k.startsWith("радиоэлектроника"))return compact?"Радіоел.":"Радіоелектр.";
  if(k.startsWith("технологія обслуговування")||k.startsWith("технология обслуживания"))return "ТО та РТА";
  if(k.startsWith("виробниче навчання"))return compact?"Виробн.":"Виробн. навч.";
  if(k.startsWith("фізика і астрономія")||k.startsWith("фізика та астрономія"))return compact?"Фізика":"Фізика і астр.";
  if(k.startsWith("біологія і екологія")||k.startsWith("біологія та екологія"))return compact?"Біологія":"Біологія і екол.";
  if(k.startsWith("українська література"))return "Укр. літ.";
  if(k.startsWith("українська мова"))return "Укр. мова";
  if(k.startsWith("іноземна мова"))return "Іноз. мова";
  if(k.startsWith("громадянська освіта"))return "Громад. осв.";
  if(k.startsWith("фізична культура"))return "Фізкультура";
  if(k.startsWith("електротехніка"))return compact?"Електротех.":"Електротехніка";
  if(k.startsWith("історія україни"))return "Іст. України";
  if(k.startsWith("правила дорожнього руху"))return "ПДР";
  int max=compact?14:20;
  if(n.length()<=max)return n;
  return n.substring(0,max-1).trim()+"…";
 }
 static int titleColor(Context c){android.content.SharedPreferences p=c.getSharedPreferences("data",0);return p.getInt("widget_text_color",p.getBoolean("widget_color_title",false)?Store.accent(c):0xfff3f5ff);}
 static RemoteViews card(Context c,ArrayList<Slot> a,int pos,ZonedDateTime now){
  RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget_card);
  v.setTextColor(R.id.up_name,titleColor(c));
  v.setViewVisibility(R.id.up_details,android.view.View.VISIBLE);
  v.setViewVisibility(R.id.up_room,android.view.View.GONE);
  v.setTextViewText(R.id.up_room,"");
  v.setTextViewTextSize(R.id.up_name,android.util.TypedValue.COMPLEX_UNIT_SP,12);
  if(pos>=a.size()){v.setTextViewText(R.id.up_name,"Больше нет");v.setTextViewText(R.id.up_time,"");return v;}
  Slot s=a.get(pos);Store.Lesson l=s.lesson;
  if(s.isBreak){
   v.setTextViewText(R.id.up_name,"Перерва - "+(l.end-l.start)+" хв");
   v.setTextColor(R.id.up_name,0xff71e4c0);
   v.setTextViewTextSize(R.id.up_name,android.util.TypedValue.COMPLEX_UNIT_SP,11);
   v.setViewVisibility(R.id.up_details,android.view.View.GONE);
   return v;
  }
  v.setTextViewText(R.id.up_name,shortName(l.name,true));
  String range=Store.time(l.start)+"–"+Store.time(l.end);
  if(!s.start.toLocalDate().equals(now.toLocalDate()))range=DAYS[l.day-1]+" "+range;
  v.setTextViewText(R.id.up_time,range);
  if(l.room!=null&&!l.room.trim().isEmpty()){
   v.setViewVisibility(R.id.up_room,android.view.View.VISIBLE);
   v.setTextViewText(R.id.up_room,"Каб. "+l.room.trim());
  }
  return v;
 }
 static void refresh(Context c){
  AppWidgetManager m=AppWidgetManager.getInstance(c);
  int[] ids=m.getAppWidgetIds(new ComponentName(c,LessonWidget.class));
  for(int id:ids)render(c,m,id);schedule(c,ids.length>0);
 }
 @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){for(int id:ids)render(c,m,id);schedule(c,ids.length>0);WidgetRefreshService.ensure(c); }
 @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle opts){render(c,m,id);schedule(c,true);}
 @Override public void onDisabled(Context c){schedule(c,false);c.stopService(new Intent(c,WidgetRefreshService.class));}
 @Override public void onReceive(Context c,Intent i){
  super.onReceive(c,i);String action=i.getAction();
  if(TICK.equals(action)||Intent.ACTION_TIME_CHANGED.equals(action)||Intent.ACTION_TIMEZONE_CHANGED.equals(action)||Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)||Intent.ACTION_BOOT_COMPLETED.equals(action))refresh(c);
 }
 static PendingIntent tickIntent(Context c){return PendingIntent.getBroadcast(c,710,new Intent(c,LessonWidget.class).setAction(TICK),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 static void schedule(Context c,boolean enabled){
  AlarmManager alarm=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);if(alarm==null)return;
  PendingIntent pi=tickIntent(c);alarm.cancel(pi);if(!enabled)return;
  ZonedDateTime now=ZonedDateTime.now();ArrayList<Slot> a=slots(c,now);
  ZonedDateTime boundary=now.toLocalDate().plusDays(1).atStartOfDay(now.getZone());
  if(!a.isEmpty()){Slot first=a.get(0);boundary=now.isBefore(first.start)?first.start:first.end;}
  long when=boundary.toInstant().toEpochMilli()+350;
  try{
   if(Build.VERSION.SDK_INT<31||alarm.canScheduleExactAlarms())alarm.setExactAndAllowWhileIdle(AlarmManager.RTC,when,pi);
   else alarm.setAndAllowWhileIdle(AlarmManager.RTC,when,pi);
  }catch(SecurityException ex){alarm.setAndAllowWhileIdle(AlarmManager.RTC,when,pi);}
 }
 static void render(Context c,AppWidgetManager m,int id){
  ZonedDateTime now=ZonedDateTime.now();ArrayList<Slot> a=slots(c,now);
  RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget);
  android.content.SharedPreferences p=c.getSharedPreferences("data",0);
  v.setImageViewResource(R.id.widget_background,R.drawable.widget_card_bg);
  v.setInt(R.id.widget_background,"setImageAlpha",Math.max(0,Math.min(255,p.getInt("widget_opacity",95)*255/100)));
  v.setTextColor(R.id.current_title,titleColor(c));
  v.setViewVisibility(R.id.current_day,android.view.View.VISIBLE);
  v.setViewVisibility(R.id.current_title,android.view.View.VISIBLE);
  v.setViewVisibility(R.id.current_break,android.view.View.GONE);
  v.setViewVisibility(R.id.current_time,android.view.View.VISIBLE);
  v.setViewVisibility(R.id.current_countdown,android.view.View.GONE);
  v.setViewVisibility(R.id.current_countdown_label,android.view.View.GONE);
  v.setChronometer(R.id.current_countdown,SystemClock.elapsedRealtime(),null,false);
  if(a.isEmpty()){boolean done=hasToday(c,now);v.setTextViewText(R.id.current_title,done?"Уроки окончены":"Нет уроков");v.setTextViewText(R.id.current_time,done?"На сегодня всё":"Сегодня выходной");v.setTextViewText(R.id.current_day,"");}
  else{
   Slot first=a.get(0);
   if(first.isBreak){
    v.setViewVisibility(R.id.current_title,android.view.View.GONE);
    v.setViewVisibility(R.id.current_break,android.view.View.VISIBLE);
   }else v.setTextViewText(R.id.current_title,shortName(first.lesson.name,false));
   v.setTextViewText(R.id.current_time,Store.time(first.lesson.start)+"–"+Store.time(first.lesson.end));
   String day=first.start.toLocalDate().equals(now.toLocalDate())?"":first.start.toLocalDate().equals(now.toLocalDate().plusDays(1))?"Завтра":DAYS[first.lesson.day-1];
   if(!now.isBefore(first.start)&&now.isBefore(first.end)){
    long remaining=Math.max(0,Duration.between(now,first.end).toMillis());
    v.setViewVisibility(R.id.current_time,android.view.View.GONE);
    v.setViewVisibility(R.id.current_countdown,android.view.View.VISIBLE);
    v.setChronometerCountDown(R.id.current_countdown,true);
    v.setTextViewTextSize(R.id.current_countdown,android.util.TypedValue.COMPLEX_UNIT_SP,18);
    v.setChronometer(R.id.current_countdown,SystemClock.elapsedRealtime()+remaining,null,true);
    v.setViewVisibility(R.id.current_countdown_label,android.view.View.VISIBLE);
    v.setTextViewText(R.id.current_countdown_label,first.isBreak?"До уроку":"До кінця уроку");
    v.setTextViewText(R.id.current_day,first.isBreak||first.lesson.room==null||first.lesson.room.trim().isEmpty()?"":"Каб. "+first.lesson.room.trim());
   }else v.setTextViewText(R.id.current_day,first.isBreak?(first.lesson.end-first.lesson.start)+" хв":first.lesson.room==null||first.lesson.room.trim().isEmpty()?day:"Каб. "+first.lesson.room.trim());
  }
  if(a.isEmpty()||a.get(0).isBreak||a.get(0).lesson.room==null||a.get(0).lesson.room.trim().isEmpty())v.setViewVisibility(R.id.current_day,android.view.View.GONE);
  if(Build.VERSION.SDK_INT>=31){
   RemoteViews.RemoteCollectionItems.Builder b=new RemoteViews.RemoteCollectionItems.Builder().setHasStableIds(true).setViewTypeCount(1);
   if(a.size()<=1)b.addItem(-1,card(c,a,a.size(),now));else for(int i=1;i<a.size();i++)b.addItem(a.get(i).start.toInstant().toEpochMilli(),card(c,a,i,now));
   v.setRemoteAdapter(R.id.widget_list,b.build());
  }else{
   Intent adapter=new Intent(c,LessonCardsService.class).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);
   adapter.setData(android.net.Uri.parse("nextlesson://list/"+id));
   v.setRemoteAdapter(R.id.widget_list,adapter);
  }
  v.setOnClickPendingIntent(R.id.widget_open,PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
  m.updateAppWidget(id,v);
  if(Build.VERSION.SDK_INT<31)m.notifyAppWidgetViewDataChanged(id,R.id.widget_list);
 }
}
