package com.rutamoto

import android.content.Context
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Cuenta de Google y respaldo en Firestore. Sin configurar, la app funciona igual y sin cuenta. */
object Cuenta {
    private val LISTAS = listOf("favs", "rutas", "motos")
    private val NUMEROS = listOf("rend2", "tanque2")

    private fun preparar(ctx: Context) {
        if (FirebaseApp.getApps(ctx).isEmpty()) FirebaseApp.initializeApp(
            ctx.applicationContext,
            FirebaseOptions.Builder().setApiKey(CuentaConfig.API_KEY).setApplicationId(CuentaConfig.APP_ID)
                .setProjectId(CuentaConfig.PROJECT_ID).build()
        )
    }

    fun correo(ctx: Context): String? {
        preparar(ctx)
        return FirebaseAuth.getInstance().currentUser?.email
    }

    /** [ctx] debe ser la actividad, para que se abra el selector de cuentas. */
    suspend fun entrar(ctx: Context) {
        preparar(ctx)
        val pedido = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(CuentaConfig.WEB_CLIENT_ID).build()).build()
        val c = CredentialManager.create(ctx).getCredential(ctx, pedido).credential
        check(c is CustomCredential && c.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL)
        val token = GoogleIdTokenCredential.createFrom(c.data).idToken
        FirebaseAuth.getInstance().signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
    }

    /** Clave de Gemini para Ev, guardada en Firestore config/ev; solo con sesión iniciada. */
    suspend fun claveEv(ctx: Context): String? = withContext(Dispatchers.IO) {
        if (!CuentaConfig.lista) return@withContext null
        preparar(ctx)
        if (FirebaseAuth.getInstance().currentUser == null) return@withContext null
        runCatching {
            FirebaseFirestore.getInstance().collection("config").document("ev")
                .get(Source.SERVER).await().getString("geminiKey")?.trim()?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    fun haySesion(ctx: Context): Boolean {
        if (!CuentaConfig.lista) return false
        preparar(ctx)
        return FirebaseAuth.getInstance().currentUser != null
    }

    fun salir(ctx: Context) {
        pausar(ctx)
        FirebaseAuth.getInstance().signOut()
    }

    /** Deja de sincronizar solo hasta que se vuelva a entrar o respaldar. */
    fun pausar(ctx: Context) { prefs(ctx).edit().remove("sincUid").remove("sincT").apply() }

    /** Al entrar: primero baja lo de la nube, luego sube la mezcla y activa lo automático. */
    suspend fun sincronizar(ctx: Context): String {
        restaurar(ctx)
        val p = prefs(ctx)
        if (p.getString("nombre", "").isNullOrBlank()) {
            FirebaseAuth.getInstance().currentUser?.displayName?.trim()?.substringBefore(" ")
                ?.takeIf { it.isNotBlank() }?.let { p.edit().putString("nombre", it).apply() }
        }
        respaldar(ctx)
        return "Cuenta sincronizada."
    }

    private val fondo = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Respaldo silencioso al salir de la app. Solo si ya se sincronizó esta cuenta. */
    fun autoRespaldo(ctx: Context) {
        if (!CuentaConfig.lista) return
        val app = ctx.applicationContext
        fondo.launch {
            runCatching {
                preparar(app)
                val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return@runCatching
                val p = prefs(app)
                if (p.getString("sincUid", null) == uid) respaldar(app, p.getLong("sincT", 0L))
            }
        }
    }

    private fun doc() = FirebaseFirestore.getInstance().collection("usuarios")
        .document(checkNotNull(FirebaseAuth.getInstance().currentUser).uid)

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("rutamoto", Context.MODE_PRIVATE)
    private fun carpeta(ctx: Context) = File(ctx.filesDir, "recorridos").apply { mkdirs() }

    /** La nube queda como este teléfono. Los recorridos se suman; no se borra ninguno. */
    suspend fun respaldar(ctx: Context, desde: Long = 0L): String = withContext(Dispatchers.IO) {
        val inicio = System.currentTimeMillis()
        val p = prefs(ctx)
        val vacio = LISTAS.all { (p.getString(it, "[]") ?: "[]") == "[]" }
        if (vacio && doc().get(Source.SERVER).await().exists()) return@withContext "Este teléfono está vacío. Usa Restaurar para no borrar tu respaldo."
        val datos = HashMap<String, Any>()
        LISTAS.forEach { datos[it] = p.getString(it, "[]") ?: "[]" }
        NUMEROS.forEach { if (p.contains(it)) datos[it] = p.getFloat(it, 0f).toDouble() }
        p.getString("nombre", "")?.takeIf { it.isNotBlank() }?.let { datos["nombre"] = it }
        doc().set(datos).await()
        var grandes = 0
        var n = 0
        carpeta(ctx).listFiles().orEmpty().filter { it.lastModified() >= desde }.forEach {
            if (it.length() > 900_000) grandes++
            else {
                doc().collection("recorridos").document(it.name).set(mapOf("json" to it.readText())).await()
                n++
            }
        }
        p.edit().putString("sincUid", FirebaseAuth.getInstance().currentUser?.uid).putLong("sincT", inicio).apply()
        "Respaldo listo: $n recorridos" + if (grandes > 0) " ($grandes muy largos no cupieron)." else "."
    }

    /** Junta lo de la nube con lo del teléfono, sin borrar nada. */
    suspend fun restaurar(ctx: Context): String = withContext(Dispatchers.IO) {
        val nube = doc().get(Source.SERVER).await()
        if (!nube.exists()) return@withContext "Todavía no hay respaldo en esta cuenta."
        val p = prefs(ctx)
        val e = p.edit()
        LISTAS.forEach { clave ->
            val junto = LinkedHashMap<String, JSONObject>()
            listOf(nube.getString(clave) ?: "[]", p.getString(clave, "[]") ?: "[]").forEach { texto ->
                val a = JSONArray(texto)
                for (i in 0 until a.length()) a.getJSONObject(i).let { junto[it.optString("n")] = it }
            }
            e.putString(clave, JSONArray(junto.values.toList()).toString())
        }
        NUMEROS.forEach { k -> if (!p.contains(k)) nube.getDouble(k)?.let { e.putFloat(k, it.toFloat()) } }
        if (p.getString("nombre", "").isNullOrBlank()) nube.getString("nombre")?.let { e.putString("nombre", it) }
        e.apply()
        var n = 0
        doc().collection("recorridos").get(Source.SERVER).await().documents.forEach { d ->
            val f = File(carpeta(ctx), File(d.id).name)
            val json = d.getString("json")
            if (!f.exists() && json != null) { f.writeText(json); n++ }
        }
        "Restaurado. Recorridos nuevos: $n."
    }

    suspend fun borrarNube(): Unit = withContext(Dispatchers.IO) {
        doc().collection("recorridos").get(Source.SERVER).await().documents.forEach { it.reference.delete().await() }
        doc().delete().await()
        Unit
    }
}

@Composable
fun SeccionCuenta(vm: AppVM) {
    val ctx = LocalContext.current
    val ambito = rememberCoroutineScope()
    Seccion("Cuenta")
    if (!CuentaConfig.lista) {
        T("Falta configurar Firebase (ver README).", 14)
        return
    }
    var correo by remember { mutableStateOf(Cuenta.correo(ctx)) }
    var mensaje by remember { mutableStateOf("") }
    var ocupado by remember { mutableStateOf(false) }
    var confirmar by remember { mutableStateOf(false) }
    fun hacer(tarea: suspend () -> String) {
        if (ocupado) return
        ocupado = true
        mensaje = "Un momento…"
        ambito.launch {
            mensaje = try { tarea() }
            catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (e: Exception) { "No se pudo: " + (e.message ?: e.javaClass.simpleName) }
            correo = Cuenta.correo(ctx)
            ocupado = false
        }
    }
    if (correo == null) {
        T("Crea tu cuenta para guardar recorridos, lugares y tu nombre.", 14)
        Chip("Registrarme / entrar con Google", true) { hacer { Cuenta.entrar(ctx); Cuenta.sincronizar(ctx).also { vm.recargar() } } }
    } else {
        T(correo ?: "", 15, true)
        var apodo by remember(vm.ui.collectAsState().value.nombre) { mutableStateOf(vm.ui.value.nombre) }
        OutlinedTextField(apodo, { apodo = it }, Modifier.fillMaxWidth(), singleLine = true, label = { T("¿Cómo quieres que te llame Ev?", 13) })
        Chip("Guardar nombre", false) { hacer { vm.setNombre(apodo); Cuenta.respaldar(ctx) } }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Respaldar", true) { hacer { Cuenta.respaldar(ctx) } }
            Chip("Restaurar", false) { hacer { Cuenta.restaurar(ctx).also { vm.recargar() } } }
            Chip("Cerrar sesión", false) { Cuenta.salir(ctx); correo = null; mensaje = "" }
            Chip(if (confirmar) "Confirmar borrado" else "Borrar de la nube", confirmar) {
                if (confirmar) hacer { Cuenta.borrarNube(); Cuenta.pausar(ctx); "Datos de la nube borrados." }
                confirmar = !confirmar
            }
        }
    }
    if (mensaje.isNotEmpty()) T(mensaje, 14)
}

