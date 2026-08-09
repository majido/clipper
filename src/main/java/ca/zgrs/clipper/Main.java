package ca.zgrs.clipper;

import android.Manifest;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

public class Main extends Activity {
    private static final String TAG = "ClipperMain";
    private static final int PERMISSION_REQUEST_CODE = 1;

    public static final String ACTION_GET = "ca.zgrs.clipper.GET";
    public static final String ACTION_SET = "ca.zgrs.clipper.SET";

    private static volatile boolean windowFocused;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Intent pendingIntent;

    public static boolean hasWindowFocus() {
        return windowFocused;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.main);
        pendingIntent = getIntent();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                new String[]{Manifest.permission.POST_NOTIFICATIONS},
                PERMISSION_REQUEST_CODE
            );
        } else {
            startClipboardService();
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        pendingIntent = intent;
        Log.d(TAG, "onNewIntent: " + intent.getAction());
        if (windowFocused) {
            processPendingIntent();
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        windowFocused = hasFocus;
        Log.d(TAG, "onWindowFocusChanged: " + hasFocus);
        if (hasFocus && pendingIntent != null) {
            handler.postDelayed(this::processPendingIntent, 300);
        }
    }

    @Override
    protected void onStop() {
        windowFocused = false;
        super.onStop();
    }

    private void processPendingIntent() {
        if (pendingIntent == null) {
            return;
        }
        Intent intent = pendingIntent;
        pendingIntent = null;
        handleClipboardIntent(intent);
    }

    private void handleClipboardIntent(Intent intent) {
        if (intent == null || intent.getAction() == null) {
            return;
        }

        ClipboardManager clipboard =
            (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard == null) {
            Toast.makeText(this, "Clipboard service is unavailable", Toast.LENGTH_SHORT).show();
            return;
        }

        String action = intent.getAction();
        if (ACTION_SET.equals(action) || ClipperReceiver.ACTION_SET.equals(action)) {
            String text = intent.getStringExtra(ClipperReceiver.EXTRA_TEXT);
            if (text != null) {
                clipboard.setPrimaryClip(ClipData.newPlainText("Clipper", text));
                Log.d(TAG, "Clipboard set from foreground activity");
                Toast.makeText(this, "Copied: " + text, Toast.LENGTH_SHORT).show();
            }
        } else if (ACTION_GET.equals(action) || ClipperReceiver.ACTION_GET.equals(action)) {
            readClipboard(clipboard);
        }
    }

    private void readClipboard(ClipboardManager clipboard) {
        ClipData clipData = clipboard.getPrimaryClip();
        if (clipData == null || clipData.getItemCount() == 0) {
            Log.d(TAG, "No clipboard data");
            Toast.makeText(this, "Clipboard is empty", Toast.LENGTH_SHORT).show();
            return;
        }

        CharSequence text = clipData.getItemAt(0).getText();
        if (text == null) {
            Log.d(TAG, "Clipboard text is null");
            Toast.makeText(this, "Clipboard is empty", Toast.LENGTH_SHORT).show();
            return;
        }

        Log.d(TAG, "Clipboard: " + text);
        Toast.makeText(this, "Clipboard: " + text, Toast.LENGTH_LONG).show();
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            startClipboardService();
        }
    }

    private void startClipboardService() {
        Intent serviceIntent = new Intent(this, ClipboardService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }
    }
}
