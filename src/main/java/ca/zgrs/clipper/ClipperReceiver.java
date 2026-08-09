package ca.zgrs.clipper;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

/** Receives adb broadcast commands while ClipboardService is running. */
public class ClipperReceiver extends BroadcastReceiver {
    private static final String TAG = "ClipboardReceiver";

    public static final String ACTION_GET = "clipper.get";
    public static final String ACTION_GET_SHORT = "get";
    public static final String ACTION_SET = "clipper.set";
    public static final String ACTION_SET_SHORT = "set";
    public static final String EXTRA_TEXT = "text";

    public static boolean isActionGet(String action) {
        return ACTION_GET.equals(action) || ACTION_GET_SHORT.equals(action);
    }

    public static boolean isActionSet(String action) {
        return ACTION_SET.equals(action) || ACTION_SET_SHORT.equals(action);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        ClipboardManager clipboard =
            (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard == null) {
            fail("Clipboard service is unavailable.");
            return;
        }

        if (isActionSet(action)) {
            setClipboard(clipboard, intent.getStringExtra(EXTRA_TEXT));
        } else if (isActionGet(action)) {
            getClipboard(clipboard);
        }
    }

    private void setClipboard(ClipboardManager clipboard, String text) {
        if (text == null) {
            fail("No text was provided. Use -e text \"text to be pasted\".");
            return;
        }

        clipboard.setPrimaryClip(ClipData.newPlainText("Clipper", text));
        Log.d(TAG, "Clipboard set through adb broadcast");
        succeed("Text is copied into clipboard.");
    }

    private void getClipboard(ClipboardManager clipboard) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !Main.hasWindowFocus()) {
            fail(
                "Android 10+ allows clipboard reads only while Clipper has input focus. "
                    + "Bring the Clipper activity to the foreground and retry."
            );
            return;
        }

        try {
            ClipData clipData = clipboard.getPrimaryClip();
            if (clipData == null || clipData.getItemCount() == 0) {
                fail("");
                return;
            }

            CharSequence text = clipData.getItemAt(0).getText();
            if (text == null) {
                fail("");
                return;
            }

            Log.d(TAG, "Clipboard read through adb broadcast");
            succeed(text.toString());
        } catch (SecurityException exception) {
            Log.w(TAG, "Clipboard read denied", exception);
            fail("Clipboard read denied by Android. Bring Clipper to the foreground and retry.");
        }
    }

    private void succeed(String result) {
        setResultCode(Activity.RESULT_OK);
        setResultData(result);
    }

    private void fail(String result) {
        setResultCode(Activity.RESULT_CANCELED);
        setResultData(result);
    }
}
