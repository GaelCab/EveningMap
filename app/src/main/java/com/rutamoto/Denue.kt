package com.rutamoto

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.Normalizer

/**
 * DENUE del INEGI (Directorio Estadístico Nacional de Unidades Económicas):
 * negocios y lugares de México con nombre, giro, dirección y coordenadas.
 * Complementa a Photon/Nominatim (OpenStreetMap) en búsqueda y cercanos.
 *
 * TOKEN: es gratuito y personal. Regístrate en
 * https://www.inegi.org.mx/servicios/api_denue.html y pega tu token abajo,
 * entre las comillas de [DENUE_TOKEN]. También puede venir del secreto
 * DENUE_TOKEN de GitHub Actions (BuildConfig.DENUE_TOKEN) sin tocar código.
 * Sin token, DENUE se salta en silencio y la app funciona como antes.
 * Nunca compartas el token en chats públicos ni lo subas a un repo público.
 */
object Denue {
    // ⬇️ PEGA AQUÍ TU TOKEN DEL DENUE (entre las comillas). Vacío = desactivado.
    private const val DENUE_TOKEN = ""

    private val token: String
        get() = DENUE_TOKEN.ifBlank { BuildConfig.DENUE_TOKEN }.trim()

    /** ¿Hay token configurado? Sin token no se hace ninguna petición. */
    val activo: Boolean get() = token.isNotBlank()

    /**
     * Palabras de búsqueda DENUE por categoría. Ojo: el DENUE busca en el
     * nombre y la clase de actividad, y "gasolinera" no devuelve nada cerca
     * de Villa del Carbón; la clase es "Comercio al por menor de gasolina
     * y diésel", así que se busca "gasolina". Varias palabras se unen.
     */
    private val PALABRAS_CATEGORIA = mapOf(
        "amenity:fuel" to listOf("gasolina"),
        "amenity:restaurant" to listOf("restaurante", "comida"),
        "amenity:cafe" to listOf("cafeteria", "cafe"),
        "shop:motorcycle" to listOf("motocicletas", "taller mecanico"),
        "shop:convenience" to listOf("tienda", "abarrotes"),
        "amenity:pharmacy" to listOf("farmacia"),
        "amenity:hospital" to listOf("hospital", "clinica"),
        "amenity:bank" to listOf("banco"),
        "amenity:atm" to listOf("cajero"),
        "tourism:hotel" to listOf("hotel"),
        "amenity:parking" to listOf("estacionamiento")
    )

    /** Si el usuario escribe la categoría, se traduce a la palabra que sí responde el DENUE. */
    private val SINONIMOS = mapOf(
        "gasolinera" to "gasolina", "gasolineras" to "gasolina",
        "cafeterias" to "cafeteria", "restaurantes" to "restaurante",
        "farmacias" to "farmacia", "hospitales" to "hospital",
        "bancos" to "banco", "cajeros" to "cajero", "hoteles" to "hotel",
        "tiendas" to "tienda", "estacionamientos" to "estacionamiento",
        "comer" to "comida"
    )

    /** Categoría interna (para el ícono) según la etiqueta de cercanos. */
    private val TIPO_CATEGORIA = mapOf(
        "amenity:fuel" to "gasolina",
        "amenity:restaurant" to "comida",
        "amenity:cafe" to "cafe",
        "shop:motorcycle" to "taller",
        "shop:convenience" to "tienda",
        "amenity:pharmacy" to "farmacia",
        "amenity:hospital" to "hospital",
        "amenity:bank" to "banco",
        "amenity:atm" to "banco",
        "tourism:hotel" to "hotel",
        "amenity:parking" to "estacionamiento"
    )

    // Caché en memoria por palabra+zona (celda de ~1 km): evita repetir
    // peticiones mientras escribes o te mueves poco. Máximo 40 entradas.
    private val cache = LinkedHashMap<String, List<Lugar>>(120, 0.75f, true)

    private fun celda(p: LatLon) = "${(p.lat * 100).toInt()},${(p.lon * 100).toInt()}"

    /**
     * Negocios DENUE que coinciden con [palabra] alrededor de [cerca],
     * radio en metros (la API acepta hasta 5000). Lista vacía si no hay
     * token, si la API responde error/HTML o si no hay internet: nunca truena.
     */
    suspend fun buscar(palabra: String, cerca: LatLon, radio: Int = 5000, tipo: String = ""): List<Lugar> =
        withContext(Dispatchers.IO) {
            val t = token
            val q = SINONIMOS[limpio(palabra.trim())] ?: palabra.trim()
            if (t.isBlank() || q.length < 3) return@withContext emptyList()
            val r = radio.coerceIn(100, 5000)
            val clave = "${q.lowercase()}|${celda(cerca)}|$r"
            synchronized(cache) { cache[clave] }?.let { return@withContext it }
            val resultado = try {
                val url = "https://www.inegi.org.mx/app/api/denue/v1/consulta/Buscar/" +
                    URLEncoder.encode(q, "UTF-8").replace("+", "%20") +
                    "/${cerca.lat},${cerca.lon}/$r/$t"
                parsear(get(url), tipo)
            } catch (e: Exception) {
                emptyList()
            }
            if (resultado.isNotEmpty()) synchronized(cache) {
                cache[clave] = resultado
                while (cache.size > 120) cache.remove(cache.keys.first())
            }
            resultado
        }

