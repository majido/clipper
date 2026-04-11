package ca.zgrs.clipper;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.ClipboardManager;
import android.content.ClipData;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.util.Log;

/**
 * ContentProvider for clipboard access via adb.
 *
 * Usage:
 *   # Set clipboard (works directly, no focus needed):
 *   adb shell content call --uri content://ca.zgrs.clipper --method set --arg "text"
 *
 *   # Get clipboard (returns the result read by the Activity):
 *   adb shell content call --uri content://ca.zgrs.clipper --method get
 *
 * For GET: The Activity must read the clipboard first (it has window focus)
 * and store the result via setLastClipboardRead(). The ContentProvider just
 * returns that result to adb.
 */
public class ClipboardProvider extends ContentProvider {
    private static final String TAG = "ClipboardProvider";
    public static final String AUTHORITY = "ca.zgrs.clipper";

    // Result from the Activity's clipboard read
    private static volatile String lastClipboardRead = null;

    /** Called by the Activity after it reads the clipboard with focus. */
    public static void setLastClipboardRead(String text) {
        lastClipboardRead = text;
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public Bundle call(String method, String arg, Bundle extras) {
        Bundle result = new Bundle();

        if ("set".equals(method)) {
            // setPrimaryClip works without focus restriction
            long token = Binder.clearCallingIdentity();
            try {
                ClipboardManager cb = (ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);
                if (arg != null) {
                    ClipData clip = ClipData.newPlainText("Clipper", arg);
                    cb.setPrimaryClip(clip);
                    result.putString("result", "OK");
                    Log.d(TAG, "Clipboard set: " + arg);
                } else {
                    result.putString("result", "ERROR: no text");
                }
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        } else if ("get".equals(method)) {
            // Return the result that the Activity read
            String text = lastClipboardRead;
            result.putString("result", text != null ? text : "");
            Log.d(TAG, "Returning clipboard: " + text);
        }

        return result;
    }

    // Required overrides (unused)
    @Override public Cursor query(Uri uri, String[] proj, String sel, String[] selArgs, String sort) { return null; }
    @Override public String getType(Uri uri) { return null; }
    @Override public Uri insert(Uri uri, ContentValues values) { return null; }
    @Override public int delete(Uri uri, String sel, String[] selArgs) { return 0; }
    @Override public int update(Uri uri, ContentValues values, String sel, String[] selArgs) { return 0; }
}
