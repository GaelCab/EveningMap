package com.rutamoto

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : ComponentActivity() {
    private val vm: AppVM by viewModels()

    private val permisos = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        vm.iniciarUbicacion()
    }

    private val voz = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val txt = r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!txt.isNullOrBlank()) vm.buscar(txt, elegirPrimero = true)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        // Pide la tasa de refresco más alta de la pantalla (90 o 120 Hz si la tiene).
        @Suppress("DEPRECATION")
        val hz = windowManager.defaultDisplay.supportedModes.maxOf { it.refreshRate }
        window.attributes = window.attributes.apply { preferredRefreshRate = hz }
        permisos.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.SEND_SMS) + if (android.os.Build.VERSION.SDK_INT >= 33) arrayOf(Manifest.permission.POST_NOTIFICATIONS) else emptyArray())
        leerInvitacion(intent)
        setContent {
            val ui by vm.ui.collectAsState()
            val inmersivo = ui.soloMapa || ui.navegando
            // Íconos de la barra de estado oscuros sobre el tema claro.
            val claro = !paleta(ui.tema, java.time.LocalTime.now().hour).oscuro
            LaunchedEffect(claro) {
                val barras = WindowCompat.getInsetsController(window, window.decorView)
                barras.isAppearanceLightStatusBars = claro
                barras.isAppearanceLightNavigationBars = claro
            }
            LaunchedEffect(inmersivo) {
                val c = WindowCompat.getInsetsController(window, window.decorView)
                c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                if (inmersivo) c.hide(WindowInsetsCompat.Type.systemBars()) else c.show(WindowInsetsCompat.Type.systemBars())
            }
            RutaMotoApp(vm, onVoz = ::hablar, onAcceso = ::abrirAcceso)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        leerInvitacion(intent)
    }

    private fun leerInvitacion(i: Intent?) {
        if (i?.action == Intent.ACTION_SEND) i.getStringExtra(Intent.EXTRA_TEXT)?.let { vm.recibirInvitacion(it) }
    }

    private fun hablar() {
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_PROMPT, "¿A dónde vas?")
        try { voz.launch(i) } catch (e: Exception) { vm.aviso("Tu teléfono no tiene dictado por voz") }
    }

    private fun abrirAcceso() {
        startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    }

    override fun onStop() {
        super.onStop()
        Cuenta.autoRespaldo(this)
    }

    override fun onResume() {
        super.onResume()
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) vm.iniciarUbicacion()
        MediaBridge.iniciar(this)
        vm.refrescarAcceso()
        vm.revisarServicio()
    }
}
