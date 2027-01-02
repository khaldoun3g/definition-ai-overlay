package com.definition.overlay;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Toast;

public class MainActivity extends Activity {

    private static final int REQ_OVERLAY = 1001;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            Intent intent = new Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())
            );
            startActivityForResult(intent, REQ_OVERLAY);
            return;
        }
        startOverlayAndClose();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_OVERLAY) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this)) {
                startOverlayAndClose();
            } else {
                Toast.makeText(this, "فعّل الظهور فوق التطبيقات أولاً", Toast.LENGTH_LONG).show();
                finish();
            }
        }
    }

    private void startOverlayAndClose() {
        try {
            startService(new Intent(this, OverlayService.class));
        } catch (Exception e) {
            Toast.makeText(this, "تعذر تشغيل الخدمة: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
        finish();
    }
}
