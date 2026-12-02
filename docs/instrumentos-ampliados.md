# Catálogo ampliado — B-Tuner 1.88.0

Se añaden 41 instrumentos al catálogo: 60 instrumentos más el modo cromático. Los índices de las 20 entradas anteriores y sus perfiles existentes permanecen estables. Las afinaciones propias y los favoritos conservan sus identificadores.

## Instrumentos incorporados

| Grupo | Instrumentos | Tratamiento |
|---|---|---|
| México | Vihuela mexicana, guitarrón mexicano, jarana jarocha, jarana huasteca, quinta huapanguera, leona jarocha | Registros reentrantes; órdenes simples, dobles y mixtos; referencias regionales editables. |
| Latinoamérica | Tres cubano, cuatro puertorriqueño, tiple colombiano, bandola llanera, cavaquinho, ronroco | Cada cuerda del orden tiene su objetivo. El tiple usa cuatro órdenes triples, con sus bordones centrales. El cuatro conserva los dos órdenes graves octavados. |
| Mandolinas | Mandola, mandolina octavada, mandocello | Cuatro pares al unísono y registros propios, sin confundirlos con la mandolina soprano. |
| Otras cuerdas | Bouzouki, laúd, oud, balalaika, dulcémele de montaña, salterio | Bouzouki irlandés y griego; laúd español y renacentista; oud árabe y turco; órdenes mixtos y melodías dobladas. |
| Asia | Sitar, shamisen, koto, guzheng, erhu | Sitar de siete cuerdas principales; tres temples de shamisen; koto de 13 cuerdas; guzheng de 21; erhu con cuerdas interior y exterior. |
| Percusión | Timbales orquestales, congas, bongós, timbales latinos, tabla | Panel de parches/tambores, selección manual, detección y referencias de oído. No se reutiliza el set de batería ni se muestran clavijas. |
| Vientos | Flauta traversa, clarinete, saxofón, trompeta, trombón, corno, bombardino, tuba | Notas largas y registros cromáticos de práctica; separación de tono real y nota escrita. |
| Steel | Lap steel, pedal steel | Cuerdas abiertas, perfiles C6/Open G/Open E y E9/C6; planos de cuerdas con referencia individual. |

En **Guitarra** se agregan 8 cuerdas, Drop E de 8 cuerdas, barítona en Si/La y tenor en quintas/Chicago. En **Arpa** se agregan registros de 22, 34, 36 y 47 cuerdas; las posiciones naturales o bemoles de los pedales se indican en el perfil. Se mantienen los perfiles de 26 cuerdas.

## Uso e interfaz

- **Cambiar → Instrumento** ofrece búsqueda sin distinguir acentos y agrupa cuerdas, cítaras/steel, percusión, vientos y teclados. Los encabezados no son seleccionables.
- **Cambiar → Guía de este instrumento** explica la distribución y los límites de cada familia. Las notas incluyen octava científica: C4/Do4 es el Do central.
- **Afinación → Crear/Editar** permite guardar varios temples con nombre. Se editan cuerdas individuales, incluyendo órdenes triples o mixtos. **Trasponer** mueve todas las notas ±1 semitono o ±1 octava sin alterar intervalos; rechaza por completo los cambios que salgan de A0–C8.
- La vista principal, Pitch Black y Afinar de oído comparten los mismos objetivos y orden físico. La selección zurda refleja las posiciones, no altera el arreglo de notas.
- Los clavijeros con más de ocho cuerdas tienen desplazamiento interno para no desplazar el afinador entero. Arpas/cítaras disponen de un plano desplazable con objetivos de tamaño legible.
- Pitch Black conserva el anillo exclusivo de guitarra. Cítaras y steel usan un plano vertical; erhu, shamisen y sitar tienen esquemas diferenciados. Percusión y vientos usan paneles dedicados.
- En Pitch Black, el selector **Instrumento** permite abrir también **Afinación** y la guía del instrumento. Al cambiar de perfil se libera el objetivo manual anterior.
- Afinar de oído permite seleccionar cada objetivo, repetirlo o recorrerlos con pausa ajustable. Los nombres de controles son **Repetir nota** y **Recorrer notas**, también válidos para vientos y percusión.
- Colores, luces, sellos, accesibilidad y modos claro/oscuro usan el tema activo. Se incluyen textos nuevos en ES-MX, EN-GB, japonés y ruso.

## Vientos: evitar confundir nota escrita y sonido

El valor grande y los Hz representan siempre el **tono real**. Cada objetivo de viento incluye la nota **escrita**. Ejemplo: Do4 escrito en saxofón alto en Mi♭ suena Mi♭3 (la app puede escribir su equivalente Re♯3), 155.56 Hz con La4=440 Hz.

| Perfil | Nota escrita menos tono real, en semitonos |
|---|---:|
| Clarinete Si♭ / La / Mi♭ | +2 / +3 / −3 |
| Saxofón soprano / alto / tenor / barítono | +2 / +9 / +14 / +21 |
| Trompeta Si♭ / Do | +2 / 0 |
| Corno en Fa | +7 |
| Bombardino en clave de sol Si♭ / clave de fa | +14 / 0 |
| Flauta, trombón, tuba | 0 |

