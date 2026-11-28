package com.relojbloqueado;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;

public class MainActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);
        l.setBackgroundColor(Color.BLACK);
        Button t = new Button(this);
        t.setText("Probar reloj");
        t.setOnClickListener(v -> startActivity(new Intent(this, ClockActivity.class)));
        l.addView(t);
        setContentView(l);
    }
}
