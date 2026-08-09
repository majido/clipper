package ca.zgrs.clipper;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

public class ClipboardService extends Service {
    private static final String TAG = "ClipboardService";
    private static final String CHANNEL_ID = "clipper_service_channel";
    private static final int NOTIFICATION_ID = 1;
    private static final String ADB_PERMISSION = "android.permission.DUMP";

    private ClipperReceiver clipperReceiver;

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
        registerClipperReceiver();
        Log.d(TAG, "ClipboardService created");
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startForeground(NOTIFICATION_ID, createNotification());
        Log.d(TAG, "ClipboardService started");
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        if (clipperReceiver != null) {
            unregisterReceiver(clipperReceiver);
            clipperReceiver = null;
        }
        Log.d(TAG, "ClipboardService destroyed");
        super.onDestroy();
    }

    private void registerClipperReceiver() {
        if (clipperReceiver != null) {
            return;
        }

        clipperReceiver = new ClipperReceiver();
        IntentFilter filter = new IntentFilter();
        filter.addAction(ClipperReceiver.ACTION_GET);
        filter.addAction(ClipperReceiver.ACTION_SET);
        filter.addAction(ClipperReceiver.ACTION_GET_SHORT);
        filter.addAction(ClipperReceiver.ACTION_SET_SHORT);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(
                clipperReceiver,
                filter,
                ADB_PERMISSION,
                null,
                Context.RECEIVER_EXPORTED
            );
        } else {
            registerReceiver(clipperReceiver, filter, ADB_PERMISSION, null);
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                "Clipper Service",
                NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("Keeps ADB clipboard commands available");
            channel.setShowBadge(false);

            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    private Notification createNotification() {
        Intent notificationIntent = new Intent(this, Main.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
            this,
            0,
            notificationIntent,
            PendingIntent.FLAG_IMMUTABLE
        );

        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder = new Notification.Builder(this, CHANNEL_ID);
        } else {
            builder = new Notification.Builder(this);
        }

        return builder
            .setContentTitle("Clipper")
            .setContentText("ADB clipboard commands are available")
            .setSmallIcon(R.drawable.icon)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build();
    }
}
