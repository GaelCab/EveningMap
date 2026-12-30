package com.rutamoto

/** Datos del proyecto de Firebase de EveningMap. No son contraseñas. */
object CuentaConfig {
    const val API_KEY = "AIzaSyCF4dM0EFZXhbvDz42ibPrNnrk5TIztlM4"
    const val APP_ID = "1:745132197656:android:73d83195ebb0620311c06d"
    const val PROJECT_ID = "eveningmap"
    const val WEB_CLIENT_ID = "745132197656-u9jca6uiqplusjqtrgj997tt9236qbi8.apps.googleusercontent.com"
    val lista get() = listOf(API_KEY, APP_ID, PROJECT_ID, WEB_CLIENT_ID).none { it.isBlank() }
}