La transposición se guarda también en los perfiles personalizados de viento. Los perfiles cromáticos son **registros de práctica**, no una declaración de la tesitura completa de todo modelo. El detector de micrófono no fuerza correcciones de octava hacia una cuerda en los paneles de viento o percusión.

## Alcance musical y límites

Las notas de percusión son puntos de partida editables. El fabricante, tamaño de parche, tensión y golpe condicionan el sonido: la app no determina una altura obligatoria, evalúa calidad de compra ni modela todos los modos inarmónicos de un parche. En tabla, el bayan cambia de altura durante la ejecución; la tónica del dayan depende de la pieza.

Sitar: solo las siete cuerdas principales de la plantilla; no se incluyen cuerdas simpáticas ni un sistema de shrutis. Salterio: plantilla diatónica de arco de 22 cuerdas, no todos los salterios existentes. Oud y pedal steel: referencia de temperamento igual, sin maqamat microtonales, copedents ni compensaciones individuales. Koto, shamisen, jaranas y leona requieren comprobar el temple y las octavas del instrumento real. La guía lo indica antes de tomar la referencia como un estándar.

La selección acústica/eléctrica describe la variante; el micrófono sigue captando sonido. Los instrumentos eléctricos necesitan sonar por un altavoz o una entrada de audio compatible del dispositivo. La app no añade acceso USB/MIDI ni permisos nuevos.

## Fuentes musicales consultadas

- [D’Addario EJ96, tabla de notas del cuatro puertorriqueño](https://www.daddario.com/products/ej96-cuatro-puerto-rico-strings): B2/B3 y E3/E4 en los órdenes graves; tres pares agudos al unísono.
- [La Bella TPC](https://www.labella.com/product/tpc-tiple-colombiano/): D4–D3–D4, G4–G3–G4, B4–B3–B4 y E4–E4–E4.
- [Aquila, catálogo sudamericano](https://aquilacorde.com/en/south-american-instruments-product-catalog/): ronroco argentino y boliviano; se mantienen sus octavas y encordados distintos.
- [Jaranas Huastecas, fabricante](https://www.jaranashuastecas.com/pages/preguntas-frecuentes-faqs): Sol–Si–Re–Fa♯–La.
- [Ignacio Bastida Sandoval, taller de afinaciones](https://recursosfandanguerosenglish.wordpress.com/wp-content/uploads/2020/08/descripcion-de-las-afinaciones-tradicionales.pdf): nombres y relaciones de Por cuatro y Por menor antiguo. Las octavas de la plantilla son editables.
- [Smithsonian Folkways, notas del disco SFW40512](https://folkways-media.si.edu/docs/folkways/artwork/SFW40512.pdf): contexto de jarana huasteca y huapanguera y sus órdenes.
- [Tuna de la Universitat Politècnica de València](https://tuna.upv.es/webantigua/instrum/laud/): distinción del laúd español y su afinación de conjunto una octava por debajo de la bandurria.
- [William Sethares, Alternate Tuning Guide](https://sethares.engr.wisc.edu/alternatetunings/alltunings.pdf): intervalos y familias de afinaciones instrumentales. Las adaptaciones para guitarra del documento no se copian como si fueran el instrumento original.
- [Guzheng Alive](https://guzhengalive.com/guzheng-tuning) y [Western Kentucky University, tabla de 21 cuerdas](https://orgs.wku.edu/cmc/documents/guzheng-tuning.pdf): pentatónica en Re, distribución de cuerdas y puentes.
- [Craig Sapp, documentación de koto](https://koto.sapp.org/kotospec/): trece cuerdas y templates de chōshi; [Bachido](https://community.bachido.com/t/lets-talk-tuning/4652): relaciones entre hon chōshi, ni agari y san sagari.
- [Latin Percussion, preguntas frecuentes](https://www.lpmusic.com/faq/): la afinación de congas y bongós depende de preferencias y del instrumento.
- [Yamaha, transposición del saxofón](https://www.yamaha.com/en/musical_instrument_guide/saxophone/play/play003.html): diferencia entre partitura y altura real.

## Validación

Se verifican límites A0–C8, cobertura de cuerdas/órdenes, índices persistentes, frecuencias y transposiciones de viento, integridad de transposición del editor y recuperación de afinaciones antiguas. Una prueba Android aislada recorre todos los perfiles y comprueba las vistas principal/Pitch Black, sonido de referencia, modo zurdo y editores representativos.

Esta validación comprueba datos, interfaz y funcionamiento del software; no equivale a una medición acústica con un ejemplar físico de cada instrumento.

Resultado de la entrega: 50 pruebas unitarias aprobadas. En Samsung SM-A165M se recorrieron las 61 entradas y los 166 perfiles de catálogo, además de ocho instrumentos representativos en las tres vistas de Pitch Black, referencias de oído, modos zurdo/claro y los editores de órdenes triples y vientos. La RG DS se compila con las mismas fuentes y su disposición de doble pantalla; no estaba conectada para una prueba física de esta entrega.
