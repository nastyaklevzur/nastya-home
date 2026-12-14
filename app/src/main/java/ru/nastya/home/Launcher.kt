package ru.nastya.home

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.util.Log

object Launcher {
    private const val TAG = "NastyaHome"
    const val RUTUBE = "ru.rutube.app.tv"
    const val LAMPA = "top.rootu.lampa"
    const val KINOPOISK = "ru.kinopoisk.tv"
    const val YOUTUBE_TV = "com.google.android.youtube.tv"
    const val VLC = "org.videolan.vlc"
    const val TV_SETTINGS = "com.android.tv.settings"

    /** Открыть bylampa.online в LAMPA (Uncensored-каталог). */
    fun launchLampaUncensored(ctx: Context): Boolean {
        if (!isInstalled(ctx, LAMPA)) return false
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://bylampa.online/"))
            .setClassName(LAMPA, "$LAMPA.MainActivity")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            ctx.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Lampa UC launch failed", e)
            false
        }
    }

    fun isInstalled(ctx: Context, pkg: String): Boolean = try {
        ctx.packageManager.getApplicationInfo(pkg, 0).enabled
    } catch (e: Exception) {
        false
    }

    /** Запасной плеер для камер: отдать поток в VLC. */
    fun openInVlc(ctx: Context, url: String, title: String): Boolean {
        if (!isInstalled(ctx, VLC)) return false
        val intent = Intent(Intent.ACTION_VIEW)
            .setPackage(VLC)
            .setDataAndType(Uri.parse(url), "video/*")
            .putExtra("title", title)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            ctx.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "VLC failed", e)
            false
        }
    }

    fun launchPackage(ctx: Context, pkg: String): Boolean {
        val pm = ctx.packageManager
        val intent = pm.getLeanbackLaunchIntentForPackage(pkg)
            ?: pm.getLaunchIntentForPackage(pkg)
            ?: (if (pkg == TV_SETTINGS) Intent(Settings.ACTION_SETTINGS) else null)
            ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            ctx.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "launch $pkg failed", e)
            false
        }
    }
}
