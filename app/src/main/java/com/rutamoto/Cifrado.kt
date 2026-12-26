package com.rutamoto

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** El código del grupo genera el nombre del canal y la llave: sin el código no se puede leer nada. */
class Cifrado(codigo: String) {
    private val limpio = codigo.uppercase().filter { it.isLetterOrDigit() }
    private val azar = SecureRandom()
    private val llave = SecretKeySpec(
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(PBEKeySpec(limpio.toCharArray(), "eveningmap-v1".toByteArray(), 20000, 128))
            .encoded,
        "AES"
    )
    val canal: String = MessageDigest.getInstance("SHA-256").digest("canal:$limpio".toByteArray())
        .take(12).joinToString("") { "%02x".format(it) }

    fun cerrar(texto: String): ByteArray {
        val iv = ByteArray(12).also { azar.nextBytes(it) }
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, llave, GCMParameterSpec(128, iv))
        return iv + c.doFinal(texto.toByteArray())
    }

    fun abrir(datos: ByteArray): String? = try {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, llave, GCMParameterSpec(128, datos.copyOfRange(0, 12)))
        String(c.doFinal(datos, 12, datos.size - 12))
    } catch (e: Exception) {
        null
    }

    companion object {
        /** Código de 8 caracteres sin letras confusas. */
        fun nuevoCodigo(): String {
            val letras = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
            val r = SecureRandom()
            return (1..8).map { letras[r.nextInt(letras.length)] }.joinToString("")
        }
    }
}
