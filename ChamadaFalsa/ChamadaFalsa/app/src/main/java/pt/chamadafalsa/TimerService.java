package pt.chamadafalsa;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;

/** Contagem decrescente em primeiro plano; no fim pede ao sistema a chamada recebida. */
public class TimerService extends Service {

    public static final String ACTION_START = "pt.chamadafalsa.START";
    public static final String ACTION_CANCEL = "pt.chamadafalsa.CANCEL";
    public static final String EXTRA_CALLER = "caller";
    public static final String EXTRA_SECONDS = "seconds";

    private static final String CH_TIMER = "timer";
    private static final String CH_ERROR = "erro";
    private static final int NOTIF_ID = 1;

    public static volatile boolean running = false;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private PowerManager.WakeLock wakeLock;
    private String caller;
    private int remaining;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (remaining <= 0) {
                fire();
                return;
            }
            updateNotification();
            remaining--;
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        createChannels();
        if (intent == null || ACTION_CANCEL.equals(intent.getAction())) {
            stopAll();
            return START_NOT_STICKY;
        }
        caller = intent.getStringExtra(EXTRA_CALLER);
        remaining = Math.max(0, intent.getIntExtra(EXTRA_SECONDS, 0));

        Notification n = buildNotification();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIF_ID, n);
        }

        // Sem wakelock o CPU pode adormecer com o ecrã desligado e a contagem pára.
        if (wakeLock == null) {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ChamadaFalsa:timer");
            wakeLock.setReferenceCounted(false);
        }
        wakeLock.acquire((remaining + 30) * 1000L);

        running = true;
        handler.removeCallbacks(tick);
        handler.post(tick);
        return START_NOT_STICKY;
    }

    private void fire() {
        try {
            CallAccount.ring(this, caller);
        } catch (SecurityException e) {
            notifyError(getString(R.string.err_account));
        } catch (Exception e) {
            notifyError(getString(R.string.err_generic, String.valueOf(e.getMessage())));
        }
        stopAll();
    }

    private void stopAll() {
        running = false;
        handler.removeCallbacks(tick);
        if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    private Notification buildNotification() {
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent pOpen = PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE);
        Intent cancel = new Intent(this, TimerService.class).setAction(ACTION_CANCEL);
        PendingIntent pCancel = PendingIntent.getService(this, 1, cancel, PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this, CH_TIMER)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(getString(R.string.notif_title))
                .setContentText(getString(R.string.notif_text, remaining))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setContentIntent(pOpen)
                .addAction(new Notification.Action.Builder(null, getString(R.string.cancel), pCancel).build())
                .build();
    }

    private void updateNotification() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        nm.notify(NOTIF_ID, buildNotification());
    }

    private void notifyError(String msg) {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent p = PendingIntent.getActivity(this, 2, open, PendingIntent.FLAG_IMMUTABLE);
        nm.notify(2, new Notification.Builder(this, CH_ERROR)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(getString(R.string.app_name))
                .setContentText(msg)
                .setStyle(new Notification.BigTextStyle().bigText(msg))
                .setContentIntent(p)
                .setAutoCancel(true)
                .build());
    }

    private void createChannels() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        nm.createNotificationChannel(new NotificationChannel(CH_TIMER,
                getString(R.string.ch_timer), NotificationManager.IMPORTANCE_LOW));
        nm.createNotificationChannel(new NotificationChannel(CH_ERROR,
                getString(R.string.ch_error), NotificationManager.IMPORTANCE_HIGH));
    }

    @Override
    public void onDestroy() {
        running = false;
        handler.removeCallbacks(tick);
        if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
