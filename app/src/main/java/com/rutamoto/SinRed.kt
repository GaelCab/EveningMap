package com.rutamoto

import android.content.Context
import org.maplibre.android.MapLibre
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.offline.OfflineManager
import org.maplibre.android.offline.OfflineRegion
import org.maplibre.android.offline.OfflineRegionError
import org.maplibre.android.offline.OfflineRegionStatus
import org.maplibre.android.offline.OfflineTilePyramidRegionDefinition
import kotlin.math.max

/** Descarga el mapa a lo largo de la ruta, en cuadros pequeños, para verlo sin señal. */
object SinRed {
    private val estilos = listOf(
        "https://tiles.openfreemap.org/styles/liberty",
        "https://tiles.openfreemap.org/styles/dark"
    )
    private var ultima: Ruta? = null

    fun descargar(ctx: Context, ruta: Ruta, avisar: (String) -> Unit) {
        if (ruta === ultima || ruta.pts.size < 2) return
        if (ruta.km > 400) {
            avisar("La ruta es muy larga para guardar el mapa completo.")
            return
        }
        ultima = ruta
        try {
            MapLibre.getInstance(ctx.applicationContext)
            val manager = OfflineManager.getInstance(ctx.applicationContext)
            manager.setOfflineMapboxTileCountLimit(30_000L)
            // Primero se borran los mapas de rutas anteriores.
            manager.listOfflineRegions(object : OfflineManager.ListOfflineRegionsCallback {
                override fun onList(offlineRegions: Array<OfflineRegion>?) {
                    offlineRegions?.forEach {
                        it.delete(object : OfflineRegion.OfflineRegionDeleteCallback {
                            override fun onDelete() {}
                            override fun onError(error: String) {}
                        })
                    }
                    bajar(ctx, manager, cuadros(ruta), avisar)
                }

                override fun onError(error: String) {
                    ultima = null
                }
            })
        } catch (e: Exception) {
            ultima = null
        }
    }

    private fun cuadros(ruta: Ruta): List<LatLngBounds> {
        val cada = max(5000.0, ruta.km * 1000 / 40)
        val out = ArrayList<LatLngBounds>()
        var grupo = ArrayList<LatLon>()
        var largo = 0.0
        ruta.pts.forEachIndexed { i, p ->
            if (grupo.isNotEmpty()) largo += dist(grupo.last(), p)
            grupo.add(p)
            if (largo >= cada || i == ruta.pts.size - 1) {
                val m = 0.008
                out.add(
                    LatLngBounds.from(
                        grupo.maxOf { it.lat } + m, grupo.maxOf { it.lon } + m,
                        grupo.minOf { it.lat } - m, grupo.minOf { it.lon } - m
                    )
                )
                grupo = arrayListOf(p)
                largo = 0.0
            }
        }
        return out
    }

    private fun bajar(ctx: Context, manager: OfflineManager, zonas: List<LatLngBounds>, avisar: (String) -> Unit) {
        val total = zonas.size * estilos.size
        var listas = 0
        var fallo = false
        val densidad = ctx.resources.displayMetrics.density
        for (estilo in estilos) for (zona in zonas) {
            val def = OfflineTilePyramidRegionDefinition(estilo, zona, 10.0, 14.0, densidad)
            manager.createOfflineRegion(def, "ruta".toByteArray(), object : OfflineManager.CreateOfflineRegionCallback {
                override fun onCreate(offlineRegion: OfflineRegion) {
                    var contada = false
                    offlineRegion.setObserver(object : OfflineRegion.OfflineRegionObserver {
                        override fun onStatusChanged(status: OfflineRegionStatus) {
                            if (status.isComplete && !contada) {
                                contada = true
                                listas++
                                offlineRegion.setDownloadState(OfflineRegion.STATE_INACTIVE)
                                if (listas == total) avisar("Mapa de la ruta guardado para usar sin internet.")
                            }
                        }

                        override fun onError(error: OfflineRegionError) {}
                        override fun mapboxTileCountLimitExceeded(limit: Long) {}
                    })
                    offlineRegion.setDownloadState(OfflineRegion.STATE_ACTIVE)
                }

                override fun onError(error: String) {
                    if (!fallo) {
                        fallo = true
                        ultima = null
                        avisar("No pude guardar todo el mapa de la ruta.")
                    }
                }
            })
        }
    }
}
