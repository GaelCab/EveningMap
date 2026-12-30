package com.rutamoto

import java.text.Normalizer

/** Orden de los resultados: primero lo que se llama como escribiste y, entre eso, lo más cercano. */
object Busqueda {
    fun limpio(t: String): String =
        Normalizer.normalize(t.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")

    private val SOBRAN = setOf("de", "del", "la", "las", "el", "los", "y", "en", "a")

    private fun palabras(t: String) = limpio(t).split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }

    /** ¿Difieren en una sola letra (cambiada, de más o de menos)? */
    private fun casiIgual(a: String, b: String): Boolean {
        if (kotlin.math.abs(a.length - b.length) > 1) return false
        var i = 0
        while (i < a.length && i < b.length && a[i] == b[i]) i++
        if (i == a.length || i == b.length) return true
        return when {
            a.length == b.length -> a.substring(i + 1) == b.substring(i + 1)
            a.length > b.length -> a.substring(i + 1) == b.substring(i)
            else -> a.substring(i) == b.substring(i + 1)
        }
    }

    private fun parecida(escrita: String, palabra: String): Boolean =
        escrita.length >= 4 && (-1..1).any { casiIgual(escrita, palabra.take(escrita.length + it)) }

    /** 0: se llama así. 1: casi, o nombre y dirección juntos. 2: algo coincide. 3: nada. */
    fun grupo(consulta: String, nombre: String, detalle: String): Int {
        val todas = palabras(consulta)
        val q = todas.filter { it !in SOBRAN }.ifEmpty { todas }
        if (q.isEmpty()) return 0
        val n = palabras(nombre)
        val d = n + palabras(detalle)
        fun enNombre(w: String) = n.any { it.startsWith(w) }
        return when {
            q.all { enNombre(it) } || n.joinToString("").startsWith(q.joinToString("")) -> 0
            q.all { w -> enNombre(w) || n.any { parecida(w, it) } } -> 1
            q.any { enNombre(it) } && q.all { w -> d.any { it.startsWith(w) } } -> 1
            q.any { w -> d.any { it.startsWith(w) || parecida(w, it) } } -> 2
            else -> 3
        }
    }

    /**
     * Tus favoritos que coinciden van arriba. Lo demás se ordena por coincidencia y distancia.
     * [delTipo] son los lugares de la categoría escrita (una gasolinera cuenta aunque se llame "Pemex").
     */
    fun ordenar(consulta: String, favoritos: List<Lugar>, otros: List<Lugar>, delTipo: List<Lugar>, yo: LatLon?): List<Lugar> {
        fun lejos(l: Lugar) = if (yo == null) 0.0 else dist(yo, LatLon(l.lat, l.lon))
        val mios = favoritos.filter { grupo(consulta, it.nombre, "") <= 1 }.sortedBy { lejos(it) }.take(3)
        val resto = (delTipo.map { Triple(it, 0, lejos(it)) } +
            otros.map { Triple(it, grupo(consulta, it.nombre, it.detalle), lejos(it)) })
            // Primero lo que sí coincide; entre eso, tu zona (30 km), luego la región (150 km) y al final lo lejano.
            .sortedWith(
                compareBy<Triple<Lugar, Int, Double>> { if (it.second <= 1) 0 else 1 }
                    .thenBy { if (it.third <= 30_000) 0 else if (it.third <= 150_000) 1 else 2 }
                    .thenBy { it.second }
                    .thenBy { it.third }
            )
        // Si ya hay suficientes que sí coinciden, lo que no tiene nada que ver sobra.
        val utiles = if (resto.count { it.second <= 1 } >= 3) resto.filter { it.second <= 2 } else resto
        // Si hay coincidencias en tu región, lo lejano solo se deja cuando faltan opciones.
        val enRegion = utiles.count { it.second <= 1 && it.third <= 150_000 }
        val finales = utiles.filter { enRegion == 0 || it.third <= 150_000 || (enRegion < 3 && it.second <= 1) }
        return mios + finales.map { it.first }
    }

    private val TIPOS = listOf(
        Triple("amenity:fuel", "Gasolinera", listOf("gasolina", "gasolinera", "gasolineras", "gas")),
        Triple("amenity:restaurant", "Restaurante", listOf("comida", "restaurante", "restaurantes", "comer")),
        Triple("amenity:cafe", "Café", listOf("cafe", "cafeteria", "cafeterias")),
        Triple("shop:motorcycle", "Taller de motos", listOf("taller", "taller de motos", "mecanico")),
        Triple("shop:convenience", "Tienda", listOf("tienda", "tiendas")),
        Triple("amenity:pharmacy", "Farmacia", listOf("farmacia", "farmacias")),
        Triple("amenity:hospital", "Hospital", listOf("hospital", "hospitales")),
        Triple("amenity:bank", "Banco", listOf("banco", "bancos")),
        Triple("amenity:atm", "Cajero", listOf("cajero", "cajeros")),
        Triple("tourism:hotel", "Hotel", listOf("hotel", "hoteles")),
        Triple("amenity:parking", "Estacionamiento", listOf("estacionamiento", "estacionamientos"))
    )

    /** Si escribiste una categoría, su etiqueta de mapa y su nombre. */
    fun tipoBuscado(consulta: String): Pair<String, String>? {
        val q = limpio(consulta.trim())
        val t = TIPOS.firstOrNull { (_, _, claves) -> claves.any { it == q || (q.length >= 5 && it.startsWith(q)) } }
        return t?.let { it.first to it.second }
    }
}
