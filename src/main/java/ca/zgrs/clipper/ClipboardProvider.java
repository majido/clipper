package ca.zgrs.clipper;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Binder;
import android.os.Build;
import android.os.Bundle;
import android.os.Process;
import android.util.Log;

/**
 * Shell-facing ContentProvider for clipboard access through adb.
 *
 * Usage:
 *   adb shell content call --uri content://ca.zgrs.clipper \
 *       --method set --arg "text"
 *
 * Android 10 and later allow clipboard reads only for the focused app or the
 * default IME. The provider therefore reads the clipboard only while the
 * Clipper activity has focus. It never returns a previously cached value.
 */
public class ClipboardProvider extends ContentProvider {
    private static final String TAG = "ClipboardProvider";
    public static final String AUTHORITY = "ca.zgrs.clipper";

    private static final int ROOT_UID = 0;
    private static final int SHELL_UID = 2000;

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public Bundle call(String method, String arg, Bundle extras) {
        enforceAllowedCaller();

        if ("set".equals(method)) {
            return setClipboard(arg);
        }
        if ("get".equals(method)) {
            return getClipboard();
        }
        return error("UNKNOWN_METHOD", "Unsupported method: " + method);
    }

    private Bundle setClipboard(String text) {
        if (text == null) {
            return error("MISSING_TEXT", "Pass clipboard text with --arg.");
        }

        long token = Binder.clearCallingIdentity();
        try {
            ClipboardManager clipboard = getClipboardManager();
            if (clipboard == null) {
                return error("NO_CLIPBOARD_SERVICE", "Clipboard service is unavailable.");
            }

            clipboard.setPrimaryClip(ClipData.newPlainText("Clipper", text));
            Log.d(TAG, "Clipboard set through adb");
            return success("OK");
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    private Bundle getClipboard() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !Main.hasWindowFocus()) {
            return error(
                "FOREGROUND_REQUIRED",
                "Android 10+ allows clipboard reads only while Clipper has input focus. "
                    + "Bring the Clipper activity to the foreground and retry."
            );
        }

        long token = Binder.clearCallingIdentity();
        try {
            ClipboardManager clipboard = getClipboardManager();
            if (clipboard == null) {
                return error("NO_CLIPBOARD_SERVICE", "Clipboard service is unavailable.");
            }

            ClipData clipData = clipboard.getPrimaryClip();
            if (clipData == null || clipData.getItemCount() == 0) {
                return success("");
            }

            CharSequence text = clipData.getItemAt(0).getText();
            Log.d(TAG, "Clipboard read through adb");
            return success(text != null ? text.toString() : "");
        } catch (SecurityException exception) {
            Log.w(TAG, "Clipboard read denied", exception);
            return error(
                "READ_DENIED",
                "Clipboard read was denied by Android. Bring Clipper to the foreground and retry."
            );
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    private ClipboardManager getClipboardManager() {
        Context context = getContext();
        if (context == null) {
            return null;
        }
        return (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
    }

    private void enforceAllowedCaller() {
        int uid = Binder.getCallingUid();
        if (uid != ROOT_UID && uid != SHELL_UID && uid != Process.myUid()) {
            throw new SecurityException("ClipboardProvider accepts calls only from adb shell");
        }
    }

    private Bundle success(String value) {
        Bundle result = new Bundle();
        result.putBoolean("success", true);
        result.putString("result", value);
        return result;
    }

    private Bundle error(String code, String message) {
        Bundle result = new Bundle();
        result.putBoolean("success", false);
        result.putString("errorCode", code);
        result.putString("error", message);
        return result;
    }

    @Override
    public Cursor query(
            Uri uri,
            String[] projection,
            String selection,
            String[] selectionArgs,
            String sortOrder) {
        return null;
    }

    @Override
    public String getType(Uri uri) {
        return null;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(
            Uri uri,
            ContentValues values,
            String selection,
            String[] selectionArgs) {
        return 0;
    }
}
