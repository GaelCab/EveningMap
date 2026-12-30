package com.rutamoto

/** Un lugar donde te quedaste detenido un buen rato durante el recorrido. */
data class Alto(val lat: Double, val lon: Double, val desde: Long, val seg: Long, val nombre: String = "")

/** Un tramo donde avanzaste despacio o donde había gente de tu rodada detenida. */
data class Lento(
    val pts: List<LatLon>,
    /** Tu velocidad en ese tramo; negativa si no la hay. */
    val velKmh: Float,
    val seg: Long,
    val detenidos: Int = 0,
    val nombre: String = ""
)

data class Recorrido(
    val inicio: Long,
    val fin: Long,
    val km: Double,
    val segMov: Long,
    val velMax: Float,
    val pts: List<LatLon>,
    val altos: List<Alto> = emptyList(),
    val lentos: List<Lento> = emptyList(),
    val destino: String = ""
) {
    /** Media en movimiento: las paradas no cuentan. */
    val velMedia: Double get() = if (segMov > 0) km / (segMov / 3600.0) else 0.0
    val segTotal: Long get() = (fin - inicio) / 1000
}

/** Graba el recorrido mientras navegas, vas en rodada o lo pides a mano. */
class Grabadora {
    private class Trozo {
        val pts = ArrayList<LatLon>()
        var metros = 0.0
        var ms = 0L
    }

    private val pts = ArrayList<LatLon>()
    private val altos = ArrayList<Alto>()
    private val trozos = ArrayList<Trozo>()
    private val parados = ArrayList<Pair<String, LatLon>>()
    private var trozo: Trozo? = null
    private var metros = 0.0
    private var inicio = 0L
    private var fin = 0L
    private var movidoMs = 0L
    private var velMax = 0f
    private var ultimo: LatLon? = null
    private var marca = 0L
    private var ancla: LatLon? = null
    private var anclaT = 0L

    val activa: Boolean get() = inicio != 0L

    /** Cuánto llevas sin avanzar. */
    fun quietoMs(t: Long): Long = if (fin == 0L) 0L else t - fin

    fun agregar(p: LatLon, velKmh: Float, t: Long) {
        revisarAlto(p, t)
        val antes = ultimo
        if (antes == null) {
            ultimo = p
            marca = t
            return
        }
        if (velKmh > velMax && velKmh < 300) velMax = velKmh
        // Parado, el GPS "baila": solo se cuenta en movimiento.
        if (velKmh < 3f) {
            marca = t
            return
        }
        val d = dist(antes, p)
        if (d < 8) return
        if (inicio == 0L) {
            inicio = marca
            fin = marca
            pts.add(antes)
        }
        if (d < 500) {
            metros += d
            movidoMs += (t - marca).coerceIn(0, 10_000)
            sumarAlTrozo(antes, p, d, t - fin)
        } else {
            trozo = null
        }
        pts.add(p)
        ultimo = p
        marca = t
        fin = t
    }

    /** Un alto es quedarte dentro de 40 m durante 2 minutos o más. */
    private fun revisarAlto(p: LatLon, t: Long) {
        val a = ancla
        if (a != null) {
            val lejos = dist(a, p)
            if (lejos <= 40) return
            // Si el salto es enorme fue que se perdió la señal, no una parada.
            if (inicio != 0L && anclaT >= inicio && t - anclaT >= 120_000 && lejos < 300) {
                altos.add(Alto(a.lat, a.lon, anclaT, (t - anclaT) / 1000))
                trozo = null
            }
        }
        ancla = p
        anclaT = t
    }

    /** Junta el avance en trozos de unos 200 m, con el tiempo real que tomó cada uno. */
    private fun sumarAlTrozo(a: LatLon, b: LatLon, d: Double, ms: Long) {
        if (ms >= 120_000) {
            trozo = null
            return
        }
        val tz = trozo ?: Trozo().also { it.pts.add(a); trozo = it }
        tz.pts.add(b)
        tz.metros += d
        tz.ms += ms
        if (tz.metros >= 200) {
            trozos.add(tz)
            trozo = null
        }
    }

    /** Alguien de tu rodada está detenido cerca de ti. */
    fun detenido(quien: String, p: LatLon) {
        if (!activa || parados.size >= 500) return
        if (parados.none { it.first == quien && dist(it.second, p) < 60 }) parados.add(quien to p)
    }

    private fun vel(metros: Double, ms: Long): Float = if (ms > 0) (metros / ms * 3600).toFloat() else -1f

    private fun tramosLentos(): List<Lento> {
        val media = if (movidoMs > 0) metros / movidoMs * 3600 else 0.0
        val umbral = (media * 0.55).coerceIn(12.0, 35.0)
        fun junto(p: LatLon) = altos.any { dist(p, LatLon(it.lat, it.lon)) < 80 }

        // Se unen los trozos lentos seguidos. El primero no cuenta: salir siempre es lento.
        val grupos = ArrayList<ArrayList<Trozo>>()
        var seguido = false
        trozos.forEachIndexed { i, tz ->
            val lento = i > 0 && tz.ms > 0 && vel(tz.metros, tz.ms) < umbral && tz.pts.none { junto(it) }
            if (lento) {
                if (seguido && dist(grupos.last().last().pts.last(), tz.pts.first()) < 60) grupos.last().add(tz)
                else grupos.add(arrayListOf(tz))
            }
            seguido = lento
        }
        val zonas = grupos.map { g ->
            val linea = g.flatMap { it.pts }
            val quienes = parados.filter { x -> linea.any { dist(it, x.second) < 200 } }.map { it.first }.distinct()
            val ms = g.sumOf { it.ms }
            Lento(linea, vel(g.sumOf { it.metros }, ms), ms / 1000, quienes.size)
        }.toMutableList()

        // Puntos donde se detuvieron dos o más de la rodada aunque tú no fueras lento.
        val sueltos = parados.filter { x ->
            !junto(x.second) && zonas.none { z -> z.pts.any { dist(it, x.second) < 200 } }
        }.toMutableList()
        while (sueltos.isNotEmpty()) {
            val centro = sueltos.first().second
            val cerca = sueltos.filter { dist(it.second, centro) < 150 }
            sueltos.removeAll(cerca)
            val quienes = cerca.map { it.first }.distinct().size
            if (quienes < 2) continue
            val mio = trozos.firstOrNull { tz -> tz.pts.any { dist(it, centro) < 200 } }
            zonas.add(Lento(listOf(centro), mio?.let { vel(it.metros, it.ms) } ?: -1f, (mio?.ms ?: 0L) / 1000, quienes))
        }
        return zonas.sortedWith(compareByDescending<Lento> { it.detenidos }.thenBy { it.velKmh }).take(4)
    }

    /** Lo grabado hasta ahora, sin cortar; null si casi no ha habido recorrido. */
    fun instantanea(destino: String = ""): Recorrido? {
        if (metros < 300) return null
        val paso = pts.size / 1500 + 1
        val linea = pts.filterIndexed { i, _ -> i % paso == 0 || i == pts.size - 1 }
        return Recorrido(inicio, fin, metros / 1000, movidoMs / 1000, velMax, linea, altos.toList(), tramosLentos(), destino)
    }

    /** Cierra la grabación y empieza de cero. */
    fun terminar(destino: String = ""): Recorrido? {
        val r = instantanea(destino)
        pts.clear()
        altos.clear()
        trozos.clear()
        parados.clear()
        trozo = null
        metros = 0.0
        inicio = 0L
        fin = 0L
        movidoMs = 0L
        velMax = 0f
        ultimo = null
        ancla = null
        return r
    }
}
