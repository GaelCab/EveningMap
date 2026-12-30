# Correcciones de búsqueda y teclado

Cambios aplicados:

- Se eliminó el desenfoque aplicado directamente a `MapaView` (MapLibre/AndroidView), ya que puede provocar artefactos de renderizado y superficies negras en algunos dispositivos.
- Se conservó el acabado visual mediante una capa translúcida sobre el mapa cuando hay paneles o sugerencias abiertas.
- Se añadió `imePadding()` al contenedor principal de la interfaz para respetar el espacio ocupado por el teclado.
- El autocompletado ahora inicia en paralelo la consulta online y el geocodificador de Android. Si la búsqueda online no devuelve resultados, puede utilizar la respuesta del teléfono sin iniciar una segunda consulta después.

No se modificaron las claves, credenciales ni la configuración de cuenta del proyecto.
