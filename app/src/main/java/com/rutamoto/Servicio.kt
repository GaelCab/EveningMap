package com.rutamoto

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat

/** Mantiene viva la guía con la pantalla apagada mientras navegas o vas en rodada. */
class ServicioGuia : Service() {
    private var despierto: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val canal = "guia"
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(canal, "Guía activa", NotificationManager.IMPORTANCE_LOW))
        val abrir = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE
        )
        val n = Notification.Builder(this, canal)
            .setSmallIcon(R.drawable.ic_arrow)
            .setContentTitle("Evening Map sigue guiando")
            .setContentText("GPS activo. Toca para volver al mapa.")
            .setContentIntent(abrir)
            .setOngoing(true)
            .build()
        try {
            ServiceCompat.startForeground(
                this, 7, n, if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION else 0
            )
        } catch (e: Exception) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (despierto == null) {
            despierto = getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "EveningMap:guia")
                .apply { acquire(8 * 60 * 60 * 1000L) }
        }
        return START_NOT_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        stopSelf()
    }

    override fun onDestroy() {
        despierto?.let { if (it.isHeld) it.release() }
        despierto = null
        super.onDestroy()
    }

    companion object {
        fun poner(ctx: Context, activo: Boolean) {
            val i = Intent(ctx, ServicioGuia::class.java)
            try {
                if (!activo) ctx.stopService(i)
                else if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                    ContextCompat.startForegroundService(ctx, i)
                }
            } catch (e: Exception) {
                // Android no deja iniciarlo desde segundo plano; se intenta de nuevo al volver.
            }
        }
    }
}
