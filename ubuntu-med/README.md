# Ubuntu Med

App web instalable (Android, iPhone y computadora) para estudiar medicina. Se publica en `/ubuntu-med/`.

- `index.html`: toda la app.
- `biblioteca-10.json`: apuntes, preguntas, tarjetas y el índice de temas de cada materia. Se descarga una vez por dispositivo y queda en IndexedDB, así después funciona sin internet.
- `sw.js`: hace que la app abra sin internet. Subir `VERSION` si cambia algo de `fonts/`, `icons/`, `img/` o `vendor/`.
- `vendor/`: pdf.js 3.11.174 (Apache-2.0) y mammoth 1.6.0 (BSD-2-Clause), para leer PDF y Word.
- `fonts/`: Figtree para la app y Literata para leer los temas (las dos OFL-1.1).
- `img/`: ilustraciones de las láminas.

## Corregir o ampliar la biblioteca

1. Guardar la biblioteca corregida con un número nuevo, por ejemplo `biblioteca-11.json`, sin cambiar los identificadores de lo que ya existe.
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
- Subir también `ubuntu-med-android/pagina.json` al mismo número. Dentro de la app de Android la página lo lee al abrir y al volver a la app: si hay una más nueva, la app ya la bajó y la pantalla se recarga sola (o muestra «Ya está la página nueva», si la persona ya estaba usando la app). Si después de dos intentos sigue igual, pide cerrar la app del todo y abrirla: la app busca la página como mucho cada 30 minutos mientras sigue abierta.
- La lectura se acomoda sola a la pantalla (página 19): bordes finos en el teléfono, la hoja crece hasta 1000 px en pantallas grandes y el texto se corta en unas 47 letras «em».
- Los colores de día y de noche se escriben `var(--d0,color de día) var(--d1,color de noche)`, no `light-dark()`: los visores web anteriores a Chrome 123, como los de muchos Android sin actualizar, no lo entienden. `color-mix()` sí se puede usar con `--c`, `--k`, `--a` o `--ink` como primer color: para esos visores se calcula al abrir.
- Para que la app se sienta fluida: sin `backdrop-filter`, sin animaciones que cambien algo distinto de `transform` u `opacity`, y nada que mida la pantalla en cada paso del deslizamiento.

Para probar en la computadora: `python3 -m http.server` en la raíz del repositorio y abrir `http://localhost:8000/ubuntu-med/`.

### El diseño de las pantallas

Todas las pantallas comparten un diseño de vidrio sobre un fondo con luz propia, y sus reglas cuelgan de `body.int`, que está siempre puesta. Las cinco de la barra (Hoy, Materias, Practicar, Consulta y Yo) llevan además `body.ext`, con el color de su sección y la marca arriba. `adentro()` dice si la pantalla es de adentro y `render()` pone o saca `ext`.

- El vidrio es un degradé (`--vid`, `--vid2`) con un filo claro arriba y oscuro abajo (`--fil`). No usar `backdrop-filter`: en el teléfono traba el deslizamiento.
- Desde la página 16 la capa «HarmonyOS 7», al final del estilo, manda sobre lo anterior: vidrio líquido con un filo de luz suave en las esquinas, esquinas de 24 en tarjetas y 20 en renglones, azul HarmonyOS (`--hm`, `--hmt`) para lo elegido en el menú, los años y las pestañas, barra de abajo flotante y más angosta, y un borde de luz que recorre la tarjeta de progreso dos veces al abrirla. La luz donde se toca la pone un `pointerdown` al final del código, y nunca entra a `#texto`: los subrayados se guardan por posición.
- Los colores salen de la materia: `tonos()` calcula `--v0` (papel de día), `--v1` (brillo), `--v2` (botón con letra blanca), `--v3` (hondo) y `--v4` (fondo de noche). El brillo de noche tiene un tope para que el rojo no quede neón.
- El icono de cada tema lo elige `icoT(nombre, materia)` con la tabla `DIB`: gana la primera expresión que coincide y, si ninguna coincide, usa el icono de la materia. Para un tema nuevo suele alcanzar con lo que hay; si no, sumar una línea a `DIB`.
- Todos los encabezados salen de `cabI(título, detalle, icono)` y las tarjetas de progreso de `tarjP()`; `aro()` dibuja el anillo grande y el chico.
- Un tema se abre con cuatro solapas (`arg.v`): Contenido, Progreso, Favoritos y Recursos. En Contenido, `tarjetas()` pliega cada sección si hay tres o más. Lo plegado sigue en la página y los adornos no agregan letras, porque los subrayados se guardan por posición. Lo que lleve a un lugar del texto tiene que llamar antes a `abreSec()`.
- Cuánto se leyó de cada sección va en `S.me.sec` y las guardadas en `S.me.favsec`, por título de la sección.
- Una foto dentro de un apunte es una línea sola: `![pie](img/carpeta/nombre.webp|ancho|alto)`.
- Las unidades plegadas se guardan en `umed-plg` y el filtro no se guarda.