    /**
     * Cercanos de una categoría vía DENUE cubriendo ~15 km: la API acepta
     * máximo 5 km por consulta, así que se consulta una cuadrícula 3x3.
     * Cada respuesta se entrega en [parcial] en cuanto llega, sin esperar a las demás.
     */
    suspend fun cercanos(etiqueta: String, cerca: LatLon, parcial: suspend (List<Lugar>) -> Unit) {
        val palabras = PALABRAS_CATEGORIA[etiqueta] ?: return
        val tipo = TIPO_CATEGORIA[etiqueta] ?: ""
        val pasoLat = 6000.0 / 111320.0
        val pasoLon = 6000.0 / (111320.0 * kotlin.math.cos(Math.toRadians(cerca.lat)).coerceAtLeast(0.2))
        // Primero tu zona y al final las esquinas.
        val centros = (-1..1).flatMap { dy -> (-1..1).map { dx -> dy to dx } }
            .sortedBy { (dy, dx) -> dy * dy + dx * dx }
            .map { (dy, dx) -> LatLon(cerca.lat + dy * pasoLat, cerca.lon + dx * pasoLon) }
        coroutineScope {
            centros.forEach { centro ->
                palabras.forEach { palabra -> launch { parcial(buscar(palabra, centro, 5000, tipo)) } }
            }
        }
    }

    /** Cercanos de una categoría alrededor de varios puntos (los de una ruta), 5 km cada uno. */
    suspend fun enPuntos(etiqueta: String, centros: List<LatLon>): List<Lugar> = coroutineScope {
        val palabras = PALABRAS_CATEGORIA[etiqueta] ?: return@coroutineScope emptyList()
        val tipo = TIPO_CATEGORIA[etiqueta] ?: ""
        centros.flatMap { c -> palabras.map { p -> async { buscar(p, c, 5000, tipo) } } }.flatMap { it.await() }
    }

    private val fondo = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * Para las sugerencias al escribir: si el INEGI tarda, no se le espera.
     * La consulta sigue y queda en caché para la siguiente letra.
     */
    suspend fun buscarPronto(palabra: String, cerca: LatLon): List<Lugar> {
        val tarea = fondo.async { buscar(palabra, cerca) }
        return withTimeoutOrNull(2000) { tarea.await() } ?: emptyList()
    }

    private fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.setRequestProperty("User-Agent", "EveningMap/1.0 (app personal de navegacion)")
        c.setRequestProperty("Accept", "application/json")
        c.connectTimeout = 4000
        c.readTimeout = 5000
        try {
            if (c.responseCode !in 200..299) return ""
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    /**
     * Parseo defensivo: si viene HTML de error u otra cosa, lista vacía.
     * Ojo: la API del INEGI devuelve el JSON entre comillas (doble
     * codificado, empieza con " y no con [), así que primero se desenvuelve.
     */
    private fun parsear(cuerpo: String, tipo: String): List<Lugar> {
        var texto = cuerpo.trim()
        if (texto.startsWith("\"")) {
            texto = try { JSONArray("[$texto]").optString(0).trim() } catch (e: Exception) { return emptyList() }
        }
        if (!texto.startsWith("[")) return emptyList()
        val a = try { JSONArray(texto) } catch (e: Exception) { return emptyList() }
        val out = ArrayList<Lugar>()
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            fun campo(vararg nombres: String): String {
                for (n in nombres) {
                    val v = o.optString(n).trim()
                    if (v.isNotBlank() && !v.equals("null", true)) return v
                }
                return ""
            }
            val lat = campo("Latitud", "latitud").toDoubleOrNull() ?: continue
            val lon = campo("Longitud", "longitud").toDoubleOrNull() ?: continue
            if (lat == 0.0 && lon == 0.0) continue
            val nombre = campo("Nombre", "nombre").ifBlank { campo("Razon_social", "RazonSocial") }
            if (nombre.isBlank()) continue
            val calle = listOf(
                campo("Tipo_vialidad"), campo("Calle"), campo("Num_Exterior")
            ).filter { it.isNotBlank() }.joinToString(" ")
            val detalle = listOf(
                calle,
                campo("Colonia"),
                campo("Ubicacion"),
                campo("Telefono").takeIf { it.isNotBlank() }?.let { "Tel. $it" } ?: "",
                "DENUE"
            ).filter { it.isNotBlank() }.distinct().joinToString(", ")
            out.add(Lugar(nombre, lat, lon, detalle, tipo))
        }
        return out
    }

    private val MARCAS = Regex("\\p{M}+")

    private fun limpio(t: String): String =
        Normalizer.normalize(t.lowercase(), Normalizer.Form.NFD).replace(MARCAS, "")

    /** Junta dos listas quitando el mismo negocio repetido (mismo nombre a <150 m). */
    fun unir(base: List<Lugar>, extra: List<Lugar>): List<Lugar> {
        if (extra.isEmpty()) return base
        // Se agrupa por nombre: con cientos de negocios, comparar todos contra todos era muy lento.
        val porNombre = HashMap<String, MutableList<Lugar>>()
        base.forEach { porNombre.getOrPut(limpio(it.nombre)) { ArrayList() }.add(it) }
        val out = ArrayList(base)
        for (x in extra) {
            val iguales = porNombre.getOrPut(limpio(x.nombre)) { ArrayList() }
            if (iguales.none { dist(LatLon(it.lat, it.lon), LatLon(x.lat, x.lon)) < 150 }) {
                out.add(x)
                iguales.add(x)
            }
        }
        return out
    }
}
