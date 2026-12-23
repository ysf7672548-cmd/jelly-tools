package com.jellytools.app;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Calendar;

public class Notifier {
    private static final String CHANNEL = "loans";
    private static final long WEEK_MS = 7L * 24 * 60 * 60 * 1000;

    /** Schedules the next daily check at 13:00 (approximate, battery friendly). */
    public static void schedule(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 13);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        if (c.getTimeInMillis() <= System.currentTimeMillis()) {
            c.add(Calendar.DAY_OF_YEAR, 1);
        }
        Intent i = new Intent(ctx, AlarmReceiver.class);
        PendingIntent pi = PendingIntent.getBroadcast(
                ctx, 0, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, c.getTimeInMillis(), pi);
    }

    /** Posts a notification if any saved loan is a week old or more. */
    public static void check(Context ctx) {
        String json = ctx.getSharedPreferences("jt", Context.MODE_PRIVATE)
                .getString("loans", "[]");
        int count = 0;
        String first = null;
        StringBuilder all = new StringBuilder();
        try {
            JSONArray arr = new JSONArray(json);
            long now = System.currentTimeMillis();
            for (int k = 0; k < arr.length(); k++) {
                JSONObject o = arr.getJSONObject(k);
                long ts = o.optLong("ts", now);
                if (now - ts >= WEEK_MS) {
                    String line = o.optString("n", "") + " · " + fmt(o.optDouble("a", 0)) + " ₪";
                    if (count > 0) all.append("\n");
                    all.append(line);
                    if (first == null) first = line;
                    count++;
                }
            }
        } catch (Exception e) {
            return;
        }
        if (count == 0) return;

        NotificationManager nm =
                (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel(
                    CHANNEL, "תזכורות הלוואות", NotificationManager.IMPORTANCE_DEFAULT));
        }

        Intent open = new Intent(ctx, MainActivity.class);
        open.putExtra("tab", "loans");
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(
                ctx, 1, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder nb = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(ctx, CHANNEL)
                : new Notification.Builder(ctx);
        nb.setSmallIcon(R.drawable.ic_stat)
                .setContentTitle("תזכורת הלוואות")
                .setContentText(count == 1
                        ? first + " · עבר שבוע ויותר"
                        : "יש " + count + " הלוואות שעבר עליהן שבוע ויותר")
                .setStyle(new Notification.BigTextStyle().bigText(all.toString()))
                .setContentIntent(pi)
                .setAutoCancel(true);
        nm.notify(1, nb.build());
    }

    private static String fmt(double a) {
        if (a == Math.floor(a)) return String.valueOf((long) a);
        return String.valueOf(Math.round(a * 100) / 100.0);
    }
}
