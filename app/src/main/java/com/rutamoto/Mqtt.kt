package com.rutamoto

import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.IOException
import java.io.OutputStream
import java.net.Socket
import java.net.SocketTimeoutException
import java.util.concurrent.ConcurrentHashMap
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory
import kotlin.concurrent.thread

/** Cliente MQTT mínimo (3.1.1, QoS 0) para usar un servidor público sin cuentas ni librerías. */
class Mqtt(
    private val host: String,
    private val puerto: Int,
    private val tls: Boolean,
    private val alRecibir: (String, ByteArray) -> Unit
) {
    private val filtros: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val candado = Any()
    private var salida: OutputStream? = null
    private var socket: Socket? = null

    @Volatile
    var conectado = false
        private set

    @Volatile
    private var activo = true

    private val hilo = thread(isDaemon = true, name = "mqtt") {
        while (activo) {
            try {
                sesion()
            } catch (e: Exception) {
            }
            cortar()
            if (activo) try {
                Thread.sleep(3000)
            } catch (e: InterruptedException) {
            }
        }
    }

    private fun texto(o: ByteArrayOutputStream, s: String) {
        val b = s.toByteArray(Charsets.UTF_8)
        o.write(b.size shr 8)
        o.write(b.size and 255)
        o.write(b)
    }

    private fun paquete(cabecera: Int, cuerpo: ByteArray) {
        val p = ByteArrayOutputStream()
        p.write(cabecera)
        var n = cuerpo.size
        do {
            var d = n % 128
            n /= 128
            if (n > 0) d = d or 128
            p.write(d)
        } while (n > 0)
        p.write(cuerpo)
        synchronized(candado) {
            val s = salida ?: throw IOException("sin conexión")
            s.write(p.toByteArray())
            s.flush()
        }
    }

    private fun sesion() {
        val s: Socket = if (tls) {
            val x = SSLSocketFactory.getDefault().createSocket(host, puerto) as SSLSocket
            // Verifica que el certificado sea de ese servidor.
            x.sslParameters = x.sslParameters.apply { endpointIdentificationAlgorithm = "HTTPS" }
            x
        } else Socket(host, puerto)
        socket = s
        s.soTimeout = 20000
        val entrada = DataInputStream(s.getInputStream())
        synchronized(candado) { salida = s.getOutputStream() }

        val c = ByteArrayOutputStream()
        texto(c, "MQTT")
        c.write(4)
        c.write(2) // sesión limpia
        c.write(0)
        c.write(60) // keep alive en segundos
        texto(c, "em" + java.util.UUID.randomUUID().toString().replace("-", "").take(20))
        paquete(0x10, c.toByteArray())

        var ultimo = System.currentTimeMillis()
        while (activo) {
            val cab = try {
                entrada.readUnsignedByte()
            } catch (e: SocketTimeoutException) {
                if (System.currentTimeMillis() - ultimo > 70_000) throw IOException("sin respuesta")
                paquete(0xC0, ByteArray(0))
                continue
            }
            var largo = 0
            var mult = 1
            do {
                val d = entrada.readUnsignedByte()
                largo += (d and 127) * mult
                mult *= 128
                if (mult > 128 * 128 * 128) throw IOException("paquete inválido")
            } while (d and 128 != 0)
            if (largo > 65536) throw IOException("paquete demasiado grande")
            val cuerpo = ByteArray(largo)
            entrada.readFully(cuerpo)
            ultimo = System.currentTimeMillis()
            when (cab shr 4) {
                2 -> {
                    if (cuerpo.size < 2 || cuerpo[1].toInt() != 0) throw IOException("conexión rechazada")
                    conectado = true
                    filtros.forEach { enviarSuscripcion(it) }
                }
                3 -> {
                    if (cuerpo.size >= 2) {
                        val n = ((cuerpo[0].toInt() and 255) shl 8) or (cuerpo[1].toInt() and 255)
                        val extra = if ((cab shr 1) and 3 > 0) 2 else 0
                        if (2 + n + extra <= cuerpo.size) {
                            val tema = String(cuerpo, 2, n, Charsets.UTF_8)
                            alRecibir(tema, cuerpo.copyOfRange(2 + n + extra, cuerpo.size))
                        }
                    }
                }
            }
        }
    }

    private fun enviarSuscripcion(f: String) {
        val o = ByteArrayOutputStream()
        o.write(0)
        o.write(1)
        texto(o, f)
        o.write(0)
        paquete(0x82, o.toByteArray())
    }

    fun suscribir(f: String) {
        if (filtros.add(f) && conectado) try {
            enviarSuscripcion(f)
        } catch (e: IOException) {
        }
    }

    fun olvidar(prefijo: String) {
        filtros.filter { it.startsWith(prefijo) }.forEach { f ->
            filtros.remove(f)
            if (conectado) try {
                val o = ByteArrayOutputStream()
                o.write(0)
                o.write(2)
                texto(o, f)
                paquete(0xA2, o.toByteArray())
            } catch (e: IOException) {
            }
        }
    }

    /** Envía un mensaje; con retener=true el servidor lo guarda para quien se conecte después. */
    fun publicar(tema: String, datos: ByteArray, retener: Boolean) {
        var espera = 0
        while (!conectado && espera < 80) {
            Thread.sleep(100)
            espera++
        }
        if (!conectado) throw IOException("sin conexión")
        val o = ByteArrayOutputStream()
        texto(o, tema)
        o.write(datos)
        paquete(if (retener) 0x31 else 0x30, o.toByteArray())
    }

    private fun cortar() {
        conectado = false
        synchronized(candado) { salida = null }
        try {
            socket?.close()
        } catch (e: IOException) {
        }
    }

    fun cerrar() {
        activo = false
        cortar()
        hilo.interrupt()
    }
}
