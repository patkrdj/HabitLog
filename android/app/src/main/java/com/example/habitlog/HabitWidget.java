package com.example.habitlog;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.widget.RemoteViews;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * 홈 화면 위젯: 앱을 열지 않고 오늘의 습관을 체크한다(팁 4-3 마찰 줄이기, 5-4 마치자마자 기록하기).
 *
 * 습관 줄을 누르면 ●와 ○를 오가고, '2분'을 누르면 ◐와 ○를 오간다. 앱 화면과 같은 규칙이다.
 * 기록은 HabitStore로 앱과 같은 파일에 쓰고, 앱이 떠 있으면 페이지에 다시 읽으라고 알린다.
 * 날짜가 바뀌면 새 하루로 다시 그리도록 자정 조금 뒤에 한 번 깨운다.
 */
public class HabitWidget extends AppWidgetProvider {
    static final String ACTION_TOGGLE = "com.example.habitlog.widget.TOGGLE";
    static final String ACTION_REFRESH = "com.example.habitlog.widget.REFRESH";
    static final String EXTRA_UID = "uid";
    static final String EXTRA_HALF = "half";

    private static final int REQ_TOGGLE = 0;
    private static final int REQ_OPEN = 1;
    private static final int REQ_MIDNIGHT = 2;

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        render(context, manager, ids);
        manager.notifyAppWidgetViewDataChanged(ids, R.id.widget_list);
        scheduleMidnight(context);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id, Bundle options) {
        render(context, manager, new int[] {id});
    }

    @Override
    public void onEnabled(Context context) {
        scheduleMidnight(context);
    }

    @Override
    public void onDisabled(Context context) {
        AlarmManager alarms = context.getSystemService(AlarmManager.class);
        if (alarms != null) {
            alarms.cancel(midnightIntent(context));
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (ACTION_TOGGLE.equals(action)) {
            String uid = intent.getStringExtra(EXTRA_UID);
            boolean half = intent.getBooleanExtra(EXTRA_HALF, false);
            if (HabitStore.toggle(context, uid, half)) {
                MainActivity.dataChangedOutside();
            }
            refreshAll(context);
            return;
        }
        if (ACTION_REFRESH.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)) {
            refreshAll(context);
            return;
        }
        super.onReceive(context, intent);
    }

    /** 놓인 위젯을 모두 다시 그린다. 앱이 기록을 바꿨을 때도 부른다(어느 스레드에서든 된다). */
    static void refreshAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        if (manager == null) {
            return;
        }
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, HabitWidget.class));
        if (ids == null || ids.length == 0) {
            return;
        }
        render(context, manager, ids);
        manager.notifyAppWidgetViewDataChanged(ids, R.id.widget_list);
        scheduleMidnight(context);
    }

    @SuppressWarnings("deprecation")
    private static void render(Context context, AppWidgetManager manager, int[] ids) {
        HabitStore.Today today = HabitStore.today(context);
        String date = new SimpleDateFormat("M월 d일 EEEE", Locale.KOREAN).format(new Date());
        int total = today.items.size();
        String count = total > 0 ? today.doneCount() + " / " + total : "";
        // 기록이 아직 없으면 앱 열기 안내, 습관이 없으면 추가 안내, 습관은 있는데 오늘 할 습관이 없으면 쉬는 날 안내
        int emptyText = !today.ready ? R.string.widget_first_run
                : today.habitCount == 0 ? R.string.widget_empty : R.string.widget_rest_day;
        String empty = context.getString(emptyText);

        for (int id : ids) {
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_habits);
            views.setTextViewText(R.id.widget_date, date);
            views.setTextViewText(R.id.widget_count, count);
            views.setContentDescription(R.id.widget_header,
                    context.getString(R.string.widget_title) + ", " + date
                            + (total > 0 ? ", " + total + "개 중 " + today.doneCount() + "개 했어요" : "")
                            + ". 누르면 앱이 열려요");
            views.setTextViewText(R.id.widget_empty, empty);

            // 위젯마다 따로 목록을 받도록 위젯 번호를 주소에 넣는다
            Intent adapter = new Intent(context, HabitWidgetService.class);
            adapter.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
            adapter.setData(Uri.parse(adapter.toUri(Intent.URI_INTENT_SCHEME)));
            views.setRemoteAdapter(R.id.widget_list, adapter);
            views.setEmptyView(R.id.widget_list, R.id.widget_empty);
            views.setPendingIntentTemplate(R.id.widget_list, toggleTemplate(context));

            PendingIntent open = openApp(context);
            views.setOnClickPendingIntent(R.id.widget_header, open);
            views.setOnClickPendingIntent(R.id.widget_empty, open);
            manager.updateAppWidget(id, views);
        }
    }

    /** 목록의 줄마다 어떤 습관을 어떻게 바꿀지(fill-in)를 채워 넣는 틀. 채워 넣으려면 변경 가능해야 한다. */
    private static PendingIntent toggleTemplate(Context context) {
        Intent intent = new Intent(context, HabitWidget.class).setAction(ACTION_TOGGLE);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 31) {
            flags |= PendingIntent.FLAG_MUTABLE;
        }
        return PendingIntent.getBroadcast(context, REQ_TOGGLE, intent, flags);
    }

    /** 앱 아이콘을 누를 때와 같은 인텐트라서, 이미 떠 있는 앱을 앞으로 가져오고 화면을 새로 쌓지 않는다. */
    private static PendingIntent openApp(Context context) {
        Intent intent = new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setClass(context, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        return PendingIntent.getActivity(context, REQ_OPEN, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static PendingIntent midnightIntent(Context context) {
        Intent intent = new Intent(context, HabitWidget.class).setAction(ACTION_REFRESH);
        return PendingIntent.getBroadcast(context, REQ_MIDNIGHT, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /**
     * 자정 30초 뒤에 위젯을 새 하루로 다시 그린다. 정확한 시각 알람 권한이 필요 없는 알람이라
     * 기기가 잠들어 있으면 깨어날 때 울린다. 그때까지는 위젯을 볼 일도 없다.
     */
    private static void scheduleMidnight(Context context) {
        AlarmManager alarms = context.getSystemService(AlarmManager.class);
        if (alarms == null) {
            return;
        }
        Calendar next = Calendar.getInstance();
        next.add(Calendar.DAY_OF_MONTH, 1);
        next.set(Calendar.HOUR_OF_DAY, 0);
        next.set(Calendar.MINUTE, 0);
        next.set(Calendar.SECOND, 30);
        next.set(Calendar.MILLISECOND, 0);
        alarms.set(AlarmManager.RTC, next.getTimeInMillis(), midnightIntent(context));
    }
}
