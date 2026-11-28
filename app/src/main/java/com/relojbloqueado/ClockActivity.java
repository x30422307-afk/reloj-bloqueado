package com.relojbloqueado;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowManager;
import java.util.Calendar;

public class ClockActivity extends Activity {
    Handler h = new Handler(Looper.getMainLooper());
    ClockView v;
    AudioTrack tick;

    Runnable r = new Runnable() {
        public void run() {
            v.invalidate();
            playTick();
            h.postDelayed(this, 1000 - System.currentTimeMillis() % 1000);
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        v = new ClockView(this);
        v.setOnClickListener(x -> finish());
        registerReceiver(new android.content.BroadcastReceiver() { public void onReceive(android.content.Context c, android.content.Intent i) { finish(); } }, new android.content.IntentFilter("com.relojbloqueado.CLOSE"));
        setContentView(v);
        makeTick();
    }

    @Override protected void onStart() { super.onStart(); h.post(r); }
    @Override protected void onStop() { super.onStop(); h.removeCallbacks(r); }
    @Override protected void onDestroy() { super.onDestroy(); if (tick != null) tick.release(); }

    void makeTick() {
        int n = 44100 * 40 / 1000;
        short[] s = new short[n];
        for (int i = 0; i < n; i++) {
            double e = Math.exp(-i / 180.0);
            s[i] = (short) (Math.sin(2 * Math.PI * 1800 * i / 44100.0) * e * 20000);
        }
        tick = new AudioTrack(AudioManager.STREAM_MUSIC, 44100, AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT, n * 2, AudioTrack.MODE_STATIC);
        tick.write(s, 0, n);
    }

    void playTick() {
        try { tick.stop(); tick.reloadStaticData(); tick.play(); } catch (Exception e) { }
    }

    class ClockView extends View {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        ClockView(Context c) { super(c); }

        void hand(Canvas c, float cx, float cy, float frac, float len, float w, int col) {
            double a = Math.PI * 2 * frac;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(w);
            p.setColor(col);
            c.drawLine(cx, cy, cx + (float) Math.sin(a) * len, cy - (float) Math.cos(a) * len, p);
        }

        @Override protected void onDraw(Canvas c) {
            c.drawColor(Color.BLACK);
            int w = getWidth(), g = getHeight();
            Calendar t = Calendar.getInstance();
            int hh = t.get(Calendar.HOUR_OF_DAY), mm = t.get(Calendar.MINUTE), ss = t.get(Calendar.SECOND);

            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2);
            p.setColor(0xFF333333);
            c.drawLine(w / 2f, g * 0.15f, w / 2f, g * 0.85f, p);

            float cx = w / 4f, cy = g / 2f, r = Math.min(w / 4f, g / 2f) * 0.8f;
            p.setStrokeWidth(3);
            p.setColor(0xFF555555);
            c.drawCircle(cx, cy, r, p);
            for (int i = 0; i < 12; i++) {
                double a = Math.PI * 2 * i / 12;
                float l = (i % 3 == 0) ? 0.14f : 0.07f;
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeWidth(i % 3 == 0 ? 6 : 3);
                p.setColor(0xFFAAAAAA);
                c.drawLine(cx + (float) Math.sin(a) * r * (1 - l), cy - (float) Math.cos(a) * r * (1 - l),
                        cx + (float) Math.sin(a) * r * 0.95f, cy - (float) Math.cos(a) * r * 0.95f, p);
            }
            hand(c, cx, cy, ((hh % 12) + mm / 60f) / 12f, r * 0.5f, 10, 0xFFFFFFFF);
            hand(c, cx, cy, (mm + ss / 60f) / 60f, r * 0.75f, 6, 0xFFFFFFFF);
            hand(c, cx, cy, ss / 60f, r * 0.85f, 3, 0xFFFF5722);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFFF5722);
            c.drawCircle(cx, cy, 8, p);

            boolean f24 = android.text.format.DateFormat.is24HourFormat(getContext());
            int dh = f24 ? hh : (hh % 12 == 0 ? 12 : hh % 12);
            p.setStyle(Paint.Style.FILL);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(Typeface.create("sans-serif-thin", Typeface.NORMAL));
            p.setColor(Color.WHITE);
            p.setTextSize(g * 0.30f);
            c.drawText(String.format("%02d:%02d", dh, mm), w * 0.75f, cy + g * 0.08f, p);
            p.setColor(0xFF888888);
            p.setTextSize(g * 0.09f);
            c.drawText(String.format("%02d", ss), w * 0.75f, cy + g * 0.22f, p);
        }
    }
}
