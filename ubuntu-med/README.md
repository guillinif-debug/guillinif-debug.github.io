# Ubuntu Med

App web instalable (Android, iPhone y computadora) para estudiar medicina. Se publica en `/ubuntu-med/`.

- `index.html`: toda la app.
- `biblioteca-2.json`: apuntes, preguntas y tarjetas. Se descarga una vez por dispositivo y queda en IndexedDB, así después funciona sin internet.
- `sw.js`: hace que la app abra sin internet. Subir `VERSION` si cambia algo de `fonts/`, `icons/` o `vendor/`.
- `vendor/`: pdf.js 3.11.174 (Apache-2.0) y mammoth 1.6.0 (BSD-2-Clause), para leer PDF y Word.
- `fonts/`: Figtree (OFL-1.1).

## Corregir o ampliar la biblioteca

1. Guardar la biblioteca corregida con un número nuevo, por ejemplo `biblioteca-3.json`, sin cambiar los identificadores de lo que ya existe.
2. Poner ese nombre en la constante `OFICIAL` de `index.html` y borrar el archivo anterior.

Cada dispositivo descarga la versión nueva al abrir la app. El progreso y lo que cada persona editó o agregó se conservan.

El progreso queda solo en cada dispositivo. Para pasarlo a otro: Yo, Cargar contenido, Descargar todo; y ese archivo se carga en la misma pantalla del otro dispositivo.

Para probar en la computadora: `python3 -m http.server` en la raíz del repositorio y abrir `http://localhost:8000/ubuntu-med/`.
