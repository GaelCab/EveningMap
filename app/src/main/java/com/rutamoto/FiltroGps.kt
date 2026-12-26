package com.rutamoto

/**
 * Limpia las lecturas de ubicación para que el marcador no brinque:
 * prefiere el GPS a la red, descarta saltos imposibles y se queda quieto cuando estás parado.
 */
class FiltroGps {
    class Lectura(val p: LatLon, val precision: Float, val velKmh: Float?, val t: Long, val satelite: Boolean)

    private var ultima: Lectura? = null
    private var ultimoSatelite = 0L
    private var rechazos = 0

    /** Devuelve la posición a usar, o null si la lectura no es confiable. */
    fun filtrar(n: Lectura): Lectura? {
        val a = ultima ?: return aceptar(n)
        val seg = (n.t - a.t) / 1000.0
        if (seg < 0) return null
        // La red (antenas y wifi) se ignora mientras el GPS esté respondiendo.
        if (!n.satelite && ultimoSatelite > 0 && n.t - ultimoSatelite < 15_000) return null
        // Una lectura muy imprecisa no reemplaza a una buena reciente.
        if (n.precision > 50f && n.precision > a.precision * 1.5f && seg < 20) return null
        val d = dist(a.p, n.p)
        // Más de 200 km/h entre dos lecturas es un brinco, salvo que la nueva sea mucho mejor.
        val imposible = d > n.precision + a.precision + 55.0 * maxOf(seg, 1.0)
        if (imposible && n.precision > a.precision * 0.5f && ++rechazos < 4) return null
        // Parado, el GPS "baila" alrededor del mismo punto.
        val vel = n.velKmh
        val quieto = (vel == null || vel < 3f) && d < maxOf(n.precision.toDouble(), 12.0)
        if (quieto) return aceptar(Lectura(a.p, minOf(a.precision, n.precision), 0f, n.t, n.satelite))
        // Con señal regular se suaviza el movimiento.
        if (!imposible && n.precision > 15f && seg < 5) {
            val k = (15.0 / n.precision).coerceIn(0.35, 1.0)
            val p = LatLon(a.p.lat + (n.p.lat - a.p.lat) * k, a.p.lon + (n.p.lon - a.p.lon) * k)
            return aceptar(Lectura(p, n.precision, vel, n.t, n.satelite))
        }
        return aceptar(n)
    }

    private fun aceptar(l: Lectura): Lectura {
        ultima = l
        if (l.satelite) ultimoSatelite = l.t
        rechazos = 0
        return l
    }
}
