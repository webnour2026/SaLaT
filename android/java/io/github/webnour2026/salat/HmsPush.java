package io.github.webnour2026.salat;

import android.content.Context;

/**
 * Huawei Push Kit (annonce du croissant appli fermée, téléphones Huawei sans Google).
 * Version Google Play : coquille vide. La version AppGallery (android/hms/HmsPush.java) la remplace
 * au moment de la construction (travail « Construire l'appli Android », store = appgallery).
 */
public final class HmsPush {
    private HmsPush() {}
    /** lang : ar | fr | en ; want : l'utilisateur veut l'annonce du croissant. */
    public static void sync(Context ctx, String lang, boolean want) {}
}
