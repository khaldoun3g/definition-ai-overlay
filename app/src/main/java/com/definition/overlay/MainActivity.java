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
    private static final long LONG_PRESS_MS = 550L;

    private WindowManager windowManager;
    private Button bubbleBtn;
    private String nextPackage = EDGE_PKG;
    private boolean longPressed = false;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    public void onCreate() {
        super.onCreate();
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);

        bubbleBtn = new Button(this);
        bubbleBtn.setText("AI");
        bubbleBtn.setTextColor(Color.WHITE);
        bubbleBtn.setBackgroundColor(Color.parseColor("#6D28D9"));

        int layoutType = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        final WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                layoutType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
        );
        params.gravity = Gravity.TOP | Gravity.END;
        params.x = 24;
        params.y = 320;

        bubbleBtn.setOnTouchListener(new View.OnTouchListener() {
            private int initialX;
            private int initialY;
            private float initialTouchX;
            private float initialTouchY;
            private boolean moved;

            private final Runnable longPressRunnable = new Runnable() {
                @Override
                public void run() {
                    if (!moved) {
                        longPressed = true;
                        toggleTargetApp();
                    }
                }
            };

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        moved = false;
                        longPressed = false;
                        initialX = params.x;
                        initialY = params.y;
                        initialTouchX = event.getRawX();
                        initialTouchY = event.getRawY();
                        handler.postDelayed(longPressRunnable, LONG_PRESS_MS);
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        int dx = (int) (initialTouchX - event.getRawX());
                        int dy = (int) (event.getRawY() - initialTouchY);
                        if (Math.abs(dx) > 12 || Math.abs(dy) > 12) {
                            moved = true;
                            handler.removeCallbacks(longPressRunnable);
                            params.x = initialX + dx;
                            params.y = initialY - dy;
                            windowManager.updateViewLayout(bubbleBtn, params);
                        }
                        return true;

                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        handler.removeCallbacks(longPressRunnable);
                        if (!moved && !longPressed) {
                            openDefinitionSheet();
                        }
                        return true;
                }
                return false;
            }
        });

        windowManager.addView(bubbleBtn, params);
    }

    private void toggleTargetApp() {
        String target = nextPackage;
        Intent launchIntent = getPackageManager().getLaunchIntentForPackage(target);
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(launchIntent);
            Toast.makeText(
                    this,
                    EDGE_PKG.equals(target) ? "Edge" : "Trancy",
                    Toast.LENGTH_SHORT
            ).show();
            nextPackage = EDGE_PKG.equals(target) ? TRANCY_PKG : EDGE_PKG;
        } else {
            Toast.makeText(this, "التطبيق غير مثبت: " + target, Toast.LENGTH_SHORT).show();
        }
    }

    private void openDefinitionSheet() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (bubbleBtn != null && windowManager != null) {
            windowManager.removeView(bubbleBtn);
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
