package com.relojbloqueado;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    class Toggle extends View {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float f;
        boolean on;
        Runnable cb;

        Toggle(Context c, boolean start) {
            super(c);
            on = start;
            f = start ? 1f : 0f;
            setOnClickListener(v -> set(!on));
        }

        void set(boolean s) {
            on = s;
            ValueAnimator a = ValueAnimator.ofFloat(f, s ? 1f : 0f);
            a.setDuration(250);
            a.addUpdateListener(x -> { f = (float) x.getAnimatedValue(); invalidate(); });
            a.start();
            if (cb != null) cb.run();
        }

        int mix(int a, int b, float t) {
            return Color.rgb(
                (int) (Color.red(a) + (Color.red(b) - Color.red(a)) * t),
                (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * t),
                (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t));
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), r = h / 2;
            p.setColor(mix(0xFF3A3A3A, 0xFF2ECC71, f));
            c.drawRoundRect(0, 0, w, h, r, r, p);
            p.setColor(Color.WHITE);
            c.drawCircle(r + f * (w - 2 * r), r, r * 0.8f, p);
        }
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        SharedPreferences sp = getSharedPreferences("bruma", MODE_PRIVATE);
        float d = getResources().getDisplayMetrics().density;

        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);
        l.setBackgroundColor(Color.BLACK);

        final Toggle t = new Toggle(this, sp.getBoolean("on", false));
        l.addView(t, new LinearLayout.LayoutParams((int) (140 * d), (int) (72 * d)));

        final TextView s = new TextView(this);
        s.setTextColor(Color.WHITE);
        s.setTextSize(18);
        s.setGravity(Gravity.CENTER);
        s.setPadding(0, (int) (16 * d), 0, (int) (32 * d));
        s.setText(t.on ? "Activado" : "Desactivado");
        l.addView(s);

        t.cb = () -> {
            sp.edit().putBoolean("on", t.on).apply();
            s.setText(t.on ? "Activado" : "Desactivado");
            if (t.on) askPerm(); BruService.toggle(this, t.on);
        };

        Button test = new Button(this);
        test.setText("Probar reloj");
        test.setOnClickListener(v -> startActivity(new Intent(this, ClockActivity.class)));
        l.addView(test);

        setContentView(l); if (t.on) BruService.toggle(this, true);
    }

    void askPerm() {
        if (Build.VERSION.SDK_INT >= 34) {
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (!nm.canUseFullScreenIntent()) {
                Toast.makeText(this, "Activa el permiso de pantalla completa", Toast.LENGTH_LONG).show();
                startActivity(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                        Uri.parse("package:" + getPackageName())));
            }
        }
    }
}
