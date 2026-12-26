package com.rutamoto

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaMetadata
import android.view.KeyEvent
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

/** Canal por donde llegan los avisos de otras apps hacia la pantalla. */
object Avisos {
    val flujo = MutableSharedFlow<Aviso>(extraBufferCapacity = 16)
    fun emitir(a: Aviso) {
        flujo.tryEmit(a)
    }
}

data class Musica(
    val acceso: Boolean = false,
    val hay: Boolean = false,
    val app: String = "",
    val titulo: String = "",
    val artista: String = "",
    val sonando: Boolean = false,
    val portada: Bitmap? = null,
    val posicion: Long = 0L,
    val duracion: Long = 0L,
    val medidoEn: Long = 0L,
    val velocidad: Float = 1f
)

/** Controla lo que suena en Spotify, YouTube Music u otra app de música instalada. */
object MediaBridge {
    val estado = MutableStateFlow(Musica())
    private var ctrl: MediaController? = null
    private var oyente: MediaSessionManager.OnActiveSessionsChangedListener? = null
    private var appCtx: Context? = null
    /** App de música elegida por el usuario; tiene prioridad sobre las demás. */
    var preferida = ""

    private val cb = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            publicar()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            publicar()
        }

        override fun onSessionDestroyed() {
            ctrl = null
            publicar()
        }
    }

    fun tieneAcceso(ctx: Context): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)

    fun iniciar(ctx: Context) {
        val app = ctx.applicationContext
        appCtx = app
        preferida = Prefs(app).musicaApp
        if (!tieneAcceso(app)) {
            estado.value = Musica(acceso = false)
            return
        }
        val msm = app.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
        val cn = ComponentName(app, AppNotificationListener::class.java)
        try {
            oyente?.let { msm.removeOnActiveSessionsChangedListener(it) }
            val l = MediaSessionManager.OnActiveSessionsChangedListener { lista -> enlazar(lista) }
            oyente = l
            msm.addOnActiveSessionsChangedListener(l, cn)
            enlazar(msm.getActiveSessions(cn))
        } catch (e: SecurityException) {
            estado.value = Musica(acceso = false)
        }
    }

    private fun enlazar(lista: List<MediaController>?) {
        ctrl?.unregisterCallback(cb)
        val c = lista?.firstOrNull { it.packageName == preferida }
            ?: lista?.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: lista?.firstOrNull()
        ctrl = c
        c?.registerCallback(cb)
        publicar()
    }

    private fun publicar() {
        val c = ctrl
        if (c == null) {
            estado.value = Musica(acceso = true)
            return
        }
        val m = c.metadata
        val pm = appCtx?.packageManager
        val nombre = try {
            pm?.getApplicationLabel(pm.getApplicationInfo(c.packageName, 0))?.toString() ?: c.packageName
        } catch (e: Exception) {
            c.packageName
        }
        estado.value = Musica(
            acceso = true,
            hay = true,
            app = nombre,
            titulo = m?.getString(MediaMetadata.METADATA_KEY_TITLE)
                ?: m?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE) ?: "",
            artista = m?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: m?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE) ?: "",
            sonando = c.playbackState?.state == PlaybackState.STATE_PLAYING,
            portada = portadaDe(c.packageName, m),
            posicion = c.playbackState?.position ?: 0L,
            duracion = m?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L,
            medidoEn = c.playbackState?.lastPositionUpdateTime ?: 0L,
            velocidad = c.playbackState?.playbackSpeed ?: 1f
        )
    }

    /** Cada app entrega la portada a su manera: imagen, dirección o dentro de su notificación. */
    private fun portadaDe(pkg: String, m: MediaMetadata?): Bitmap? {
        val directa = m?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: m?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: m?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        if (directa != null) return directa
        val uri = m?.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
            ?: m?.getString(MediaMetadata.METADATA_KEY_ART_URI)
            ?: m?.getString(MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI)
        if (uri != null) {
            if (uri == ultimaUri && ultimaImagen != null) return ultimaImagen
            if (uri != ultimaUri) {
                ultimaUri = uri
                ultimaImagen = null
                cargar(uri)
            }
        }
        return portadasAviso[pkg]
    }

    private var ultimaUri = ""
    private var ultimaImagen: Bitmap? = null
    val portadasAviso = HashMap<String, Bitmap>()

    private fun cargar(uri: String) {
        val ctx = appCtx ?: return
        Thread {
            val img = try {
                val entrada = if (uri.startsWith("http")) java.net.URL(uri).openStream()
                else ctx.contentResolver.openInputStream(android.net.Uri.parse(uri))
                entrada?.use { android.graphics.BitmapFactory.decodeStream(it) }
            } catch (e: Exception) {
                null
            }
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                if (uri == ultimaUri && img != null) {
                    ultimaImagen = img
                    publicar()
                }
            }
        }.start()
    }

    /** Portada tomada de la notificación del reproductor. */
    fun portadaDeAviso(ctx: Context, sbn: StatusBarNotification) {
        val n = sbn.notification ?: return
        if (!n.extras.containsKey(Notification.EXTRA_MEDIA_SESSION)) return
        val icono = n.getLargeIcon() ?: return
        val dibujo = try { icono.loadDrawable(ctx) } catch (e: Exception) { null } ?: return
        portadasAviso[sbn.packageName] = dibujo.toBitmap(384, 384)
        if (ctrl?.packageName == sbn.packageName) publicar()
    }

    /** Sin sesión detectada: manda el botón multimedia, como lo haría un audífono. */
    private fun tecla(codigo: Int) {
        val am = appCtx?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, codigo))
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, codigo))
    }

    fun playPausa() {
        val c = ctrl ?: return tecla(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        if (c.playbackState?.state == PlaybackState.STATE_PLAYING) c.transportControls.pause()
        else c.transportControls.play()
    }

    fun siguiente() {
        val c = ctrl ?: return tecla(KeyEvent.KEYCODE_MEDIA_NEXT)
        c.transportControls.skipToNext()
    }

    fun anterior() {
        val c = ctrl ?: return tecla(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
        c.transportControls.skipToPrevious()
    }
}

/** Recibe las notificaciones del teléfono y deja pasar solo las de las apps que elegiste. */
class AppNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        MediaBridge.iniciar(applicationContext)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val pkg = sbn.packageName
        if (pkg == packageName) return
        MediaBridge.portadaDeAviso(this, sbn)
        val prefs = Prefs(this)
        if (!prefs.avisosOn || pkg !in prefs.apps) return
        val n = sbn.notification ?: return
        if ((n.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
        if (sbn.isOngoing) return
        val extras = n.extras
        val titulo = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
        val texto = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""
        if (titulo.isEmpty() && texto.isEmpty()) return
        val etiqueta = try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
        } catch (e: Exception) {
            pkg
        }
        Avisos.emitir(Aviso(etiqueta, titulo, texto))
    }
}
