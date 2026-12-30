# Correcciones de búsqueda y teclado

Cambios aplicados:

- Se eliminó el desenfoque aplicado directamente a `MapaView` (MapLibre/AndroidView), ya que puede provocar artefactos de renderizado y superficies negras en algunos dispositivos.
- Se conservó el acabado visual mediante una capa translúcida sobre el mapa cuando hay paneles o sugerencias abiertas.
- Se añadió `imePadding()` al contenedor principal de la interfaz para respetar el espacio ocupado por el teclado.
- El autocompletado ahora inicia en paralelo la consulta online y el geocodificador de Android. Si la búsqueda online no devuelve resultados, puede utilizar la respuesta del teléfono sin iniciar una segunda consulta después.

No se modificaron las claves, credenciales ni la configuración de cuenta del proyecto.

## Segunda ronda

- Las sugerencias juntan Photon y el geocodificador del teléfono.
- Se descartan resultados a más de 150 km si hay suficientes coincidencias en la región.
- Con el teclado abierto (vertical) se ocultan los controles inferiores (posible causa de la mancha negra; sin verificar en dispositivo).

## Cuenta

- Al entrar con Google se sincroniza; después respalda solo al salir de la app.
- El nombre se puede editar en Ajustes > Cuenta, se respalda y Ev lo usa.
- Falta llenar CuentaConfig.kt (ver README).
