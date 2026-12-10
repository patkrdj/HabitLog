package com.example.habitlog;

import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;

import java.util.ArrayList;
import java.util.List;

/** 위젯 목록의 줄을 만든다. 습관이 위젯보다 많으면 목록이 스크롤된다. */
public class HabitWidgetService extends RemoteViewsService {
    @Override
    public RemoteViewsFactory onGetViewFactory(Intent intent) {
        return new Rows(getApplicationContext());
    }

    private static final class Rows implements RemoteViewsFactory {
        private final Context context;
        private List<HabitStore.Item> items = new ArrayList<>();

        Rows(Context context) {
            this.context = context;
        }

        @Override
        public void onCreate() {
        }

        /** 위젯이 다시 그려질 때마다 기록 파일을 새로 읽는다. */
        @Override
        public void onDataSetChanged() {
            items = HabitStore.today(context).items;
        }

        @Override
        public void onDestroy() {
            items = new ArrayList<>();
        }

        @Override
        public int getCount() {
            return items.size();
        }

        @Override
        public RemoteViews getViewAt(int position) {
            RemoteViews row = new RemoteViews(context.getPackageName(), R.layout.widget_item);
            if (position < 0 || position >= items.size()) {
                return row;
            }
            HabitStore.Item item = items.get(position);
            row.setTextViewText(R.id.item_name, item.name);
            row.setImageViewResource(R.id.item_mark, markFor(item.state));
            boolean half = "half".equals(item.state);
            // 2분 버전을 끈 습관은 '2분' 단추를 빼고, 이름 칸이 그 자리까지 넓어진다
            row.setViewVisibility(R.id.item_half, item.mini ? View.VISIBLE : View.GONE);
            row.setInt(R.id.item_half, "setBackgroundResource", half ? R.drawable.widget_pill_on : R.drawable.widget_pill);
            row.setContentDescription(R.id.item_row, item.name + ", 지금 " + wordFor(item.state)
                    + ". 누르면 " + ("full".equals(item.state) ? "취소" : "했다로 기록"));
            row.setContentDescription(R.id.item_half, item.name + ", 2분 버전" + (half ? " 취소" : "으로 기록"));

            Intent full = new Intent();
            full.putExtra(HabitWidget.EXTRA_UID, item.uid);
            full.putExtra(HabitWidget.EXTRA_HALF, false);
            row.setOnClickFillInIntent(R.id.item_row, full);

            Intent twoMinutes = new Intent();
            twoMinutes.putExtra(HabitWidget.EXTRA_UID, item.uid);
            twoMinutes.putExtra(HabitWidget.EXTRA_HALF, true);
            row.setOnClickFillInIntent(R.id.item_half, twoMinutes);
            return row;
        }

        @Override
        public RemoteViews getLoadingView() {
            return null;
        }

        @Override
        public int getViewTypeCount() {
            return 1;
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public boolean hasStableIds() {
            return false;
        }

        private static int markFor(String state) {
            switch (state) {
                case "full":
                    return R.drawable.widget_mark_full;
                case "half":
                    return R.drawable.widget_mark_half;
                case "miss":
                    return R.drawable.widget_mark_miss;
                case "rest":
                    return R.drawable.widget_mark_rest;
                default:
                    return R.drawable.widget_mark_empty;
            }
        }

        private static String wordFor(String state) {
            switch (state) {
                case "full":
                    return "했다";
                case "half":
                    return "2분 버전";
                case "miss":
                    return "못 했다";
                case "rest":
                    return "쉬는 날";
                default:
                    return "아직";
            }
        }
    }
}