### Ginecología y Obstetricia: apuntes de Notion

Los 31 temas siguen el orden de los documentos de Notion (18 de Ginecología y 13 de Obstetricia). El primer apunte de cada tema (`n-gine-NN`, `n-obs-NN`) es el documento completo, con sus fotos en `img/gine/`. Después van las fichas (`f-gine-NN`) y los apuntes que ya estaban, sin cambios de texto ni de id. Las fotos con marca de otro sitio llevan la fuente en el pie; no se sumaron las de rótulos ilegibles ni las de pacientes. En una lista, dos espacios antes del guion marcan un punto de segundo nivel y cuatro uno de tercero.

### Infectología: apuntes de Notion

Los 26 temas siguen el orden de la base de Notion «Temas de los finales de Infectología» (de «1. Vacuna y profilaxis» a «Parcial 2° sífilis»). El primer apunte de cada tema (`n-infecto-NN`) es la página completa, con sus fotos en `img/infecto/`. Después van las fichas (`f-infecto-NN`) y los apuntes que ya estaban, sin cambios de texto ni de id; Antibióticos y Guía de tratamientos, que no están en Notion, quedan en «Más apuntes de Infectología». Los diagramas de Notion (mermaid) se pasan a un recuadro «Esquema» con viñetas, y los mapas de texto van en un bloque de ancho fijo (` ``` `). Desde la página 17 las fotos de todos los apuntes llevan marco claro con borde del color de la materia, Desde la página 18 el texto de todos los temas (`.txt`) usa la lectura que pidió Fabián: gris suave, negritas nítidas, subtítulos con línea fina y más aire entre viñetas. Los subtítulos y las viñetas toman `--sub`, que es el color de la materia (`--k`), salvo Infectología (`.txt.m-infecto`), que usa verde. El tamaño base es 16 px y sigue a «Tamaño, letra y hoja».

### Temas en ruta

Un apunte con `"ruta": 2` se lee por capítulos: cada `##` sin texto es un capítulo y cada `###` un subtema. La entrada del tema muestra «Lo esencial» y la lista de capítulos, sin solapas. Un capítulo es una sola hoja con un subtema abierto por vez, un solo color y el mismo formato en todos. No usar tarjetas de colores ni esquemas (`"ruta": 1`): se descartaron. «Lo esencial» es el primer `##` y lleva texto propio. En las preguntas, la línea en negrita que termina en `?` tapa lo que sigue hasta la próxima pregunta. Los ids empiezan con `r-`; el documento original queda entero después, en Recursos.

### Simulacros

La pantalla `simulacros` reúne todos, fuera de las materias: uno por archivo (`source` que empieza con «Simulacro » o «Simulador », con diez preguntas o más), uno por materia y uno mezclado. Se entra desde Hoy y Practicar. Un archivo o una materia con preguntas nuevas aparece sin tocar el código.

- Cada uno tiene hasta 30 preguntas. Hasta 5 son para escribir: salen de las tarjetas de esos mismos simuladores, con el dorso como respuesta modelo. `preg(id)` devuelve una u otra.
- Lo escrito se guarda en `run.ans` y lo corrige la propia persona al terminar (`run.nota`: 1, 0,5 o 0). Lo que no se corrigió no cuenta en el puntaje.
- El resultado se muestra por tema si todo es de una materia, y por materia si es mezclado.

### Página 20: entrada del tema por capítulos
- «Lo esencial», el botón Seguir/Empezar y Capítulos tienen el mismo ancho (hasta 880px) y la tarjeta no deja aire de más abajo.
- Desde 1340px de ancho, Capítulos va en una columna a la derecha (320 a 380px, fija al bajar) y el texto sigue a la izquierda. En celular y tablet queda todo en una columna.
- Recordá subir `ubuntu-med-android/pagina.json` junto con `<meta name="pagina">`. La próxima página es la 21.

### Página 21: movimiento al estilo HarmonyOS 7
- Curva de fricción `cubic-bezier(.2,0,.1,1)` y unos 340 ms (`CU` y `TD` junto a `mueve`). Se respeta «reducir movimiento».
- Lectura por capítulos (`cambiaCap`): al abrir otro subtema del mismo capítulo, la solapa vieja se pliega a la vista (copia `.fantasma`), la nueva se despliega con `clip-path` y las demás se deslizan. El título tocado queda quieto si está a la vista, o sube bajo la barra.
- Al entrar a un capítulo o volver al índice, entrada corta (`entrada()`), sin el salto de antes.
- Temas con solapas sueltas (`secc`): la tarjeta cambia de alto suave al abrir y al cerrar.
- Cambio de pantalla (`entra`): misma curva, 320 ms. La próxima página es la 22.

### Página 22: fondo de lectura más oscuro de noche
- `--papel` de noche pasó a casi negro en las cuatro hojas (sepia #14120f, blanca #101219, verde #0e130f, vidrio #0d1113).
- Las tarjetas de lectura llevan arriba un degradé suave del color de la materia (`--k` al 11%), salvo la hoja vidrio, que ya tiene el suyo. Sin desenfoque, para no trabar el celular.
- La próxima página es la 23.

### Página 23: cambio de pantalla sin corte
- `pasa(f)`: antes de dibujar la pantalla nueva copia `main` en una capa fija (`body>.pasa`), dibuja la nueva y desvanece la copia en 230 ms mientras entra la nueva. Se usa en `go()`, al volver al índice (`rutaV`) y al entrar a un capítulo (`cambiaCap`).
- La próxima página es la 24.

### Página 24: movimiento liviano en temas largos
- Semiología iba fluida porque sus temas son cortos (unos 1.600 caracteres, contra 12.000 en promedio en las demás). En los largos, animar la altura obligaba al celular a recalcular y repintar toda la página en cada cuadro.
- `secc` ya no anima la altura: la solapa que se abre se descubre con `clip-path`, la que se cierra se pliega con una copia (`.fantasma2`) dentro del mismo contenedor, y lo de abajo se desliza con `transform`, solo lo que está a la vista.
- `pasa()` no copia la pantalla si tiene más de 1.400 elementos; ahí solo entra la nueva.
- La próxima página es la 25.

### Página 25: la pantalla nueva crece desde lo que tocaste
- Como en HarmonyOS: al abrir una materia o un tema, un panel con el color de la materia crece desde la tarjeta tocada hasta llenar la pantalla, la de atrás se achica y se apaga, y después el panel se desvanece sobre la pantalla nueva.
- `pasa(f,crecer,lleno)`: cuando `f` dibuja la pantalla entera (`go`, `rutaV`), la pantalla vieja se mueve al fundido en vez de copiarse, así también los temas largos tienen transición. `cambiaCap` sigue copiando, porque actualiza la pantalla que ya está.
- `entra()` espera a que el panel termine (`tarde`).
- La próxima página es la 26.

### Página 26: Ginecología con solapas como Pediatría
- Los 31 temas de Ginecología (`ruta: 2`) dejan de abrirse por capítulos: al armar la biblioteca (`junta()`), a los temas de `gine` se les quita `ruta`, y se leen con una tarjeta por sección que se abre y se cierra, igual que Pediatría. El archivo `biblioteca-10.json` no cambia.
- Pediatría no se tocó.
- La próxima página era la 27.

### Página 27: Ginecología sin capítulos también con datos guardados
- En el celular de Fabián los temas de Ginecología seguían por capítulos: sus datos guardados traen copias de esos temas con `ruta`, y pisaban la biblioteca. Ahora `sinRuta()` corre también en `aplica()`, después de juntar la biblioteca con lo guardado.
- La próxima página es la 28.

### Página 28: cuenta con Google o con correo
- En Yo, «Tu cuenta»: entrar con Google o con correo y contraseña. Sin sesión todo sigue en el dispositivo, como antes.
- Usa el Supabase de Ubuntu Fit (misma cuenta para las dos apps). Tablas `med_progreso` (un JSON por persona: `cambios()` + algunas claves `umed-*`), `med_cuentas` (plan `gratis`/`anual`, `acceso_hasta`, `anios`; hoy nadie tiene fila y no se bloquea nada) y `med_enlaces`.
- Sin supabase-js: `nube` hace los pedidos con `fetch` (Auth y REST), dentro de `index.html`, para que la app de Android lo tenga sin internet y sin APK nuevo.
- Al entrar, lo del dispositivo se junta con lo de la cuenta: gana lo más nuevo, pero lo que está de un solo lado se conserva; las estadísticas se juntan pregunta por pregunta. Cada cambio se sube a los 4 segundos; al volver a la app se trae lo de la cuenta.
- Google en la web: PKCE (vuelve con `?code=`). En la app de Android, Google no deja entrar en el visor web: la app abre Chrome con `?enlace=CÓDIGO`, ahí se entra con Google y se confirma con un código de 4 letras que muestran las dos; la función `med-enlace` guarda el hash del código y la app lo canjea por un enlace mágico de un solo uso (10 minutos).
- El script del principio (`__umedVuelta`) guarda lo que trae la dirección al volver de Google o del correo y la limpia antes de que la página la lea.
- La próxima página es la 29.

### Página 29: tarjetas más limpias, estilo HarmonyOS 7
- Dentro de cada solapa, las listas donde cada renglón es «Dato: explicación» (o «**Dato:** explicación») se leen como tarjetitas: ícono en un cuadrito del color de la sección, el dato en negrita y la explicación debajo (`miniT()`, al final de `tarjetas()`, solo fuera del modo capítulos). Las listas que no siguen ese patrón quedan como estaban.
- El porcentaje y la barra de cada solapa toman el color de su ícono (`--h`), no un rosa fijo; la barra es fina y se esconde con la solapa abierta.
- El título de arriba entra en dos renglones más chicos, en vez de cortarse.
- El contenido no cambió, tampoco el de Pediatría.
- La próxima página es la 30.
