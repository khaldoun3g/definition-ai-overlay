package com.definition.overlay;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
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
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;

public class OverlayService extends Service {

    private static final String CHANNEL_ID = "overlay_channel";
    private static final int NOTIF_ID = 101;
    private static final String EDGE_PKG = "com.microsoft.emmx";
    private static final String TRANCY_PKG = "org.trancy.app";

    private WindowManager wm;
    private Button bubbleView;
    private View sheetView;
    private boolean isSheetOpen = false;
    private String nextPackage = EDGE_PKG;
    private boolean longPressFired = false;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        enterForeground();
    }

    private void enterForeground() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Overlay Service",
                    NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) {
                nm.createNotificationChannel(channel);
            }
        }

        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);

        Notification notification = builder
                .setContentTitle("Définition IA")
                .setContentText("الزر العائم نشط")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .build();

        startForeground(NOTIF_ID, notification);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        enterForeground();
        if (bubbleView == null) {
            showBubble();
        }
        return START_STICKY;
    }

    private void showBubble() {
        bubbleView = new Button(this);
        bubbleView.setText("AI");
        bubbleView.setTextColor(Color.WHITE);
        bubbleView.setBackgroundColor(Color.parseColor("#6D28D9"));

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
        );
        params.gravity = Gravity.TOP | Gravity.END;
        params.x = 24;
        params.y = 320;

        final Runnable longPressTask = new Runnable() {
            @Override
            public void run() {
                longPressFired = true;
                toggleEdgeAndTrancy();
            }
        };

        bubbleView.setOnTouchListener(new View.OnTouchListener() {
            private int startX, startY;
            private float downX, downY;
            private boolean moved;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        moved = false;
                        longPressFired = false;
                        startX = params.x;
                        startY = params.y;
                        downX = event.getRawX();
                        downY = event.getRawY();
                        handler.postDelayed(longPressTask, 600);
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        int dx = (int) (downX - event.getRawX());
                        int dy = (int) (event.getRawY() - downY);
                        if (Math.abs(dx) > 14 || Math.abs(dy) > 14) {
                            moved = true;
                            handler.removeCallbacks(longPressTask);
                            params.x = startX + dx;
                            params.y = startY - dy;
                            wm.updateViewLayout(bubbleView, params);
                        }
                        return true;

                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        handler.removeCallbacks(longPressTask);
                        if (!moved && !longPressFired) {
                            toggleSheet();
                        }
                        return true;
                }
                return false;
            }
        });

        try {
            wm.addView(bubbleView, params);
        } catch (Exception e) {
            Toast.makeText(this, "تعذر إضافة الزر: " + e.getMessage(), Toast.LENGTH_LONG).show();
            stopSelf();
        }
    }

    private int overlayType() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        }
        return WindowManager.LayoutParams.TYPE_PHONE;
    }

    private void toggleEdgeAndTrancy() {
        String target = nextPackage;
        Intent launch = getPackageManager().getLaunchIntentForPackage(target);
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(launch);
            Toast.makeText(this, EDGE_PKG.equals(target) ? "Edge" : "Trancy", Toast.LENGTH_SHORT).show();
            nextPackage = EDGE_PKG.equals(target) ? TRANCY_PKG : EDGE_PKG;
        } else {
            Toast.makeText(this, "غير مثبت: " + target, Toast.LENGTH_SHORT).show();
        }
    }

    private void toggleSheet() {
        if (isSheetOpen && sheetView != null) {
            try {
                wm.removeView(sheetView);
            } catch (Exception ignored) {
            }
            sheetView = null;
            isSheetOpen = false;
            return;
        }

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setBackgroundColor(0xFFFFFFFF);

        Button closeBtn = new Button(this);
        closeBtn.setText("إغلاق");
        closeBtn.setOnClickListener(v -> toggleSheet());
        container.addView(closeBtn, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        WebView webView = new WebView(this);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        webView.setWebViewClient(new WebViewClient());
        webView.loadUrl("file:///android_asset/definition.html");

        container.addView(webView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
        ));

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                1200,
                overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT
        );
        params.gravity = Gravity.BOTTOM;

        try {
            sheetView = container;
            wm.addView(sheetView, params);
            isSheetOpen = true;
        } catch (Exception e) {
            Toast.makeText(this, "تعذر فتح النافذة: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (bubbleView != null && wm != null) {
            try {
                wm.removeView(bubbleView);
            } catch (Exception ignored) {
            }
            bubbleView = null;
        }
        if (sheetView != null && wm != null) {
            try {
                wm.removeView(sheetView);
            } catch (Exception ignored) {
            }
            sheetView = null;
        }
        isSheetOpen = false;
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
