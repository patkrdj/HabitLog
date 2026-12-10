package com.example.habitlog;

import android.content.Context;
import android.util.AtomicFile;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * 기록 파일(files/habitlog-data.json) 하나를 앱 화면과 홈 화면 위젯이 함께 쓴다.
 *
 * 둘이 서로의 기록을 덮어쓰지 않도록 파일 쓰기는 모두 이 클래스를 거치고, 쓸 때마다 판 번호(rev)를 올린다.
 * 화면은 자기가 읽은 판 번호를 들고 쓴다(writeIf). 그사이 위젯이 파일을 바꿨으면 쓰기가 거절되고,
 * 화면은 파일을 다시 읽어 자기 변경과 위젯의 변경을 합친 뒤 다시 쓴다.
 * 판 번호는 앱 프로세스 안에서만 센다. 프로세스가 새로 뜨면 화면도 파일을 처음부터 다시 읽는다.
 *
 * 파일을 쓸 때마다 바로 앞 내용을 habitlog-data.prev.json으로 한 벌 남긴다.
 * 이 폴더는 앱을 업데이트해도 지워지지 않고, 안드로이드 자동 백업에도 들어간다.
 */
final class HabitStore {
    private static final String TAG = "HabitLog";
    private static final String DATA_FILE = "habitlog-data.json";
    private static final String PREV_FILE = "habitlog-data.prev.json";
    private static final String[] STATES = {"empty", "full", "half", "miss", "rest"};

    /** writeIf: 그사이 다른 쪽이 파일을 바꿔서 쓰지 않았다 */
    static final int CONFLICT = -1;
    /** writeIf: 파일에 쓰지 못했다 */
    static final int FAILED = -2;

    private static final Object LOCK = new Object();
    private static int rev = 0;

    private HabitStore() {
    }

    /** 위젯 한 줄에 보여 줄 오늘의 습관 하나. mini가 false면 2분 버전을 끈 습관이라 '2분' 단추를 빼고 ●만 기록한다 */
    static final class Item {
        final String uid;
        final String name;
        final String state;
        final boolean mini;

        Item(String uid, String name, String state, boolean mini) {
            this.uid = uid;
            this.name = name;
            this.state = state;
            this.mini = mini;
        }
    }

    /**
     * 위젯이 보여 줄 오늘. ready가 false면 아직 기록 파일이 없다(앱을 한 번도 열지 않았다).
     * items는 오늘 하는 습관만, habitCount는 요일과 상관없이 지금 쓰는 습관 수다(보관한 습관은 세지 않는다).
     */
    static final class Today {
        final String dayKey;
        final List<Item> items = new ArrayList<>();
        boolean ready;
        int habitCount;

        Today(String dayKey) {
            this.dayKey = dayKey;
        }

        int doneCount() {
            int n = 0;
            for (Item it : items) {
                if ("full".equals(it.state) || "half".equals(it.state)) {
                    n++;
                }
            }
            return n;
        }
    }

    private static File file(Context c, String name) {
        return new File(c.getFilesDir(), name);
    }

