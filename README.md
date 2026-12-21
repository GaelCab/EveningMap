# RutaMoto — GPS para moto

App Android nativa (Kotlin + Compose). Botones grandes para usar con guantes, velocidad grande, guía por voz, rutas de moto (evitar autopistas, peajes y tierra), música (Spotify / YouTube Music) y avisos de las apps que elijas.

## Cómo obtener la APK (sin Android Studio)
1. Crea una cuenta en github.com y un repositorio nuevo (por ejemplo `RutaMoto`).
2. Sube TODO el contenido de esta carpeta, incluida la carpeta oculta `.github`. (En la web: "Add file" > "Upload files" y arrastra las carpetas; si no sube `.github`, créala con "Create new file" escribiendo `.github/workflows/build.yml` y pega su contenido.)
3. Entra a la pestaña **Actions**. El flujo "Build APK" corre solo (tarda unos 5-10 min). Si no, ábrelo y pulsa "Run workflow".
4. Al terminar, ve a **Releases** (columna derecha del repo) y descarga `app-debug.apk`.
5. Instálala en el teléfono (permite "instalar apps desconocidas").

## Grupo, rutas compartidas y peligros (una sola vez)
Estas funciones necesitan una base de datos gratuita de Firebase. Solo una persona del grupo la crea y comparte la dirección:
1. Entra a console.firebase.google.com con tu cuenta de Google > "Crear proyecto" (sin Analytics).
2. Menú "Compilación" > "Realtime Database" > "Crear base de datos" (cualquier región) > modo de prueba.
3. Pestaña "Reglas": pon `{ "rules": { ".read": true, ".write": true } }` y publica.
4. Copia la dirección que aparece arriba de los datos (empieza con https:// y termina en firebaseio.com o firebasedatabase.app).
5. En la app: Ajustes > Grupo y rodada. Cada integrante escribe su nombre, el MISMO código de grupo y esa dirección.
Los reportes de peligro usan la misma dirección: quienes la usen comparten los mismos reportes.
Nota: con esas reglas la base está abierta; quien conozca la dirección puede leer o escribir. No guardes ahí nada privado.

## Primer uso
- Da permiso de ubicación.
- Acepta también el permiso de SMS (para el detector de choque).
- Ajustes > "Dar acceso" para música y avisos (acceso a notificaciones).
- Si el build falla, copia el error de Actions y pégalo en el chat para corregirlo.

## Límites
Sin tráfico en vivo, sin navegación con la pantalla apagada (la pantalla se mantiene encendida), mapas y rutas con servicios públicos gratuitos.
