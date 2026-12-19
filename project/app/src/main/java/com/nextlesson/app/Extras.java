package com.nextlesson.app;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.widget.*;
import com.googlecode.tesseract.android.TessBaseAPI;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.regex.*;
import org.json.*;

final class Extras {
 static final int PICK=743;
 static final String RELEASES="https://github.com/bezdar3059-hash/NextLesson/releases/latest";
 static final String API="https://api.github.com/repos/bezdar3059-hash/NextLesson/releases/latest";
 static void browse(MainActivity a,String url){try{a.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception e){Toast.makeText(a,"Не удалось открыть браузер",1).show();}}
 static void updates(MainActivity a) {
   Toast.makeText(a,"Проверяем обновления…",Toast.LENGTH_SHORT).show();
   new Thread(() -> {
     try {
       HttpURLConnection c=(HttpURLConnection)new URL(API).openConnection();
       c.setConnectTimeout(12000);
       c.setReadTimeout(12000);
       c.setRequestProperty("Accept","application/vnd.github+json");
       c.setRequestProperty("User-Agent","NextLesson/"+BuildConfig.VERSION_NAME);
       String raw;
       try (InputStream in=c.getInputStream(); ByteArrayOutputStream out=new ByteArrayOutputStream()) {
         copy(in,out);
         raw=out.toString("UTF-8");
       } finally {
         c.disconnect();
       }
       String tag=new JSONObject(raw).getString("tag_name");
       String[] parts=tag.replaceFirst("^v","").split("\\.");
       String[] installed=BuildConfig.VERSION_NAME.split("\\.");
       int major=Integer.parseInt(parts[0]), minor=Integer.parseInt(parts[1]);
       int localMajor=Integer.parseInt(installed[0]), localMinor=Integer.parseInt(installed[1]);
       boolean newer=major>localMajor || (major==localMajor && minor>localMinor);
       a.runOnUiThread(() -> {
         if (a.isFinishing() || a.isDestroyed()) return;
         AlertDialog.Builder b=new AlertDialog.Builder(a)
             .setTitle(newer?"Есть обновление":"Установлена актуальная версия")
             .setMessage("На телефоне "+BuildConfig.VERSION_NAME+" · На GitHub "+tag)
             .setNegativeButton("Закрыть",null);
         if (newer) b.setPositiveButton("Скачать",(d,w)->browse(a,RELEASES));
         b.show();
       });
     } catch (Exception ex) {
       a.runOnUiThread(() -> {
         if (a.isFinishing() || a.isDestroyed()) return;
         new AlertDialog.Builder(a).setTitle("Не удалось проверить обновления")
             .setMessage("Проверь подключение или открой страницу релиза на GitHub.")
             .setPositiveButton("Открыть в браузере",(d,w)->browse(a,RELEASES))
             .setNegativeButton("Закрыть",null).show();
       });
     }
   }).start();
 }
 static void pick(MainActivity a){
  Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);
  try{a.startActivityForResult(i,PICK);}catch(Exception e){Toast.makeText(a,"Галерея недоступна",1).show();}
 }
 static void copy(InputStream in,OutputStream out)throws IOException{byte[] b=new byte[32768];int n;while((n=in.read(b))!=-1)out.write(b,0,n);}
 static void result(MainActivity a,Intent data){
   if(data==null)return;ArrayList<Uri> uris=new ArrayList<>();if(data.getClipData()!=null){for(int i=0;i<data.getClipData().getItemCount();i++)uris.add(data.getClipData().getItemAt(i).getUri());}else if(data.getData()!=null)uris.add(data.getData());if(uris.isEmpty())return;
   int chosenDay=a.day;ProgressDialog progress=new ProgressDialog(a);progress.setMessage("Распознаём расписание…");progress.setCancelable(false);progress.show();
   new Thread(()->{StringBuilder result=new StringBuilder();TessBaseAPI tess=null;
    try{
     File dir=new File(a.getFilesDir(),"tesseract/tessdata");dir.mkdirs();
     for(String lang:new String[]{"ukr","rus","eng"}){File model=new File(dir,lang+".traineddata");if(!model.exists()){File tmp=new File(dir,lang+".tmp");try(InputStream in=a.getAssets().open("tessdata/"+lang+".traineddata");OutputStream out=new FileOutputStream(tmp)){copy(in,out);}if(!tmp.renameTo(model))throw new IOException("model");}}
     tess=new TessBaseAPI();if(!tess.init(dir.getParent(),"ukr+rus+eng"))throw new IOException("OCR init");
     tess.setPageSegMode(TessBaseAPI.PageSegMode.PSM_AUTO);
     for(Uri uri:uris){BitmapFactory.Options opt=new BitmapFactory.Options();opt.inJustDecodeBounds=true;try(InputStream in=a.getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,opt);}int sample=1;while(Math.max(opt.outWidth,opt.outHeight)/sample>3000)sample*=2;opt.inJustDecodeBounds=false;opt.inSampleSize=sample;Bitmap bm;try(InputStream in=a.getContentResolver().openInputStream(uri)){bm=BitmapFactory.decodeStream(in,null,opt);}if(bm==null)continue;try{tess.setImage(bm);result.append(tess.getUTF8Text()).append("\n\n");}finally{tess.clear();bm.recycle();}}
     String raw=result.toString();a.runOnUiThread(()->{progress.dismiss();review(a,raw,chosenDay);});
    }catch(Exception|LinkageError ex){a.runOnUiThread(()->{progress.dismiss();new AlertDialog.Builder(a).setTitle("Не удалось распознать").setMessage("Можно вставить текст расписания вручную.").setPositiveButton("Вставить текст",(d,w)->review(a,"",chosenDay)).setNegativeButton("Закрыть",null).show();});}finally{if(tess!=null)tess.recycle();}
   }).start();
 }
 static final String[] DAYS={"Пн","Вт","Ср","Чт","Пт","Сб","Вс"};
 static final Pattern TIMES=Pattern.compile("(?<!\\d)([0-2]?\\d)[:.]([0-5]\\d)\\s*[-–—−]\\s*([0-2]?\\d)[:.]([0-5]\\d)(?!\\d)");
 static int dayFor(String line,int fallback){String s=line.toLowerCase(Locale.ROOT).trim();String[] names={"пн|понеділок|понедельник","вт|вівторок|вторник","ср|середа|среда","чт|четвер|четверг","пт|п’ятниця|п'ятниця|пятница|пятниця","сб|субота|суббота","нд|вс|неділя|воскресенье"};for(int i=0;i<7;i++)if(s.matches("^(?:"+names[i]+")(?=\\s|\\||:|$).*"))return i+1;return fallback;}
 static ArrayList<Store.Lesson> parse(String raw,int chosen){
   ArrayList<Store.Lesson> rows=new ArrayList<>();int day=chosen;
   for(String line:raw.split("\\r?\\n")){day=dayFor(line,day);Matcher m=TIMES.matcher(line);if(!m.find())continue;int s=Integer.parseInt(m.group(1))*60+Integer.parseInt(m.group(2)),e=Integer.parseInt(m.group(3))*60+Integer.parseInt(m.group(4));if(Integer.parseInt(m.group(1))>23||Integer.parseInt(m.group(3))>23||e<=s)continue;
    String before=line.substring(0,m.start()).replaceFirst("(?iu)^\\s*(?:пн|вт|ср|чт|пт|сб|вс|нд)\\s*[|:]*\\s*","").trim();
    String after=line.substring(m.end()).replaceFirst("^\\s*[|:–—-]+\\s*","").trim();
    String name=after.isEmpty()?before:after,room="";if(name.contains("|")){String[] p=name.split("\\|",2);name=p[0].trim();room=p[1].trim();}
    if(name.isEmpty())name="Уточнить предмет";rows.add(new Store.Lesson(day,s,e,name,room));
   }return rows;
 }
 static String format(ArrayList<Store.Lesson> rows){StringBuilder b=new StringBuilder();for(Store.Lesson l:rows)b.append(DAYS[l.day-1]).append(" | ").append(Store.time(l.start)).append("-").append(Store.time(l.end)).append(" | ").append(l.name).append(" | ").append(l.room).append("\n");return b.toString();}
 static void review(MainActivity a,String raw,int day){
  ArrayList<Store.Lesson> rows=parse(raw,day);LinearLayout box=a.column();a.pad(box,16);
  box.addView(a.text("Проверь дни, предметы и время. Один урок в строке. Если время не распознано, добавь его вручную.",14,a.muted,false));
  EditText input=new EditText(a);input.setTextSize(14);input.setGravity(48);input.setMinLines(6);input.setMaxLines(10);input.setHint("Пн | 08:00-08:45 | Математика | 12");input.setText(rows.isEmpty()?raw:format(rows));box.addView(input);
  if(!raw.isEmpty()){box.addView(a.action("Посмотреть весь распознанный текст",()->new AlertDialog.Builder(a).setTitle("Исходный текст").setMessage(raw).setPositiveButton("Закрыть",null).show()));}
  AlertDialog d=new AlertDialog.Builder(a).setTitle("Проверка импорта").setView(box).setNegativeButton("Отмена",null).setPositiveButton("Проверить и сохранить",null).create();d.setOnShowListener(x->d.getButton(-1).setOnClickListener(v->{
    ArrayList<Store.Lesson> imported=parse(input.getText().toString(),day);if(imported.isEmpty()){input.setError("Нужна хотя бы одна строка с временем");return;}ArrayList<Store.Lesson> all=Store.load(a);int duplicates=0;for(Store.Lesson l:imported){boolean conflict=false;for(Store.Lesson existing:all)if(existing.day==l.day&&existing.start<l.end&&l.start<existing.end){conflict=true;break;}if(conflict)duplicates++;else all.add(l);}
    int added=imported.size()-duplicates;new AlertDialog.Builder(a).setTitle("Сохранить "+added+" уроков?").setMessage("Пересекающиеся с расписанием строки пропущены: "+duplicates+". Старые уроки не удаляются.").setNegativeButton("Назад",null).setPositiveButton("Сохранить",(q,w)->{Store.save(a,all);d.dismiss();a.render();}).show();
  }));d.show();
 }
 static void exportText(MainActivity a){
   String s=format(Store.load(a));((android.content.ClipboardManager)a.getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("NextLesson",s));Toast.makeText(a,"Расписание скопировано",1).show();
 }
}
