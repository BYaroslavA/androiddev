package com.example.myapplication.service

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

object GalleryPackages {

    val knownPackages: Set<String> = setOf(
        "com.google.android.apps.photos",
        "com.google.android.apps.photosgo",
        "com.android.gallery3d",
        "com.android.gallery",
        "com.sec.android.gallery3d",
        "com.miui.gallery",
        "com.coloros.gallery3d",
        "com.oplus.gallery3d",
        "com.oneplus.gallery",
        "com.huawei.photos",
        "com.vivo.gallery",
        "com.motorola.MotGallery2",
        "com.sonyericsson.album",
        "com.asus.gallery",
        "com.simplemobiletools.gallery",
        "com.simplemobiletools.gallery.pro",
        "org.fossify.gallery"
    )

    fun resolveBlockedGalleryPackages(context: Context): Set<String> {
        val result = knownPackages.toMutableSet()
        val pm = context.packageManager

        val galleryIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_APP_GALLERY)
        }
        val matches = pm.queryIntentActivities(
            galleryIntent,
            PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
        )
        for (info in matches) {
            info.activityInfo?.packageName?.let { pkg ->
                if (pkg != context.packageName) {
                    result.add(pkg)
                }
            }
        }
        return result
    }

    fun findInstalledGalleryPackages(context: Context): List<Pair<String, String>> {
        val pm = context.packageManager
        val candidates = resolveBlockedGalleryPackages(context)
        val installed = mutableListOf<Pair<String, String>>()

        for (pkg in candidates) {
            try {
                val appInfo = pm.getApplicationInfo(
                    pkg,
                    PackageManager.ApplicationInfoFlags.of(0L)
                )
                val label = pm.getApplicationLabel(appInfo).toString()
                installed.add(pkg to label)
            } catch (_: PackageManager.NameNotFoundException) {
                // Not installed on this device
            }
        }
        return installed.sortedBy { it.second }
    }
}
