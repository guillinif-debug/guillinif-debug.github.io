# Ubuntu Med

App web instalable (Android, iPhone y computadora) para estudiar medicina. Se publica en `/ubuntu-med/`.

- `index.html`: toda la app. No lleva los apuntes: cada persona carga su biblioteca una vez por dispositivo, desde su `ubuntu-med.html` o una copia `.json`, y queda en IndexedDB.
- `sw.js`: hace que funcione sin internet. Subir `VERSION` si cambia algo de `fonts/`, `icons/` o `vendor/`.
- `vendor/`: pdf.js 3.11.174 (Apache-2.0) y mammoth 1.6.0 (BSD-2-Clause), para leer PDF y Word.
- `fonts/`: Figtree (OFL-1.1).

**No subir la biblioteca a este repositorio:** es público.

Para probar en la computadora: `python3 -m http.server` en la raíz del repositorio y abrir `http://localhost:8000/ubuntu-med/`.
