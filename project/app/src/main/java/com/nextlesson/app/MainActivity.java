package com.nextlesson.app;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.graphics.Typeface;
import android.os.*;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.util.*;

public class MainActivity extends Activity {
    int day = LocalDate.now().getDayOfWeek().getValue();
    LinearLayout root, body;
    TextView countdown;
    final Handler handler = new Handler(Looper.getMainLooper());
    final String[] days = {"Пн","Вт","Ср","Чт","Пт","Сб","Вс"};
    final int bg = 0xff0a1830, fg = 0xfff5faff, muted = 0xffd0dfef;
    boolean settings;

    int dp(float n) { return Math.round(n * getResources().getDisplayMetrics().density); }

    Glass glass(int radius, Glass.Kind kind) {
        return new Glass(dp(radius), getResources().getDisplayMetrics().density, kind);
    }

    TextView text(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(null, Typeface.BOLD);
        return t;
    }

    LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    void pad(View v, int n) { v.setPadding(dp(n), dp(n), dp(n), dp(n)); }
    void space(LinearLayout l, int h) { l.addView(new View(this), new LinearLayout.LayoutParams(1, dp(h))); }

    TextView action(String s, Runnable r) {
        TextView t = text(s, 14, fg, true);
        pad(t, 12);
        t.setMinHeight(dp(48));
        t.setGravity(Gravity.CENTER);
        t.setBackground(glass(24, Glass.Kind.PANEL).button());
        t.setOnClickListener(v -> r.run());
        return t;
    }

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        settings = getIntent().getBooleanExtra("open_settings", false);
        getSharedPreferences("data", 0).edit().remove("widget_theme").remove("widget_text_color")
                .remove("widget_color_title").apply();
        Preset.firstRun(this);
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        if (i.getBooleanExtra("open_settings", false)) settings = true;
    }

    @Override public void onResume() {
        super.onResume();
        WidgetRefreshService.ensure(this);
        LessonWidget.refresh(this);
        render();
        handler.removeCallbacks(tick);
        handler.postDelayed(tick, 1000);
    }

    @Override public void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (countdown != null) updateClock(Store.state(MainActivity.this).remaining);
            handler.postDelayed(this, 1000);
        }
    };

    private void updateClock(long t) {
        countdown.setText(t > 0 ? String.format(Locale.ROOT, "%02d:%02d:%02d",
                t / 3600, t / 60 % 60, t % 60) : "—");
    }

    void render() {
        root = column();
        root.setBackgroundResource(R.drawable.lesson_backdrop);
        root.setPadding(dp(16), dp(12), dp(16), 0);
        setContentView(root);
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView logo = text("NextLesson", 27, fg, true);
        logo.setAutoSizeTextTypeUniformWithConfiguration(16, 27, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        logo.setSingleLine(true);
        header.addView(logo, new LinearLayout.LayoutParams(0, dp(48), 1));
        header.addView(action(settings ? "Назад" : "Настройки", () -> { settings = !settings; render(); }));
        root.addView(header);
        space(root, 12);
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        body = column();
        body.setPadding(0, dp(4), 0, dp(24));
        scroll.addView(body);
        countdown = null;
        if (settings) {
            showSettings();
        } else {
            addSummary(scroll);
            space(body, 20);
            body.addView(text("Расписание", 22, fg, true));
            space(body, 12);
            addWeek();
        }
    }

    private void addSummary(ScrollView scroll) {
        Store.State state = Store.state(this);
        Store.Lesson lesson = state.current != null ? state.current : state.next;
        LinearLayout hero = column();
        pad(hero, 20);
        Glass surface = glass(28, Glass.Kind.SUMMARY);
        hero.setBackground(surface);
        if (android.animation.ValueAnimator.areAnimatorsEnabled()) {
            scroll.setOnScrollChangeListener((v, x, y, oldX, oldY) -> surface.reflect(y));
        }
        int mint = 0xff99ffe5;
        if (lesson == null) {
            hero.addView(text("Свободное время", 24, fg, true));
            hero.addView(text("Добавь своё расписание", 14, muted, false));
        } else {
            TextView label = text(state.current != null ? "СЕЙЧАС ИДЁТ УРОК" : "СЛЕДУЮЩИЙ УРОК", 12, mint, true);
            label.setLetterSpacing(0.09f);
            hero.addView(label);
            space(hero, 8);
            hero.addView(text(lesson.name, 25, fg, true));
            space(hero, 4);
            String range = days[lesson.day - 1] + "  ·  " + Store.time(lesson.start) + "–" + Store.time(lesson.end);
            if (!TextUtils.isEmpty(lesson.room)) range += "  ·  Каб. " + lesson.room;
            hero.addView(text(range, 14, muted, false));
            space(hero, 14);
            View divider = new View(this);
            divider.setBackgroundColor(0x45ddf9ff);
            hero.addView(divider, new LinearLayout.LayoutParams(-1, dp(1)));
            space(hero, 10);
            LinearLayout clockRow = new LinearLayout(this);
            clockRow.setGravity(Gravity.CENTER_VERTICAL);
            clockRow.addView(text(state.current != null ? "До конца урока" : "До начала", 14, fg, false),
                    new LinearLayout.LayoutParams(0, -2, 1));
            countdown = text("", 27, mint, true);
            countdown.setFontFeatureSettings("tnum");
            countdown.setMaxLines(1);
            countdown.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
            countdown.setAutoSizeTextTypeUniformWithConfiguration(13, 27, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
            updateClock(state.remaining);
            clockRow.addView(countdown, new LinearLayout.LayoutParams(0, dp(40), 1.4f));
            hero.addView(clockRow);
            if (state.current != null && state.next != null) {
                space(hero, 4);
                hero.addView(text("Далее — " + state.next.name, 14, muted, false));
            }
        }
        body.addView(hero);
    }

    private void addWeek() {
        LinearLayout week = new LinearLayout(this);
        week.setBackground(glass(26, Glass.Kind.PANEL));
        pad(week, 4);
        LinearLayout lessons = column();
        for (int i = 1; i <= 7; i++) {
            final int selectedDay = i;
            TextView button = text(days[i - 1], 14, fg, true);
            button.setGravity(Gravity.CENTER);
            button.setMaxLines(1);
            button.setAutoSizeTextTypeUniformWithConfiguration(10, 14, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
            button.setOnClickListener(v -> {
                if (day == selectedDay) return;
                day = selectedDay;
                showDay(week, lessons);
            });
            week.addView(button, new LinearLayout.LayoutParams(0, dp(44), 1));
        }
        body.addView(week);
        space(body, 12);
        body.addView(lessons);
        showDay(week, lessons);
        space(body, 12);
        body.addView(action("+ Добавить урок", () -> edit(null)));
        space(body, 8);
        body.addView(action("Импорт со скриншота", () -> Extras.pick(this)));
    }

    private void showDay(LinearLayout week, LinearLayout lessons) {
        for (int i = 0; i < week.getChildCount(); i++) {
            TextView tab = (TextView) week.getChildAt(i);
            boolean selected = i + 1 == day;
            tab.setSelected(selected);
            tab.setTextColor(selected ? bg : fg);
            tab.setBackground(selected ? glass(22, Glass.Kind.SELECTED).button() : null);
        }
        lessons.removeAllViews();
        for (Store.Lesson item : Store.load(this)) {
            if (item.day != day) continue;
            LinearLayout card = column();
            card.setBackground(glass(20, Glass.Kind.PANEL).button());
            pad(card, 16);
            String time = Store.time(item.start) + "–" + Store.time(item.end);
            String room = TextUtils.isEmpty(item.room) ? "" : "    ·    Каб. " + item.room;
            card.addView(text(time + room, 13, 0xffa3ffe9, true));
            space(card, 4);
            card.addView(text(item.name, 19, fg, true));
            card.setOnClickListener(v -> edit(item));
            card.setContentDescription(item.name + ", " + time + room + ". Нажми для изменения");
            lessons.addView(card);
            space(lessons, 8);
        }
        if (lessons.getChildCount() == 0) {
            TextView empty = text("На этот день уроков нет", 16, muted, false);
            empty.setGravity(Gravity.CENTER);
            pad(empty, 20);
            lessons.addView(empty);
        }
    }

 void showSettings(){body.addView(text("NextLesson · версия " + BuildConfig.VERSION_NAME,20,fg,true));space(body,12);body.addView(action("Проверить обновления",()->Extras.updates(this)));space(body,8);body.addView(action("Скопировать расписание",()->Extras.exportText(this)));space(body,8);body.addView(action("Вставить расписание из текста",()->Extras.review(this,"",day)));space(body,24);body.addView(text("Расписание Рб-61",20,fg,true));space(body,8);
 body.addView(action("Подгруппа А / Б",()->Preset.choose(this,false)));space(body,8);
 body.addView(action("Восстановить стандартное расписание",()->Preset.restore(this)));space(body,24);
 body.addView(text("Прозрачность виджета",20,fg,true));space(body,12);
 android.content.SharedPreferences wp=getSharedPreferences("data",0);
 FrameLayout sample=new FrameLayout(this);ImageView sampleBg=new ImageView(this);sampleBg.setScaleType(ImageView.ScaleType.FIT_XY);
 sampleBg.setImageResource(R.drawable.widget_card_bg);
 sampleBg.setImageAlpha(wp.getInt("widget_opacity",95)*255/100);sample.addView(sampleBg,new FrameLayout.LayoutParams(-1,-1));
 LinearLayout sampleBody=column();pad(sampleBody,12);
 LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);
 top.addView(text("↗",18,0xffffffff,true),new LinearLayout.LayoutParams(dp(32),dp(22)));sampleBody.addView(top);
 LinearLayout previewColumns=new LinearLayout(this);previewColumns.setGravity(Gravity.CENTER_VERTICAL);
 LinearLayout left=column();left.setGravity(Gravity.CENTER_VERTICAL);
 TextView sampleTitle=text("Математика",28,0xfff3f5ff,true);sampleTitle.setMaxLines(2);
 sampleTitle.setAutoSizeTextTypeUniformWithConfiguration(13, 24, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
 left.addView(sampleTitle);space(left,5);left.addView(text("08:00–08:45",15,0xffe6ebf6,false));left.addView(text("Каб. 402",10,0xffd0dfef,false));previewColumns.addView(left,new LinearLayout.LayoutParams(0,-1,1));
 View line=new View(this);line.setBackgroundResource(R.drawable.widget_divider);LinearLayout.LayoutParams lpLine=new LinearLayout.LayoutParams(dp(1),dp(76));lpLine.setMargins(dp(6),0,dp(8),0);previewColumns.addView(line,lpLine);
 LinearLayout right=column();right.setGravity(Gravity.CENTER_VERTICAL);
 String[] previewNames={"Перерва - 5 хв","Електротех.","Перерва - 5 хв"};String[] previewTimes={"","08:50–09:35",""};
 for(int k=0;k<3;k++){LinearLayout rr=new LinearLayout(this);rr.setGravity(Gravity.CENTER_VERTICAL);TextView tt=text(previewNames[k],11,k==1?0xfff3f5ff:0xff71e4c0,true);tt.setMaxLines(1);rr.addView(tt,new LinearLayout.LayoutParams(0,-2,1));if(!previewTimes[k].isEmpty())rr.addView(text(previewTimes[k],9,0xffd4ddeb,false));right.addView(rr,new LinearLayout.LayoutParams(-1,0,1));}
 previewColumns.addView(right,new LinearLayout.LayoutParams(0,-1,1.2f));sampleBody.addView(previewColumns,new LinearLayout.LayoutParams(-1,0,1));sample.addView(sampleBody,new FrameLayout.LayoutParams(-1,-1));body.addView(sample,new LinearLayout.LayoutParams(-1,dp(160)));space(body,12);
 TextView opacityLabel=text("Прозрачность фона: "+(100-wp.getInt("widget_opacity",95))+"%",14,muted,false);body.addView(opacityLabel);
 SeekBar opacity=new SeekBar(this);opacity.setMax(100);opacity.setProgress(100-wp.getInt("widget_opacity",95));body.addView(opacity);
 opacity.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int value,boolean fromUser){opacityLabel.setText("Прозрачность фона: "+value+"%");sampleBg.setImageAlpha((100-value)*255/100);}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){wp.edit().putInt("widget_opacity",100-b.getProgress()).apply();LessonWidget.refresh(MainActivity.this);}});
 space(body,24);body.addView(action("Добавить виджет на рабочий стол",()->{AppWidgetManager m=AppWidgetManager.getInstance(this);if(m.isRequestPinAppWidgetSupported())m.requestPinAppWidget(new ComponentName(this,LessonWidget.class),null,null);else Toast.makeText(this,"Добавь виджет через меню рабочего стола",1).show();}));space(body,16);body.addView(text("Слева текущий урок или перемена, справа оставшиеся уроки и перемены на сегодня. Стрелка открывает приложение. Автоматическая проверка каждые 5 секунд при включённом экране. Android может ограничивать работу в фоне.",14,muted,false));space(body,32);body.addView(text("Удаление приложения",20,fg,true));space(body,8);body.addView(text("Расписание, настройки и виджеты будут удалены вместе с приложением.",14,muted,false));space(body,12);TextView remove=action("Полностью удалить NextLesson",()->confirmUninstall());remove.setTextColor(0xffffa5ad);body.addView(remove);}
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==Extras.PICK&&result==RESULT_OK)Extras.result(this,data);}
 void confirmUninstall(){new AlertDialog.Builder(this).setTitle("Удалить NextLesson?").setMessage("Все сохранённые уроки и настройки будут потеряны после удаления приложения. Android попросит подтвердить удаление.").setNegativeButton("Отмена",null).setPositiveButton("Продолжить",(d,w)->{try{Intent intent=new Intent(Intent.ACTION_DELETE,android.net.Uri.parse("package:"+getPackageName()));startActivity(intent);}catch(ActivityNotFoundException|SecurityException e){try{startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+getPackageName())));}catch(ActivityNotFoundException ex){Toast.makeText(this,"Удали приложение через настройки Android",Toast.LENGTH_LONG).show();}}}).show();}
 void edit(Store.Lesson old){LinearLayout f=column();pad(f,20);EditText name=new EditText(this),room=new EditText(this);name.setHint("Предмет");room.setHint("Кабинет");f.addView(name);f.addView(room);int[] times={old==null?480:old.start,old==null?525:old.end};if(old!=null){name.setText(old.name);room.setText(old.room);}for(int i=0;i<2;i++){final int k=i;TextView t=action((i==0?"Начало: ":"Конец: ")+Store.time(times[i]),()->{});t.setOnClickListener(v->new TimePickerDialog(this,(p,h,m)->{times[k]=h*60+m;t.setText((k==0?"Начало: ":"Конец: ")+Store.time(times[k]));},times[k]/60,times[k]%60,true).show());f.addView(t);space(f,8);}AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle(old==null?"Новый урок":"Изменить урок").setView(f).setNegativeButton("Отмена",null).setPositiveButton("Сохранить",null);if(old!=null)b.setNeutralButton("Удалить",(x,y)->{ArrayList<Store.Lesson>a=Store.load(this);a.removeIf(l->l.day==old.day&&l.start==old.start&&l.name.equals(old.name));Store.save(this,a);render();});AlertDialog dialog=b.create();dialog.setOnShowListener(x->dialog.getButton(-1).setOnClickListener(v->{String n=name.getText().toString().trim();if(n.isEmpty()||times[1]<=times[0]){name.setError("Укажи предмет и корректное время");return;}ArrayList<Store.Lesson>a=Store.load(this);if(old!=null)a.removeIf(l->l.day==old.day&&l.start==old.start&&l.name.equals(old.name));for(Store.Lesson l:a)if(l.day==day&&times[0]<l.end&&times[1]>l.start){name.setError("Уроки пересекаются");return;}a.add(new Store.Lesson(day,times[0],times[1],n,room.getText().toString()));Store.save(this,a);dialog.dismiss();render();}));dialog.show();}
}