    /** 화면과 같은 날짜 칸 이름(기기 시간대 기준 YYYY-MM-DD) */
    static String dayKey(Date date) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date);
    }

    private static String isoNow() {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US);
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        return f.format(new Date());
    }

    private static boolean isState(String s) {
        for (String st : STATES) {
            if (st.equals(s)) {
                return true;
            }
        }
        return false;
    }

    /** AtomicFile로 쓴다. 쓰는 도중 앱이 꺼져도 이전 내용이 남는다. */
    private static boolean writeAtomic(File f, String text) {
        AtomicFile atomic = new AtomicFile(f);
        FileOutputStream out = null;
        try {
            out = atomic.startWrite();
            out.write(text.getBytes(StandardCharsets.UTF_8));
            atomic.finishWrite(out);
            return true;
        } catch (IOException e) {
            if (out != null) {
                atomic.failWrite(out);
            }
            Log.e(TAG, "Could not write " + f.getName(), e);
            return false;
        }
    }

    private static String readLocked(Context c) {
        File f = file(c, DATA_FILE);
        if (!f.exists() && !new File(f.getPath() + ".bak").exists()) {
            return "";
        }
        try {
            return new String(new AtomicFile(f).readFully(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            Log.e(TAG, "Could not read data", e);
            return "";
        }
    }

    /** 바로 앞 내용을 .prev.json으로 남기고 새 내용을 쓴 뒤 판 번호를 올린다. LOCK 안에서만 부른다. */
    private static boolean replaceLocked(Context c, String current, String text) {
        if (!current.isEmpty()) {
            writeAtomic(file(c, PREV_FILE), current);
        }
        if (!writeAtomic(file(c, DATA_FILE), text)) {
            return false;
        }
        rev++;
        return true;
    }

    /** 저장된 기록. 아직 없으면 빈 문자열 */
    static String read(Context c) {
        synchronized (LOCK) {
            return readLocked(c);
        }
    }

    static int rev() {
        synchronized (LOCK) {
            return rev;
        }
    }

    /** "판번호:기록" 한 줄. 판 번호와 내용을 한 번에 읽어야 그 사이에 끼어든 쓰기를 놓치지 않는다. */
    static String readWithRev(Context c) {
        synchronized (LOCK) {
            return rev + ":" + readLocked(c);
        }
    }

    /**
     * 화면이 읽은 판(baseRev) 그대로일 때만 기록 전체를 쓴다.
     * 쓰면 새 판 번호를, 내용이 같으면 지금 판 번호를, 그사이 파일이 바뀌었으면 CONFLICT를 돌려준다.
     */
    static int writeIf(Context c, String text, int baseRev) {
        if (text == null || text.isEmpty()) {
            return FAILED;
        }
        synchronized (LOCK) {
            if (baseRev != rev) {
                return CONFLICT;
            }
            String current = readLocked(c);
            if (current.equals(text)) {
                return rev;
            }
            return replaceLocked(c, current, text) ? rev : FAILED;
        }
    }

    /** 기록을 따로 한 벌 남긴다(백업 불러오기 전, 읽을 수 없는 기록). 이름에는 영문, 숫자, - 만 쓴다. */
    static boolean keepCopy(Context c, String tag, String text) {
        if (tag == null || text == null) {
            return false;
        }
        String safe = tag.replaceAll("[^a-zA-Z0-9-]", "");
        if (safe.isEmpty()) {
            return false;
        }
        synchronized (LOCK) {
            return writeAtomic(file(c, "habitlog-data." + safe + ".json"), text);
        }
    }

    /** 위젯에 보여 줄 오늘의 습관과 체크 상태 */
    static Today today(Context c) {
        Today t = new Today(dayKey(new Date()));
        String text = read(c);
        if (text.isEmpty()) {
            return t;
        }
        try {
            JSONObject db = new JSONObject(text);
            JSONArray habits = db.optJSONArray("habits");
            JSONObject days = db.optJSONObject("days");
            JSONObject rec = days != null ? days.optJSONObject(t.dayKey) : null;
            JSONObject s = rec != null ? rec.optJSONObject("s") : null;
            t.ready = true;
            if (habits == null) {
                return t;
            }
            // 화면과 같은 요일 번호: 0(일)부터 6(토)까지
            int weekday = Calendar.getInstance().get(Calendar.DAY_OF_WEEK) - 1;
            for (int i = 0; i < habits.length(); i++) {
                JSONObject h = habits.optJSONObject(i);
                if (h == null) {
                    continue;
                }
                String uid = h.optString("uid", "");
                String name = h.optString("name", "").trim();
                if (uid.isEmpty() || name.isEmpty()) {
                    continue;
                }
                t.habitCount++;
                if (!scheduledOn(h.optJSONArray("weekdays"), weekday)) {
                    continue;
                }
                String st = s != null ? s.optString(uid, "empty") : "empty";
                t.items.add(new Item(uid, name, isState(st) ? st : "empty", !h.optBoolean("noMini", false)));
            }
        } catch (JSONException e) {
            Log.e(TAG, "Widget could not read data", e);
            t.items.clear();
        }
        return t;
    }

    /**
     * 위젯에서 누른 습관의 오늘 기록을 바꾼다. 앱 화면과 같은 규칙이다.
     * 습관을 누르면 ●와 ○를 오가고(✕, –였으면 ●), '2분'을 누르면 ◐와 ○를 오간다.
     * 기록의 다른 칸은 건드리지 않는다. 바꿨으면 true.
     */
    static boolean toggle(Context c, String uid, boolean half) {
        if (uid == null || uid.isEmpty()) {
            return false;
        }
        synchronized (LOCK) {
            String current = readLocked(c);
            if (current.isEmpty()) {
                return false;
            }
            try {
                JSONObject db = new JSONObject(current);
                JSONObject habit = findHabit(db, uid);
                // 2분 버전을 끈 습관은 ◐로 기록하지 않는다(위젯이 아직 예전 줄을 보여 주는 사이에 눌린 경우)
                if (habit == null || (half && habit.optBoolean("noMini", false))) {
                    return false;
                }
                String key = dayKey(new Date());
                JSONObject days = db.optJSONObject("days");
                if (days == null) {
                    days = new JSONObject();
                    db.put("days", days);
                }
                JSONObject rec = days.optJSONObject(key);
                if (rec == null) {
                    rec = new JSONObject();
                    days.put(key, rec);
                }
                JSONObject s = rec.optJSONObject("s");
                if (s == null) {
                    s = new JSONObject();
                    rec.put("s", s);
                }
                String target = half ? "half" : "full";
                String next = target.equals(s.optString(uid, "empty")) ? "empty" : target;
                if ("empty".equals(next)) {
                    s.remove(uid);
                } else {
                    s.put(uid, next);
                }
                db.put("updated", isoNow());
                return replaceLocked(c, current, db.toString());
            } catch (JSONException e) {
                Log.e(TAG, "Widget could not update data", e);
                return false;
            }
        }
    }

    /** 하는 요일 목록이 없거나 비어 있으면 매일 하는 습관이다. */
    private static boolean scheduledOn(JSONArray weekdays, int weekday) {
        if (weekdays == null || weekdays.length() == 0) {
            return true;
        }
        for (int i = 0; i < weekdays.length(); i++) {
            if (weekdays.optInt(i, -1) == weekday) {
                return true;
            }
        }
        return false;
    }

    private static JSONObject findHabit(JSONObject db, String uid) {
        JSONArray habits = db.optJSONArray("habits");
        if (habits == null) {
            return null;
        }
        for (int i = 0; i < habits.length(); i++) {
            JSONObject h = habits.optJSONObject(i);
            if (h != null && uid.equals(h.optString("uid", ""))) {
                return h;
            }
        }
        return null;
    }
}
