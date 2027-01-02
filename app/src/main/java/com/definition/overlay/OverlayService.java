 package com.definition.overlay;

import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.Toast;

public class OverlayService extends Service {

    private static final String EDGE_PKG = "com.microsoft.emmx";
    private static final String TRANCY_PKG = "org.trancy.app";

    private WindowManager wm;
    private Button bubble;
    private String nextPkg = EDGE_PKG;
    private boolean longTriggered = false;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (bubble == null) {
            createBubble();
        }
        return START_STICKY;
    }

    private void createBubble() {
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        bubble = new Button(this);
        bubble.setText("AI");
        bubble.setTextColor(Color.WHITE);
        bubble.setBackgroundColor(Color.parseColor("#6D28D9"));

        int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        final WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
        );
        params.gravity = Gravity.TOP | Gravity.END;
        params.x = 20;
        params.y = 300;

        final Runnable longPressTask = new Runnable() {
            @Override
            public void run() {
                longTriggered = true;
                switchApp();
            }
        };

        bubble.setOnTouchListener(new View.OnTouchListener() {
            private int startX, startY;
            private float downX, downY;
            private boolean dragged;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        dragged = false;
                        longTriggered = false;
                        startX = params.x;
                        startY = params.y;
                        downX = e.getRawX();
                        downY = e.getRawY();
                        handler.postDelayed(longPressTask, 600);
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        int dx = (int) (downX - e.getRawX());
                        int dy = (int) (e.getRawY() - downY);
                        if (Math.abs(dx) > 14 || Math.abs(dy) > 14) {
                            dragged = true;
                            handler.removeCallbacks(longPressTask);
                            params.x = startX + dx;
                            params.y = startY - dy;
                            wm.updateViewLayout(bubble, params);
                        }
                        return true;

                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        handler.removeCallbacks(longPressTask);
                        if (!dragged && !longTriggered) {
                            openMain();
                        }
                        return true;
                }
                return false;
            }
        });

        try {
            wm.addView(bubble, params);
        } catch (Exception ex) {
            Toast.makeText(this, "تعذر إظهار الزر: " + ex.getMessage(), Toast.LENGTH_LONG).show();
            stopSelf();
        }
    }

    private void switchApp() {
        Intent launch = getPackageManager().getLaunchIntentForPackage(nextPkg);
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(launch);
            Toast.makeText(this, EDGE_PKG.equals(nextPkg) ? "Edge" : "Trancy", Toast.LENGTH_SHORT).show();
            nextPkg = EDGE_PKG.equals(nextPkg) ? TRANCY_PKG : EDGE_PKG;
        } else {
            Toast.makeText(this, "غير مثبت: " + nextPkg, Toast.LENGTH_SHORT).show();
        }
    }

    private void openMain() {
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (bubble != null && wm != null) {
            try {
                wm.removeView(bubble);
            } catch (Exception ignored) {
            }
            bubble = null;
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
