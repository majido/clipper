package ca.zgrs.clipper;

import android.app.Activity;
import android.content.ClipboardManager;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.BroadcastReceiver;

import android.util.Log;

/*
 * Receives broadcast commands and controls clipboard accordingly.
 * Requires READ_CLIPBOARD appops grant on Android 13+:
 *   adb shell appops set ca.zgrs.clipper READ_CLIPBOARD allow
 */
public class ClipperReceiver extends BroadcastReceiver {
    private static String TAG = "ClipboardReceiver";

    public static String ACTION_GET = "clipper.get";
    public static String ACTION_GET_SHORT = "get";
    public static String ACTION_SET = "clipper.set";
    public static String ACTION_SET_SHORT = "set";
    public static String EXTRA_TEXT = "text";

    public static boolean isActionGet(final String action) {
        return ACTION_GET.equals(action) || ACTION_GET_SHORT.equals(action);
    }

    public static boolean isActionSet(final String action) {
        return ACTION_SET.equals(action) || ACTION_SET_SHORT.equals(action);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        ClipboardManager cb = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        if (isActionSet(intent.getAction())) {
            Log.d(TAG, "Setting text into clipboard");
            String text = intent.getStringExtra(EXTRA_TEXT);
            if (text != null) {
                ClipData clip = ClipData.newPlainText("Clipper", text);
                cb.setPrimaryClip(clip);
                setResultCode(Activity.RESULT_OK);
                setResultData("Text is copied into clipboard.");
            } else {
                setResultCode(Activity.RESULT_CANCELED);
                setResultData("No text is provided. Use -e text \"text to be pasted\"");
            }
        } else if (isActionGet(intent.getAction())) {
            Log.d(TAG, "Getting text from clipboard");
            ClipData clipData = cb.getPrimaryClip();
            if (clipData != null && clipData.getItemCount() > 0) {
                CharSequence clip = clipData.getItemAt(0).getText();
                if (clip != null) {
                    Log.d(TAG, String.format("Clipboard text: %s", clip));
                    setResultCode(Activity.RESULT_OK);
                    setResultData(clip.toString());
                } else {
                    setResultCode(Activity.RESULT_CANCELED);
                    setResultData("");
                }
            } else {
                setResultCode(Activity.RESULT_CANCELED);
                setResultData("");
            }
        }
    }
}