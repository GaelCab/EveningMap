package com.rutamoto

import org.json.JSONObject

/** Servidor de rutas de respaldo (OSRM de OpenStreetMap). */
object Respaldo {
    fun url(puntos: List<LatLon>): String =
        "https://routing.openstreetmap.de/routed-car/route/v1/driving/" +
            puntos.joinToString(";") { "${it.lon},${it.lat}" } +
            "?overview=false&geometries=polyline6&steps=true" + if (puntos.size == 2) "&alternatives=true" else ""

    fun parse(json: String): List<Ruta> {
        val rutas = JSONObject(json).getJSONArray("routes")
        return (0 until rutas.length()).map { n ->
            val r = rutas.getJSONObject(n)
            val pts = ArrayList<LatLon>()
            val man = ArrayList<Maniobra>()
            val legs = r.getJSONArray("legs")
            for (k in 0 until legs.length()) {
                val pasos = legs.getJSONObject(k).getJSONArray("steps")
                for (i in 0 until pasos.length()) {
                    val p = pasos.getJSONObject(i)
                    val m = p.getJSONObject("maneuver")
                    val inicio = if (pts.isEmpty()) 0 else pts.size - 1
                    val linea = Net.decodificar(p.getString("geometry"))
                    if (pts.isEmpty()) pts.addAll(linea) else pts.addAll(linea.drop(1))
                    val (texto, tipo) = indicacion(m.optString("type"), m.optString("modifier"), listOf(p.optString("name"), p.optString("ref").substringBefore(';')).filter { it.isNotBlank() }.joinToString(", "), m.optInt("exit"))
                    man.add(Maniobra(texto, texto, tipo, p.optDouble("distance") / 1000, p.optDouble("duration"), inicio))
                }
            }
            Ruta(pts, r.getDouble("distance") / 1000, r.getDouble("duration"), man)
        }.also { if (it.isEmpty() || it[0].pts.size < 2) throw java.io.IOException("sin ruta") }
    }

    /** Texto en español y número de maniobra (los mismos números que usa el servidor principal). */
    private fun indicacion(tipo: String, giro: String, calle: String, salida: Int): Pair<String, Int> {
        val en = if (calle.isBlank()) "" else " en $calle"
        if (tipo == "arrive") return "Llegas a tu destino" to 4
        if (tipo == "depart") return "Sal$en" to 1
        if (tipo == "roundabout" || tipo == "rotary") return "En la glorieta toma la salida $salida$en" to 26
        return when (giro) {
            "left" -> "Gira a la izquierda$en" to 15
            "right" -> "Gira a la derecha$en" to 10
            "slight left" -> "Ligeramente a la izquierda$en" to 16
            "slight right" -> "Ligeramente a la derecha$en" to 9
            "sharp left" -> "Giro cerrado a la izquierda$en" to 14
            "sharp right" -> "Giro cerrado a la derecha$en" to 11
            "uturn" -> "Da la vuelta en U$en" to 13
            else -> "Sigue derecho$en" to 8
        }
    }
}
