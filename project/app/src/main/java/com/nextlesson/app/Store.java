package com.nextlesson.app;
import android.content.*; import java.util.*; import org.json.*; import java.time.*;
class Store {
 static class Lesson {int day,start,end; String name,room; Lesson(int d,int s,int e,String n,String r){day=d;start=s;end=e;name=n;room=r;}}
 static ArrayList<Lesson> load(Context c){if(!c.getSharedPreferences("data",0).contains("lessons"))return Preset.lessons(c.getSharedPreferences("data",0).getString("preset_group","A"));ArrayList<Lesson> a=new ArrayList<>();try{JSONArray j=new JSONArray(c.getSharedPreferences("data",0).getString("lessons","[]"));for(int i=0;i<j.length();i++){JSONObject o=j.getJSONObject(i);a.add(new Lesson(o.getInt("day"),o.getInt("start"),o.getInt("end"),o.getString("name"),o.getString("room")));}}catch(Exception ignored){} a.sort(Comparator.comparingInt((Lesson l)->l.day).thenComparingInt(l->l.start));return a;}
 static void save(Context c,ArrayList<Lesson>a){JSONArray j=new JSONArray();for(Lesson l:a)try{j.put(new JSONObject().put("day",l.day).put("start",l.start).put("end",l.end).put("name",l.name).put("room",l.room));}catch(Exception ignored){}c.getSharedPreferences("data",0).edit().putString("lessons",j.toString()).apply();LessonWidget.refresh(c);}
 static String time(int m){return String.format(Locale.ROOT,"%02d:%02d",m/60,m%60);}
 static class State {Lesson current,next; long remaining;}
 static State state(Context c){State s=new State();LocalDateTime n=LocalDateTime.now();int d=n.getDayOfWeek().getValue(),m=n.getHour()*60+n.getMinute();long best=Long.MAX_VALUE;for(Lesson l:load(c)){if(l.day==d&&l.start<=m&&m<l.end){s.current=l;s.remaining=(l.end-m)*60L-n.getSecond();}int delta=(l.day-d+7)%7;long t=(delta*1440L+l.start-m)*60-n.getSecond();if(t<=0)t+=604800;if(t<best){best=t;s.next=l;}}if(s.current==null&&s.next!=null)s.remaining=best;return s;}
 static int accent(Context c){return 0xff71e4c0;}
}
