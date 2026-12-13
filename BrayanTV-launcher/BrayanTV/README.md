# Brayan TV (launcher para Android TV)

Inicio estilo Apple TV con vidrio líquido: reloj, reproductor con letra grande
(Spotify / SoundCloud), seis apps, panel de control, reloj grande y fondos propios
(también desde el celular por QR).

## 1. Sacar el APK con GitHub (sin instalar nada)

1. Crea un repositorio nuevo en GitHub (privado está bien) y sube **todo el contenido de esta carpeta**
   (incluida la carpeta oculta `.github`).
2. Entra a la pestaña **Actions**. Si pide habilitarlas, acepta.
3. Elige **Compilar APK** y pulsa **Run workflow** (o simplemente haz un push a `main`).
4. Cuando termine (unos 5 a 10 minutos), abre la ejecución y descarga el archivo **BrayanTV-apk**.
   Dentro está `app-debug.apk`.

Si la compilación falla, abre el paso "Compilar", copia el error y mándamelo.

## 2. Instalarlo en el TV desde tu PC (Windows)

1. TV: Ajustes, Acerca de, toca siete veces "Compilación" y activa la depuración USB / ADB por red.
2. PC (PowerShell), con la IP de tu TV:
```
adb connect 192.168.1.XX:5555
adb install -r app-debug.apk
```
3. Permiso para leer lo que suena en Spotify o SoundCloud (una sola vez):
```
adb shell cmd notification allow_listener com.brayan.launcher/com.brayan.launcher.MediaListener
```

## 3. Dejarlo como inicio

Primero comprueba que abre bien:
```
adb shell am start -n com.brayan.launcher/.MainActivity
```
Luego, oprime Home en el control. Si el TV pregunta qué launcher usar, elige "Brayan TV" y "Siempre".

Si no pregunta, fíjalo por ADB:
```
adb shell cmd package set-home-activity com.brayan.launcher/.MainActivity
```
Y solo si hace falta, desactiva el launcher de fábrica (mira cuál es primero):
```
adb shell cmd package query-activities -a android.intent.action.MAIN -c android.intent.category.HOME
adb shell pm disable-user --user 0 PAQUETE_DEL_LAUNCHER_DE_FABRICA
```
Para deshacerlo: `adb shell pm enable PAQUETE_DEL_LAUNCHER_DE_FABRICA`.

## Notas

- El desenfoque real de fondo no existe en Android viejo; el vidrio es translúcido con brillo y borde.
- La letra viene de LRCLIB por renglón; el tiempo por palabra se calcula.
- Los fondos que subes se guardan dentro de la app. Los del celular llegan por Wi-Fi (misma red).
- Para cambiar el nombre del paquete, edita `applicationId` y `namespace` en `app/build.gradle.kts`.