/** Varias motos, cada una con su rendimiento y tanque. */
@Composable
fun Garaje(vm: AppVM, ui: Ui) {
    val ctx = LocalContext.current
    val p = remember { ctx.getSharedPreferences("rutamoto", Context.MODE_PRIVATE) }
    var motos by remember {
        val a = runCatching { JSONArray(p.getString("motos", "[]")) }.getOrDefault(JSONArray())
        mutableStateOf((0 until a.length()).map { a.getJSONObject(it) })
    }
    var nombre by remember { mutableStateOf("") }
    fun guardar(l: List<JSONObject>) {
        motos = l
        p.edit().putString("motos", JSONArray(l).toString()).apply()
    }
    Seccion("Mis motos")
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        motos.forEach { m ->
            Chip(m.optString("n"), nombre == m.optString("n")) {
                nombre = m.optString("n")
                vm.setRendimiento(m.optDouble("r", 0.0).toFloat())
                vm.setTanque(m.optDouble("t", 12.0).toFloat())
            }
        }
    }
    OutlinedTextField(nombre, { nombre = it }, Modifier.fillMaxWidth(), singleLine = true, label = { T("Nombre de la moto", 13) })
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Chip("Guardar datos actuales", true) {
            val n = nombre.trim()
            if (n.isNotEmpty()) guardar(motos.filter { it.optString("n") != n } +
                JSONObject().put("n", n).put("r", ui.rendimiento.toDouble()).put("t", ui.tanque.toDouble()))
        }
        if (motos.any { it.optString("n") == nombre }) Chip("Quitar", false) { guardar(motos.filter { it.optString("n") != nombre }); nombre = "" }
    }
}
