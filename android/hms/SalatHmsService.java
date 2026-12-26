package io.github.webnour2026.salat;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.huawei.hms.push.HmsMessageService;
import com.huawei.hms.push.RemoteMessage;

import org.json.JSONObject;

/**
 * Messages Huawei Push. L'annonce du croissant est envoyée comme « message de notification » : HMS Core l'affiche
 * lui-même, appli fermée. Ce service ne sert que pour un éventuel message de données (title / body), affiché ici.
 */
public class SalatHmsService extends HmsMessageService {
    private static final String CHANNEL = "salati_hilal";

    @Override
    public void onNewToken(String token) { /* inscription par sujet : rien à envoyer au serveur */ }

    @Override
    public void onMessageReceived(RemoteMessage msg) {
        try {
            JSONObject d = new JSONObject(msg.getData() == null ? "{}" : msg.getData());
            String title = d.optString("title", ""), body = d.optString("body", "");
            if (title.length() == 0) return;
            show(this, title, body, d.optString("tag", "hilal"));
        } catch (Exception ignored) {}
    }

    static void show(Context ctx, String title, String body, String tag) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(CHANNEL) == null)
            nm.createNotificationChannel(new NotificationChannel(CHANNEL, "🌙", NotificationManager.IMPORTANCE_HIGH));
        Intent open = ctx.getPackageManager().getLaunchIntentForPackage(ctx.getPackageName());
        PendingIntent pi = open == null ? null : PendingIntent.getActivity(ctx, 9, open,
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(ctx, CHANNEL) : new Notification.Builder(ctx);
        b.setSmallIcon(ctx.getResources().getIdentifier("ic_salati_notif", "drawable", ctx.getPackageName()))
         .setContentTitle(title).setContentText(body).setStyle(new Notification.BigTextStyle().bigText(body))
         .setAutoCancel(true);
        if (pi != null) b.setContentIntent(pi);
        nm.notify(tag, 3000, b.build());
    }
}
