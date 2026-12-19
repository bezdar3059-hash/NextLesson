package com.nextlesson.app;
import android.content.*;
import android.widget.*;
import java.time.*;
import java.util.*;
public class LessonCardsService extends RemoteViewsService {
 @Override public RemoteViewsFactory onGetViewFactory(Intent intent){
  return new RemoteViewsFactory(){
   ArrayList<LessonWidget.Slot> rows=new ArrayList<>();ZonedDateTime now;
   public void onCreate(){onDataSetChanged();}
   public void onDataSetChanged(){now=ZonedDateTime.now();rows=LessonWidget.slots(LessonCardsService.this,now);}
   public void onDestroy(){rows.clear();}
   public int getCount(){return Math.max(1,rows.size()-1);}
   public RemoteViews getViewAt(int position){return LessonWidget.card(LessonCardsService.this,rows,Math.min(position+1,rows.size()),now);}
   public RemoteViews getLoadingView(){return null;}
   public int getViewTypeCount(){return 1;}
   public long getItemId(int position){return position+1<rows.size()?rows.get(position+1).start.toInstant().toEpochMilli():-1;}
   public boolean hasStableIds(){return true;}
  };
 }
}
