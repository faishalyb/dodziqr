package com.faishalyb.dodziqr.data.pengingat

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.faishalyb.dodziqr.R

/** Notifikasi pengingat shalat. Suara bawaan sistem (bukan adzan), bisa diubah pengguna per channel. */
object NotifikasiPengingat {
    private const val CHANNEL = "pengingat_shalat"
    private const val ID_NOTIFIKASI = 1001
    private const val WARNA_AKSEN = 0xFF1E6B52.toInt()

    fun buatChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(CHANNEL, "Pengingat shalat", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Pemberitahuan $MENIT_SEBELUM_SHALAT menit sebelum masuk waktu shalat"
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** Izin notifikasi ada (Android 13+) dan notifikasi aplikasi tidak dimatikan pengguna. */
    fun diizinkan(context: Context): Boolean {
        val izin = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        return izin && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun tampilkan(context: Context, p: PengingatShalat, sekarang: Long) {
        if (!diizinkan(context)) return
        val buka = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        val notifikasi = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notifikasi)
            .setColor(WARNA_AKSEN)
            .setContentTitle(p.judul(sekarang))
            .setContentText(p.keterangan)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            // Hilang sendiri setelah tidak relevan lagi.
            .setTimeoutAfter((p.waktuShalat + 30 * 60_000L - sekarang).coerceAtLeast(60_000L))
            .apply {
                if (buka != null) {
                    setContentIntent(
                        PendingIntent.getActivity(
                            context,
                            0,
                            buka,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                        ),
                    )
                }
            }
            .build()
        try {
            NotificationManagerCompat.from(context).notify(ID_NOTIFIKASI, notifikasi)
        } catch (_: SecurityException) {
            // Izin dicabut tepat sebelum notify.
        }
    }
}
