package com.rutamoto

/** Pega aquí los datos de TU proyecto de Firebase (ver README). No son contraseñas. */
object CuentaConfig {
    const val API_KEY = ""
    const val APP_ID = ""
    const val PROJECT_ID = ""
    const val WEB_CLIENT_ID = ""
    val lista get() = listOf(API_KEY, APP_ID, PROJECT_ID, WEB_CLIENT_ID).none { it.isBlank() }
}
