package io.github.webnour2026.salat;

import android.content.Context;
import android.content.SharedPreferences;

import com.huawei.hmf.tasks.OnCompleteListener;
import com.huawei.hmf.tasks.Task;
import com.huawei.hms.push.HmsMessaging;

/**
 * Version AppGallery : inscrit le téléphone au sujet Huawei Push « hilal-<langue> ».
 * Le serveur (worker/) envoie l'annonce du croissant à ce sujet, en plus de Firebase : elle s'affiche même appli fermée,
 * par les services Huawei (HMS Core), sans dépendre du relevé local du calendrier.
 * Aucune donnée personnelle : seulement l'inscription anonyme à un sujet.
 */
public final class HmsPush {
    private HmsPush() {}

    private static final String K_TOPIC = "hmsTopic", K_AT = "hmsAt";
    private static final long REFRESH_MS = 7L * 86400000L;   // réinscription hebdomadaire

    public static void sync(Context ctx, String lang, boolean want) {
        try {
            final Context app = ctx.getApplicationContext();
            final SharedPreferences p = app.getSharedPreferences(AlarmScheduler.PREFS, Context.MODE_PRIVATE);
            String l = "fr".equals(lang) || "en".equals(lang) ? lang : "ar";
            final String topic = want ? "hilal-" + l : "";
            final String prev = p.getString(K_TOPIC, "");
            if (topic.equals(prev) && (topic.length() == 0 || System.currentTimeMillis() - p.getLong(K_AT, 0) < REFRESH_MS)) return;
            HmsMessaging m = HmsMessaging.getInstance(app);
            m.setAutoInitEnabled(true);
            if (prev.length() > 0 && !prev.equals(topic)) m.unsubscribe(prev);
            if (topic.length() == 0) { p.edit().putString(K_TOPIC, "").apply(); return; }
            m.subscribe(topic).addOnCompleteListener(new OnCompleteListener<Void>() {
                @Override public void onComplete(Task<Void> task) {
                    if (task.isSuccessful()) p.edit().putString(K_TOPIC, topic).putLong(K_AT, System.currentTimeMillis()).apply();
                }
            });
        } catch (Throwable ignored) {
            // HMS Core absent ou trop ancien : le relevé local du calendrier (Reminders) reste en place
        }
    }
}
