# Ubuntu Med para Android

`ubuntu-med.apk` es la app lista para instalar (Android 8 en adelante). Muestra la misma página que se publica en `/ubuntu-med/`, con sus archivos y la biblioteca adentro: abre sin internet desde la primera vez.

- `src/`: la app (`Principal.java`) y sus actualizaciones (`Actualizador.java`). Es un visor web con lo que a la página le falta en Android: elegir y guardar archivos, copiar, botón Atrás y enlaces que abren afuera.
- `puente.js`: se agrega a la página solo dentro de la app.
- `compilar.py`: arma y firma el APK. Pide la llave de firma, que **no va en este repositorio**.

## Actualizaciones

La app baja sola la página nueva y la usa la próxima vez que se abre, así que corregir la biblioteca no necesita otro APK. Hace falta uno nuevo si cambia algo de `src/` o `puente.js`, o si se modifica un archivo de `ubuntu-med/` (letras, íconos, imágenes, lectores) sin cambiarle el nombre.

Para sacar una versión nueva:

1. Agregarla al principio de `version.json`, con `numero` uno más que la anterior y qué trae.
2. Ejecutar `CLAVE=... python3 -I compilar.py --llave ubuntu-med.p12 --salida ubuntu-med.apk`. Toma de `version.json` el número y la versión.
3. Publicar los dos archivos juntos.

La app lee `version.json` al abrirse. Si hay un número mayor que el suyo, baja un mensaje al abrir (`msj()` en la página), lo anuncia en Hoy, pone un punto en «Yo» y, desde la 1.2, la baja y la instala sin salir de la app (`Actualizador.java`):

- Con wifi la baja sola. Con datos móviles espera a que se toque el botón.
- Antes de ofrecerla comprueba que sea Ubuntu Med, con un número mayor y la misma firma.
- La primera vez, Android pide permitir que Ubuntu Med instale apps. Desde Android 12 no hace falta confirmar cada versión, salvo que el teléfono pregunte igual.
- Android cierra la app para instalarla y hay que abrirla de nuevo. Si algo falla, dice por qué y deja la descarga con el navegador.

La página web también lee `version.json` y muestra una sola vez qué trajo la última versión.

El APK tiene que estar firmado con la misma llave de siempre. Si no, Android no lo acepta como actualización.
