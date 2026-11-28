package com.relojbloqueado;

import android.app.KeyguardManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

public class BruService extends Service implements SensorEventListener {
    static final String CH_FG = "bruma_fg", CH_CLOCK = "bruma_clock";
    static final String CLOSE = "com.relojbloqueado.CLOSE";

    SensorManager sm;
    Sensor acc;
    KeyguardManager km;
    PowerManager pm;
    boolean listening, armed, shown, started;
    long since;

    BroadcastReceiver rx = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { update(); }
    };

    static void toggle(Context c, boolean on) {
        Intent i = new Intent(c, BruService.class);
        if (on) {
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i); else c.startService(i);
        } else {
            c.stopService(i);
        }
    }

    @Override public IBinder onBind(Intent i) { return null; }

    Notification.Builder builder(String ch) {
        return Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, ch) : new Notification.Builder(this);
    }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        if (!started) {
            started = true;
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (Build.VERSION.SDK_INT >= 26) {
                nm.createNotificationChannel(new NotificationChannel(CH_FG, "Bruma activo", NotificationManager.IMPORTANCE_MIN));
                nm.createNotificationChannel(new NotificationChannel(CH_CLOCK, "Reloj", NotificationManager.IMPORTANCE_HIGH));
            }
            Notification n = builder(CH_FG).setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                    .setContentTitle("Bruma activo").setOngoing(true).build();
            startForeground(1, n);
            sm = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
            Sensor w = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER, true);
            acc = w != null ? w : sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            km = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
            pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            IntentFilter f = new IntentFilter();
            f.addAction(Intent.ACTION_SCREEN_ON);
            f.addAction(Intent.ACTION_SCREEN_OFF);
            f.addAction(Intent.ACTION_USER_PRESENT);
            registerReceiver(rx, f);
            update();
        }
        return START_STICKY;
    }

    void update() {
        boolean active = km.isKeyguardLocked() || !pm.isInteractive();
        if (active && !listening) {
            listening = true;
            armed = false;
            since = 0;
            sm.registerListener(this, acc, SensorManager.SENSOR_DELAY_NORMAL, 300000);
        } else if (!active && listening) {
            listening = false;
            sm.unregisterListener(this);
        }
    }

    @Override public void onSensorChanged(SensorEvent e) {
        float x = Math.abs(e.values[0]), y = Math.abs(e.values[1]);
        long now = e.timestamp / 1000000L;
        boolean land = x > 4.5f && x > 1.5f * y;
        boolean port = y > 4.5f && y > 1.5f * x;
        if (port) {
            since = 0;
            armed = true;
            if (shown) {
                shown = false;
                sendBroadcast(new Intent(CLOSE).setPackage(getPackageName()));
            }
        } else if (land && armed) {
            if (since == 0) since = now;
            else if (now - since > 400) { armed = false; since = 0; show(); }
        } else if (!land) { armed = true;
            since = 0;
        }
    }

    void show() {
        shown = true;
        Intent i = new Intent(this, ClockActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        int fl = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        PendingIntent pi = PendingIntent.getActivity(this, 0, i, fl);
        Notification.Builder b = builder(CH_CLOCK).setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("Bruma").setAutoCancel(true)
                .setPriority(Notification.PRIORITY_HIGH).setFullScreenIntent(pi, true);
        if (Build.VERSION.SDK_INT >= 26) b.setTimeoutAfter(5000);
        ((NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE)).notify(2, b.build());
    }

    @Override public void onAccuracyChanged(Sensor s, int a) { }

    @Override public void onDestroy() {
        super.onDestroy();
        if (listening) sm.unregisterListener(this);
        try { unregisterReceiver(rx); } catch (Exception e) { }
    }
}
