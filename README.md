# Evening Map — GPS para moto

App Android nativa (Kotlin + Compose). Botones grandes para usar con guantes, velocidad grande, guía por voz, rutas de moto (evitar autopistas, peajes y tierra), música (Spotify / YouTube Music) y avisos de las apps que elijas.

## Cómo obtener la APK (sin Android Studio)
1. Crea una cuenta en github.com y un repositorio nuevo (por ejemplo `EveningMap`).
2. Sube TODO el contenido de esta carpeta, incluida la carpeta oculta `.github`. (En la web: "Add file" > "Upload files" y arrastra las carpetas; si no sube `.github`, créala con "Create new file" escribiendo `.github/workflows/build.yml` y pega su contenido.)
3. Entra a la pestaña **Actions**. El flujo "Build APK" corre solo (tarda unos 5-10 min). Si no, ábrelo y pulsa "Run workflow".
4. Al terminar, ve a **Releases** (columna derecha del repo) y descarga `app-debug.apk`.
5. Instálala en el teléfono (permite "instalar apps desconocidas").

## Rodada y peligros
No hay que instalar ni crear nada. Ajustes > Rodada > "Crear rodada nueva" > "Invitar". Los demás escriben su nombre y el código.
Usa el servidor público gratuito broker.emqx.io. Las ubicaciones y rutas van cifradas con el código; los reportes de peligro son públicos.
Al ser un servicio gratuito de terceros, puede fallar o borrar datos sin aviso.

## Actualizar desde la versión RutaMoto
1. Sube todos los archivos de este proyecto encima de los del mismo repositorio (incluye `app/evening.keystore`).
2. Desinstala la app vieja "RutaMoto" e instala la nueva. Las siguientes versiones ya se instalan encima sin desinstalar.
Deja el repositorio en privado: incluye la llave de firma de pruebas.

## Primer uso
- Da permiso de ubicación.
- Acepta también el permiso de SMS (para el detector de choque).
- Ajustes > "Dar acceso" para música y avisos (acceso a notificaciones).
- Si el build falla, copia el error de Actions y pégalo en el chat para corregirlo.

## Límites
Sin tráfico en vivo, sin navegación con la pantalla apagada (la pantalla se mantiene encendida), mapas y rutas con servicios públicos gratuitos.

Mapas: OpenFreeMap / OpenStreetMap (MapLibre). Satélite: Esri.

## Negocios del DENUE (INEGI)
La búsqueda y los cercanos (gasolina, taller, comida…) también consultan el
DENUE del INEGI: millones de negocios registrados en México con dirección y
teléfono. Los resultados de esa fuente dicen "DENUE" en el detalle.

Necesita un token gratuito y personal:
1. Entra a https://www.inegi.org.mx/servicios/api_denue.html y regístrate con tu correo.
2. El INEGI te da tu token. No lo compartas en chats ni lo subas a un repo público.
3. Ponlo de una de estas dos formas:
   - Directa: pégalo en `app/src/main/java/com/rutamoto/Denue.kt`, en la constante
     `DENUE_TOKEN` (solo si el repo es privado; si es público, cualquiera lo vería).
   - Con secreto: en GitHub, repo > Settings > Secrets and variables > Actions >
     New repository secret, nombre `DENUE_TOKEN`. Además hay que editar
     `.github/workflows/build.yml` en la web de GitHub y agregar al paso "Compilar":
     `env:` con `DENUE_TOKEN: ${{ secrets.DENUE_TOKEN }}`.
4. Vuelve a compilar la APK. Sin token, la app funciona igual que antes, solo con
   OpenStreetMap; DENUE se salta en silencio.

Ojo: el DENUE es un directorio, no tiempo real: un negocio cerrado puede seguir
apareciendo y no trae horarios ni reseñas. La consulta cubre 5 km alrededor de ti.


## Rediseño visual — Glass 3D / Electric Blue

- Se reemplazó la paleta nocturna azul marino por negro azulado con iluminación azul eléctrico y violeta.
- El modo claro usa porcelana fría, lavanda y tinta oscura.
- Se reforzaron los modificadores compartidos `vidrio`, `funda` y `bloque` con biseles, reflejos y sombras ambientales para extender el acabado a paneles, tarjetas, chips y controles existentes.
- Se actualizaron los colores base del mapa nocturno y el contorno de ruta para mantener coherencia con la nueva paleta.
- La lógica de navegación y los flujos funcionales no se modificaron intencionalmente.

Nota: el entorno de edición no dispone de Gradle/Android SDK para ejecutar una compilación APK; validar en Android Studio antes de distribuir.

## Ev, asistente de voz y chat
1. Crea una clave de Gemini en https://aistudio.google.com/apikey (el modelo usado es `gemini-4-live`; puede tener costo, revisa la facturación).
2. Tráfico (opcional): crea una clave en https://developer.tomtom.com con acceso a Traffic API.
3. En la app toca a Ev > Claves, pega ambas y Guarda. No van en el repositorio ni en la APK.
4. Toca "Hablar" y concede el micrófono.

Lugares: OpenStreetMap y DENUE. Accidentes: reportes de la comunidad y TomTom. La duración de las rutas no incluye tráfico en vivo.
El micrófono se cierra al salir de la app. La clave se guarda sin cifrar en el teléfono y Android puede incluirla en su respaldo.

## Cuenta de Google y respaldo
1. En https://console.firebase.google.com crea un proyecto y agrega una app Android con paquete `com.eveningmap`.
2. Firma: si tu repositorio no tiene `app/evening.keystore`, súbelo. La SHA-1 aparece en el resumen de cada ejecución de Actions. Agrégala en Firebase > Configuración del proyecto > tu app.
3. Authentication > Método de acceso > habilita Google.
4. Firestore Database > Crear base de datos. En Reglas pega y publica:

```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{uid}/{todo=**} {
      allow read, write: if request.auth != null && request.auth.uid == uid;
    }
  }
}
```

5. Descarga `google-services.json` (después de los pasos 2 y 3) y copia a `CuentaConfig.kt`: API_KEY = `current_key`; APP_ID = `mobilesdk_app_id`; PROJECT_ID = `project_id`; WEB_CLIENT_ID = el `client_id` que tiene `client_type: 3`.

Se respaldan recorridos, favoritos, rutas guardadas, motos, rendimiento y tanque. El respaldo es manual (Ajustes > Cuenta).
