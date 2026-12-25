# Guia de Instalacion

1. Verificar JAVA_HOME y adb.
2. Ejecutar: .\gradlew.bat assembleDebug --no-configuration-cache
3. Instalar: adb install -r .\app\build\outputs\apk\debug\app-debug.apk
