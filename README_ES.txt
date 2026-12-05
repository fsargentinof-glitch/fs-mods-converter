FS MODS CONVERTER — PROYECTO ANDROID (PROTOTIPO 0.1)

Idioma: Español
Conversiones previstas:
- Farming Simulator 22 -> Farming Simulator 19
- Farming Simulator 19 -> Farming Simulator 20

ESTADO REAL DE ESTA VERSION
Esta es una primera base de la aplicación. Permite:
- Elegir un archivo ZIP desde Android.
- Leer el contenido del ZIP sin alterar el original.
- Contar XML y DDS.
- Comprobar si los XML están bien formados.
- Leer descVersion de modDesc.xml.
- Crear una copia ZIP con un informe de análisis.

IMPORTANTE
Todavía NO convierte automáticamente un mod entre versiones del juego. La compatibilidad requiere adaptar individualmente los esquemas XML, especializaciones, atributos, scripts Lua, materiales, I3D, físicas, ruedas, luces y otros componentes. Cambiar solo descVersion no convierte un mod y puede dejarlo inutilizable. Tampoco se convierte DDS a PNG en esta versión.

COMO GENERAR EL APK
1. Instalar Android Studio en una computadora.
2. Abrir la carpeta FS_MODS_CONVERTER_Android.
3. Esperar a que Gradle sincronice el proyecto.
4. En Android Studio: Build > Build Bundle(s) / APK(s) > Build APK(s).
5. Android Studio generará el APK en app/build/outputs/apk/debug/.

Requiere Android SDK 35 y Android Gradle Plugin 8.7.3.
Este entorno de creación no incluye Android SDK/Gradle, por eso aquí se entrega el proyecto fuente y no un APK ya compilado.
