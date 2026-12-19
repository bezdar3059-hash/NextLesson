package com.nextlesson.app;
import android.app.*;
import android.content.*;
import java.util.*;
final class Preset {
 static ArrayList<Store.Lesson> lessons(String group){
  ArrayList<Store.Lesson> a=new ArrayList<>();
  a.add(new Store.Lesson(1,480,525,"Охорона праці","406"));
  a.add(new Store.Lesson(1,530,575,"Біологія і екологія","405"));
  a.add(new Store.Lesson(1,580,625,"Фізика і астрономія","301"));
  a.add(new Store.Lesson(1,630,675,"Українська мова","401/406"));
  a.add(new Store.Lesson(1,680,725,"Математика","402"));
  a.add(new Store.Lesson(1,750,795,"Фізична культура",""));
  a.add(new Store.Lesson(1,800,845,"Українська література","401"));
  a.add(new Store.Lesson(2,480,525,"Математика","402"));
  a.add(new Store.Lesson(2,530,575,"Електротехніка","406"));
  a.add(new Store.Lesson(2,580,625,"Радіоелектроніка та основи телебачення","205"));
  a.add(new Store.Lesson(2,630,675,"Іноземна мова","101/406"));
  a.add(new Store.Lesson(2,680,725,"Громадянська освіта","403"));
  a.add(new Store.Lesson(2,750,795,"Фізична культура",""));
  a.add(new Store.Lesson(2,800,845,"Фізика і астрономія","301"));
  a.add(new Store.Lesson(4,480,525,"Електротехніка","406"));
  a.add(new Store.Lesson(4,530,575,"Географія","405"));
  a.add(new Store.Lesson(4,580,625,"Історія України","403"));
  a.add(new Store.Lesson(4,630,675,"Радіоелектроніка та основи телебачення","205"));
  a.add(new Store.Lesson(4,680,725,"Українська мова","401/406"));
  a.add(new Store.Lesson(4,750,795,"Хімія","405"));
  a.add(new Store.Lesson(4,800,845,"Іноземна мова","101/406"));
  a.add(new Store.Lesson(5,480,525,"Технологія обслуговування та ремонту РТА","25"));
  a.add(new Store.Lesson(5,530,575,"Технологія обслуговування та ремонту РТА","25"));
  a.add(new Store.Lesson(5,580,625,"Фізична культура",""));
  a.add(new Store.Lesson(5,630,675,"Громадянська освіта","403"));
  a.add(new Store.Lesson(5,680,725,"Математика","402"));
  a.add(new Store.Lesson(5,750,795,"Технологія обслуговування та ремонту РТА","25"));
  a.add(new Store.Lesson(5,800,845,"Фізика і астрономія","301"));
  int[][] times={{480,525},{530,575},{580,625},{630,675},{680,725},{750,795},{800,845},{850,895},{900,945},{950,995},{1000,1045},{1050,1095}};
  int start=group.equals("B")?6:0;
  for(int i=start;i<start+6;i++)a.add(new Store.Lesson(3,times[i][0],times[i][1],"Виробниче навчання","25"));
  a.sort(Comparator.comparingInt((Store.Lesson l)->l.day).thenComparingInt(l->l.start));
  return a;
 }
 static void firstRun(MainActivity a){
  android.content.SharedPreferences p=a.getSharedPreferences("data",0);
  if(p.contains("lessons")||p.getBoolean("preset_chosen",false))return;
  choose(a,true);
 }
 static void choose(MainActivity a,boolean first){
  android.content.SharedPreferences p=a.getSharedPreferences("data",0);
  String[] options={"Группа А · среда 08:00–13:15","Группа Б · среда 13:20–18:15"};
  new AlertDialog.Builder(a).setTitle(first?"Рб-61 · Выбери подгруппу":"Подгруппа Рб-61 · изменится только среда")
   .setItems(options,(d,i)->{
    String group=i==0?"A":"B";ArrayList<Store.Lesson> all;
    if(first||!p.contains("lessons"))all=lessons(group);
    else{all=Store.load(a);all.removeIf(l->l.day==3);for(Store.Lesson l:lessons(group))if(l.day==3)all.add(l);}
    p.edit().putString("preset_group",group).putBoolean("preset_chosen",true).apply();Store.save(a,all);a.render();
   }).setNegativeButton("Отмена",null).show();
 }
 static void restore(MainActivity a){
  android.content.SharedPreferences p=a.getSharedPreferences("data",0);
  new AlertDialog.Builder(a).setTitle("Восстановить расписание Рб-61?").setMessage("Это заменит все уроки стандартным расписанием выбранной подгруппы.").setNegativeButton("Отмена",null).setPositiveButton("Восстановить",(d,w)->{Store.save(a,lessons(p.getString("preset_group","A")));a.render();}).show();
 }
}
