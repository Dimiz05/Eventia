# Eventia

[Ver el video de demostración de Eventia en YouTube](https://youtu.be/2wWWPscSrgs)

Aplicación Android para descubrir eventos y lugares, consultar su ubicación, guardar favoritos sin conexión y gestionar inscripciones. El backend REST lo proporciona la asignatura de Programación de Aplicaciones Móviles 1. [Enunciado del proyecto](docs/Proyecto_Final_Eventia.pdf)

## Entorno y dependencias

| Componente | Versión del proyecto o del entorno de verificación |
| --- | --- |
| Android Studio | Compilación `AI-262.10968.63.2622.17032966` |
| JDK de Gradle | JetBrains Runtime `25.0.4.1`, incluido en Android Studio |
| Android SDK | Compilación y destino API 37. Mínimo API 33 (Android 13) |
| Compilación | Gradle Wrapper 9.6.0, Android Gradle Plugin 9.5.2 y KSP 2.3.6 |
| Lenguaje e interfaz | Kotlin 2.2.10, Jetpack Compose BOM 2026.02.01, Material 3 y Navigation Compose 2.9.7 |
| Estado y asincronía | Lifecycle 2.11.1 y Kotlin Coroutines 1.10.2 |
| Red e inyección | Retrofit y conversor Gson 3.0.0, Hilt 2.59.2 |
| Persistencia | Room 2.8.4 y DataStore Preferences 1.2.0 |
| Imágenes y mapas | Coil 3.3.0 y Maps Compose 6.12.0 |

Las versiones se declaran en [libs.versions.toml](gradle/libs.versions.toml). El nivel de lenguaje y bytecode de Java del módulo es 11. [Configuración del módulo](app/build.gradle.kts)

## Configuración y ejecución

1. Abre la raíz del repositorio en Android Studio con **File → Open**.
2. Instala **Android SDK Platform 37** desde **Tools → SDK Manager**. En la configuración de Gradle selecciona el JDK incluido en Android Studio y sincroniza el proyecto.
3. Si vas a probar mapas, configura `MAPS_API_KEY` como se indica abajo. Selecciona un emulador con imagen Google Play o un dispositivo con Google Play Services. Para el resto de funciones basta un dispositivo API 33 o superior.
4. Selecciona la configuración **app** y pulsa **Run**. Desde el acceso puedes crear una cuenta, iniciar sesión o continuar como invitado.

### API de la asignatura

Retrofit tiene configurada la base `https://eventia.jmacboy.dev/api/`. La app usa rutas relativas. Las lecturas de catálogo y lugares son públicas. El detalle de evento puede incluir el estado de inscripción cuando se consulta con sesión. `GET /me`, las inscripciones y la lista del perfil requieren `Authorization: Bearer <token>`. Las fechas ISO-8601 conservan su desplazamiento y se presentan en la zona horaria del dispositivo. [Contrato Retrofit](app/src/main/java/com/example/eventia/api/EventiaApi.kt)

Usa la cuenta de prueba publicada en la plataforma de la asignatura. Introduce sus credenciales en el formulario de la app o en un entorno privado de Postman. Para probar inscripciones y cancelaciones, usa una cuenta de prueba dedicada.

La [colección Postman](docs/postman/Eventia-Dia-1.postman_collection.json) ya incluye la URL base. Ejecuta **Categorías**, **Eventos (catálogo completo)** y **Lugares** para obtener los IDs. Para las solicitudes de cuenta configura `courseEmail` y `coursePassword` en valores locales, ejecuta **Iniciar sesión** y usa el `token` resultante. Configura `attendanceToken` para las solicitudes de inscripción. Mantén los tokens y contraseñas fuera del repositorio y de las exportaciones.

### Google Maps

1. En Google Cloud, habilita **Maps SDK for Android** en un proyecto con facturación activa.
2. Ejecuta `.\gradlew.bat :app:signingReport` en Windows o `./gradlew :app:signingReport` en macOS y Linux. Copia el SHA-1 del certificado de la variante que vas a instalar.
3. Restringe la clave a **Maps SDK for Android** y a **Aplicaciones Android**. Registra el par formado por el ID de aplicación `com.example.eventia` y ese SHA-1. Si cambia la firma, registra el SHA-1 correspondiente.
4. Crea `secrets.properties` en la raíz del repositorio con esta propiedad y sustituye el valor por tu clave. El archivo está excluido de Git.

   ```properties
   MAPS_API_KEY=TU_CLAVE
   ```

5. Recompila e instala la app. Abre **Mapa** con conexión y toca el marcador de un evento con coordenadas válidas para comprobar que aparece su resumen. Si el mapa indica un error de autorización, comprueba la clave, el SDK, el ID y el SHA-1 de la instalación.

## Arquitectura

Eventia tiene un solo módulo Android (`app`) y usa MVVM. El flujo principal es **Compose → ViewModel → interfaz de repositorio → fuente de datos**.

| Capa | Responsabilidad |
| --- | --- |
| [Navegación y pantallas](app/src/main/java/com/example/eventia/ui) | Compose muestra el estado y envía acciones. Navigation Compose conecta Explorar, Mapa, Favoritos y Perfil. Los detalles reciben el ID del evento o lugar. |
| [ViewModels](app/src/main/java/com/example/eventia/ui/screens) | Coordinan acciones con corrutinas y publican estado mediante `StateFlow`. Las pantallas representan carga, contenido, vacío y error según el flujo. |
| [Repositorios](app/src/main/java/com/example/eventia/repositories) | Eligen la fuente de datos y entregan modelos de dominio. El catálogo aplica búsqueda por título y categoría tanto sobre resultados remotos como sobre la copia local. |
| [API y modelos](app/src/main/java/com/example/eventia/api) | Retrofit y Gson convierten el JSON en DTO. Los mapeadores convierten los DTO a [modelos de dominio](app/src/main/java/com/example/eventia/domain/model) antes de que lleguen a presentación. |
| [Datos locales](app/src/main/java/com/example/eventia/data/local) | Room guarda favoritos y la última descarga completa del catálogo. DataStore conserva el token de sesión y la preferencia de tema. |
| [Inyección](app/src/main/java/com/example/eventia/di) | Los módulos Hilt proporcionan las dependencias de red y persistencia y enlazan las interfaces con sus implementaciones. |

Una actualización renueva la copia completa en Room aunque haya filtros activos. Si la red falla, el repositorio puede usar la copia anterior. Explorar conserva los criterios de búsqueda y muestra la antigüedad de los datos.

## Compilación y pruebas

Ejecuta desde la raíz del repositorio.

| Tarea | Windows (PowerShell) | macOS o Linux |
| --- | --- | --- |
| Compilar la app de depuración | `.\gradlew.bat assembleDebug` | `./gradlew assembleDebug` |
| Ejecutar pruebas unitarias | `.\gradlew.bat testDebugUnitTest` | `./gradlew testDebugUnitTest` |
| Ejecutar pruebas instrumentadas | `.\gradlew.bat connectedDebugAndroidTest` | `./gradlew connectedDebugAndroidTest` |

El APK de depuración se genera en `app/build/outputs/apk/debug/`. Las pruebas instrumentadas requieren un dispositivo o emulador conectado. Para el cambio de búsqueda y caché pasaron **22 pruebas unitarias y 18 instrumentadas seleccionadas** en un Pixel 6a emulado. Los flujos de catálogo se comprobaron con respuestas simuladas de la API y Room real. [Pruebas unitarias](app/src/test) · [Pruebas instrumentadas](app/src/androidTest)

### Verificación manual

| Escenario | Evidencia o estado |
| --- | --- |
| Lecturas públicas de categorías, eventos y lugares | Verificación manual del 20/11/2026. La API respondió HTTP 200 y devolvió datos, incluidos casos con imágenes y coordenadas ausentes. |
| Modo avión tras descargar el catálogo y guardar un favorito | Pendiente de ensayo manual en la app. Deben verse la copia del catálogo con su antigüedad y el detalle básico del favorito. |
| Rotación y retorno desde un detalle con filtros activos | Pendiente de ensayo manual. Deben conservarse los filtros y la posición al volver. |
| Inscripción, cancelación y evento sin cupos con la API del curso | Pendiente de ensayo manual con una cuenta dedicada. El caso de falta de cupos requiere un evento apropiado y debe mostrar un aviso si se recibe un conflicto. |
| Marcador y acción **Cómo llegar** | Pendiente de ensayo manual con la clave y firma del dispositivo configuradas. |

## Limitaciones conocidas

- La tarjeta del catálogo muestra el nombre, la fecha, el lugar, la categoría y la imagen. El resumen queda fuera de la tarjeta actual.
- La primera consulta del catálogo necesita conexión para crear la copia local. Sin conexión, los favoritos conservan su información básica. Las fotos dependen de la caché de imágenes de Coil.
- Las inscripciones y cancelaciones requieren sesión y conexión con el backend. Los lugares sin coordenadas válidas pueden mostrar su dirección, pero carecen de indicaciones mediante coordenadas.
- Con `MAPS_API_KEY` vacío, la app compila y la pestaña Mapa muestra un aviso de configuración.

## Entrega

El enunciado pide etiquetar el commit de entrega como `v1.0`, adjuntar la lista de verificaciones manuales y presentar un video de **3 a 4 minutos** que muestre los flujos principales, el uso sin conexión y una inscripción.

La tipografía Crimson Text Regular se distribuye bajo la [SIL Open Font License](app/src/main/assets/licenses/crimson_text_ofl.txt).
