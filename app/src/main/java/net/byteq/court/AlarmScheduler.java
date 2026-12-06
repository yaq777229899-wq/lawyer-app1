package net.byteq.court;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

public class AlarmScheduler {
    private static final String PREFS = "daftar_alarms_prefs";
    private static final String KEY_ALARMS = "alarms_json";

    public static void saveAndScheduleAll(Context context, String jsonStr) {
        SharedPreferences sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        cancelAll(context, sp.getString(KEY_ALARMS, "[]"));
        sp.edit().putString(KEY_ALARMS, jsonStr).apply();
        scheduleAll(context, jsonStr);
    }

    public static void rescheduleAll(Context context) {
        SharedPreferences sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        scheduleAll(context, sp.getString(KEY_ALARMS, "[]"));
    }

    private static void cancelAll(Context context, String jsonStr) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        try {
            JSONArray arr = new JSONArray(jsonStr);
            for (int i = 0; i < arr.length(); i++) {
                int reqCode = arr.getJSONObject(i).optString("id", String.valueOf(i)).hashCode();
                Intent intent = new Intent(context, AlarmReceiver.class);
                int flags = PendingIntent.FLAG_UPDATE_CURRENT |
                    (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
                PendingIntent pi = PendingIntent.getBroadcast(context, reqCode, intent, flags);
                am.cancel(pi);
            }
        } catch (Exception ignored) {}
    }

    private static void scheduleAll(Context context, String jsonStr) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        long now = System.currentTimeMillis();
        try {
            JSONArray arr = new JSONArray(jsonStr);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                long triggerAt = obj.optLong("triggerAt", 0L);
                if (triggerAt <= now) continue;

                int reqCode = obj.optString("id", String.valueOf(i)).hashCode();
                Intent intent = new Intent(context, AlarmReceiver.class);
                intent.putExtra("id", reqCode);
                intent.putExtra("title", obj.optString("title", "دفتر المحامي"));
                intent.putExtra("body", obj.optString("body", ""));

                int flags = PendingIntent.FLAG_UPDATE_CURRENT |
                    (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
                PendingIntent pi = PendingIntent.getBroadcast(context, reqCode, intent, flags);

                boolean canExact = (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) || am.canScheduleExactAlarms();
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    if (canExact) {
                        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
                    } else {
                        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
                    }
                } else {
                    am.setExact(AlarmManager.RTC_WAKEUP, triggerAt, pi);
                }
            }
        } catch (Exception ignored) {}
    }
}
