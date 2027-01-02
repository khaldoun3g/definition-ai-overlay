package com.definition.overlay;

import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class OverlayService extends Service {

    private static final String EDGE_PACKAGE = "com.microsoft.emmx";
    private static final String TRANCY_PACKAGE = "org.trancy.app";

    private WindowManager windowManager;
    private View bubbleView;
    private View sheetView;
    private boolean isEdgeOpen = false;
    private boolean isSheetOpen = false;

    @Override
    public void onCreate() {
        super.onCreate();
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        showBubble();
    }

    private int overlayType() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
    }

    private void showBubble() {
        TextView bubble = new TextView(this);
        bubble.setText("AI");
        bubble.setTextColor(0xFFFFFFFF);
        bubble.setBackgroundColor(0xFF673AB7);
        bubble.setPadding(36, 24, 36, 24);

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
        );
        params.gravity = Gravity.TOP | Gravity.END;
        params.x = 24;
        params.y = 300;

        bubble.setOnTouchListener(new View.OnTouchListener() {
            private int initialX;
            private int initialY;
            private float initialTouchX;
            private float initialTouchY;
            private long downTime;
            private boolean moved;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        initialX = params.x;
                        initialY = params.y;
                        initialTouchX = event.getRawX();
                        initialTouchY = event.getRawY();
                        downTime = System.currentTimeMillis();
                        moved = false;
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        int dx = (int) (initialTouchX - event.getRawX());
                        int dy = (int) (event.getRawY() - initialTouchY);
                        if (Math.abs(dx) > 12 || Math.abs(dy) > 12) {
                            moved = true;
                            params.x = initialX + dx;
                            params.y = initialY - dy;
                            if (bubbleView != null) {
                                windowManager.updateViewLayout(bubbleView, params);
                            }
                        }
                        return true;

                    case MotionEvent.ACTION_UP:
                        long duration = System.currentTimeMillis() - downTime;
                        if (!moved && duration >= 600) {
                            toggleEdgeAndTrancy();
                        } else if (!moved) {
                            toggleSheet();
                        }
                        return true;
                }
                return false;
            }
        });

        bubbleView = bubble;
        windowManager.addView(bubbleView, params);
    }

    private void toggleEdgeAndTrancy() {
        String targetPackage = isEdgeOpen ? TRANCY_PACKAGE : EDGE_PACKAGE;
        Intent intent = getPackageManager().getLaunchIntentForPackage(targetPackage);
        if (intent != null) {
            intent.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK |
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            );
            startActivity(intent);
            isEdgeOpen = !isEdgeOpen;
        } else {
            Toast.makeText(
                    this,
                    "التطبيق غير مثبت: " + targetPackage,
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void toggleSheet() {
        if (isSheetOpen && sheetView != null) {
            windowManager.removeView(sheetView);
            sheetView = null;
            isSheetOpen = false;
            return;
        }

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setBackgroundColor(0xFFFFFFFF);

        WebView webView = new WebView(this);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        webView.setWebViewClient(new WebViewClient());
        webView.loadUrl("file:///android_asset/definition-ai.html");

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

        sheetView = container;
        windowManager.addView(sheetView, params);
        isSheetOpen = true;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (bubbleView != null) {
            windowManager.removeView(bubbleView);
            bubbleView = null;
        }
        if (sheetView != null) {
            windowManager.removeView(sheetView);
            sheetView = null;
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
