# Ubuntu Med

App web instalable (Android, iPhone y computadora) para estudiar medicina. Se publica en `/ubuntu-med/`.

- `index.html`: toda la app.
- `biblioteca-5.json`: apuntes, preguntas, tarjetas y el índice de temas de cada materia. Se descarga una vez por dispositivo y queda en IndexedDB, así después funciona sin internet.
- `sw.js`: hace que la app abra sin internet. Subir `VERSION` si cambia algo de `fonts/`, `icons/`, `img/` o `vendor/`.
- `vendor/`: pdf.js 3.11.174 (Apache-2.0) y mammoth 1.6.0 (BSD-2-Clause), para leer PDF y Word.
- `fonts/`: Figtree para la app y Literata para leer los temas (las dos OFL-1.1).
- `img/`: ilustraciones de las láminas.

## Corregir o ampliar la biblioteca

1. Guardar la biblioteca corregida con un número nuevo, por ejemplo `biblioteca-6.json`, sin cambiar los identificadores de lo que ya existe.
2. Poner ese nombre en la constante `OFICIAL` de `index.html` y borrar el archivo anterior.

Cada dispositivo descarga la versión nueva al abrir la app. El progreso y lo que cada persona editó o agregó se conservan.

El progreso queda solo en cada dispositivo. Para pasarlo a otro: Yo, Cargar contenido, Descargar todo; y ese archivo se carga en la misma pantalla del otro dispositivo.

## Cómo se ordenan los temas

`temario` dice qué va en cada tema, materia por materia:

```
"infecto": {
  "u": [["Cuadros graves", [["Meningitis y encefalitis", [apuntes], [bancos], [preguntas], [tarjetas], [láminas]], …]], …],
  "r": [exámenes y resúmenes], "x": [portadas e índices], "rq": [preguntas sueltas], "rc": [tarjetas sueltas]
}
```

- Todo va por identificador, salvo el nombre de la unidad y del tema. El primer apunte de la lista es el que se abre; los demás aparecen en «Cambiar».
- Un tema cuenta como estudiado cuando se marcó cualquiera de sus apuntes.
- Lo que no está en `temario` no se pierde: un apunte nuevo aparece en «Lo que agregaste», y una pregunta o tarjeta se ubica por su tema o queda en las listas completas.

### Fichas

Una ficha es un apunte con `"ficha": 1` puesto primero en su tema. Se arma con los apuntes de ese tema, siempre en el mismo orden: Lo esencial, Qué es y por qué pasa, Cómo se presenta, Cómo se diagnostica, Cómo se trata y Errores típicos de examen. Los temas que no son una enfermedad tienen su propio orden, pero empiezan y terminan igual.

- El tema abre siempre en la ficha. Practicar, los temas enlazados y «Tus apuntes originales» van al final, y cada apunte tiene un botón para volver a la ficha.
- Si dos apuntes dicen cosas distintas o falta una parte, se señala y no se completa. Los recuadros se reconocen por su título: `> ### Tus apuntes no coinciden`, `> ### Falta en tus apuntes` y `> ### Dato para revisar`.
- `fu` guarda lo consultado fuera de los apuntes para «Dato para revisar»: `[[nombre, dirección], …]`.
- `enlaces` junta el mismo tema en varias materias: `[["infecto|Tuberculosis", "farmab|Antituberculosos"], …]`. Cada uno muestra los demás en «También en».

`previa` dice en qué línea de cada apunte empieza el contenido. Lo anterior (portada, índice, cómo estudiarlo) se muestra plegado al final, pero sigue primero en el HTML: los subrayados se guardan por posición en el texto. Si alguien edita ese apunte en su dispositivo, el corte deja de aplicarse.

## Cambiar `index.html`

- `<meta name="pagina">` es el número de la página. La app de Android no reemplaza su página por una publicada con un número menor: subirlo en cada cambio de diseño o de funciones.
- Los colores de día y de noche se escriben `var(--d0,color de día) var(--d1,color de noche)`, no `light-dark()`: los visores web anteriores a Chrome 123, como los de muchos Android sin actualizar, no lo entienden. `color-mix()` sí se puede usar con `--c`, `--k`, `--a` o `--ink` como primer color: para esos visores se calcula al abrir.
- Para que la app se sienta fluida: sin `backdrop-filter`, sin animaciones que cambien algo distinto de `transform` u `opacity`, y nada que mida la pantalla en cada paso del deslizamiento.

Para probar en la computadora: `python3 -m http.server` en la raíz del repositorio y abrir `http://localhost:8000/ubuntu-med/`.
