# B-Tuner

Afinador Android en español para 60 instrumentos y modo cromático. Procesa el micrófono en el dispositivo. La referencia inicial es La4 = 440 Hz y puede ajustarse entre 415 y 466 Hz.

## Instalar o compilar

Descarga [B-Tuner-release.apk](apk/B-Tuner-release.apk) para instalar la versión firmada en un dispositivo con Android 6.0 o posterior. La interfaz distribuye el medidor y el clavijero en dos columnas cuando caben en la ventana y vuelve a una columna con menos espacio o texto grande. Los tonos de referencia también funcionan en dispositivos sin micrófono.

La huella SHA-256 del certificado de publicación de BeatNiz es `9D:F3:2D:AD:FA:E2:C3:21:CA:BF:23:DB:21:53:E2:A2:D3:E6:38:50:6C:E4:39:AB:28:3C:46:5E:50:42:DE:8A`. El [APK de desarrollo](apk/B-Tuner-debug.apk) utiliza otra firma.

Para compilar desde el código, abre la carpeta del proyecto en Android Studio o usa JDK 17 o posterior, Android SDK 36 y el Gradle Wrapper incluido. Configura `ANDROID_HOME` o la ruta `sdk.dir` en `local.properties`. En Windows ejecuta:

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

La compilación genera `app/build/outputs/apk/debug/app-debug.apk`. En macOS y Linux usa `./gradlew`.

Para generar otra versión de publicación en el equipo de firma de Windows, ejecuta `.\scripts\compilar-release.ps1`. El resultado queda en `app/build/outputs/apk/release/app-release.apk`. El script lee el almacén PKCS12 y la contraseña protegida por Windows desde `%LOCALAPPDATA%\BeatNiz\B-Tuner\signing`. Para compilar en otro equipo, recupera la clave y su contraseña desde una copia segura y configura las variables `BTUNER_KEYSTORE` y `BTUNER_STORE_PASSWORD` antes de ejecutar `gradlew assembleRelease`. El alias de firma es `b-tuner`.

### Ediciones firmadas

Para compilar y actualizar las dos APK vigentes (Completa y RG DS), ejecutar `scripts/compilar-ediciones.ps1` con `JAVA_HOME` y `ANDROID_HOME` configurados. Conserva cada resultado antes de cambiar de edición, verifica su identificador, versión y certificado de firma, y después publica en `../APK's/B-Tuner` (o en `-Destination`). Solo retira las APK antiguas de B-Tuner de cada carpeta después de verificar ambas copias nuevas. También actualiza `apk/B-Tuner-release.apk`.

En RG DS, Pitch Black también aprovecha las dos pantallas: cromática o aguja arriba, con lectura, botones de notas ampliados o instrumento táctil abajo según la vista. Los deslizamientos se realizan en la pantalla inferior. Seleccionar una cuerda, tecla o tambor actualiza el objetivo superior; al volver se restaura el afinador del tema. Ambas pantallas permanecen encendidas durante la escucha o la reproducción. Sin pantalla secundaria, se conserva la distribución habitual.

El parámetro `-Edition` de `scripts/compilar-release.ps1` admite `cyc`, `elcentauro`, `blsc`, `dallas`, `pinkfloyd` y `puebla`. Cada edición genera su APK en `app/build/ediciones/<edición>/outputs/apk/release/app-release.apk`, con identificador, icono inicial y preferencias independientes. Se pueden instalar las seis en el mismo dispositivo.

Todas incluyen Bosque, Grafito y Astro Skull. CyC, BLSC, Dallas, Pink Floyd y Puebla FC añaden su propio tema y arrancan con él. El Centauro arranca con El Centauro e incluye también CyC y LLADTH.

## Afinar

En **Ajustes avanzados → Modo escenario** puedes leer la nota, los Hz y la desviación en cents sobre fondo negro. Toca el fondo para ocultar o recuperar los controles del micrófono y de salida.

1. Pulsa **Cambiar** en la tarjeta superior, selecciona instrumento, variante y afinación y toca **Listo**. Las variantes que usan el mismo encordado comparten las notas de referencia.
2. Selecciona **Automático** para seguir la nota más cercana del perfil, o fija un objetivo para trabajar una cuerda, tecla o tom.
3. Concede el permiso de micrófono y toca una nota a la vez: la escucha se activa automáticamente mientras se usa el afinador. Con instrumentos eléctricos o digitales, usa un sonido limpio y coloca el teléfono cerca del altavoz.
4. Sigue la indicación para subir o bajar el tono. El indicador marca **Afinado** dentro de la tolerancia elegida (±3 cents en instalaciones nuevas). Para un instrumento muy desafinado, fija primero el objetivo.

La nota grande corresponde al sonido detectado. La línea **Objetivo** indica la nota y frecuencia contra las que se calcula la desviación. Por ejemplo, E4 corresponde a 329.63 Hz con La4 calibrado en 440 Hz. La confirmación requiere tres ventanas de señal consistente. Si el sonido desaparece, la lectura se limpia después de dos ventanas sin señal válida.

En **Cambiar → Afinación**, selecciona primero un encordado con el número de cuerdas deseado. Vuelve a abrir **Afinación → Crear**, escribe un nombre, ajusta las notas y pulsa **Guardar**. Cada instrumento conserva sus afinaciones propias entre sesiones y las comparte entre sus variantes. Para cambiar las notas o el nombre, selecciona el perfil propio y elige **Afinación → Editar**. En instrumentos de cuerdas dobles, el editor muestra cada par u orden con sus dos cuerdas. Toca una cuerda, elige la nota y la octava y pulsa **Aplicar**. **Guardar** conserva el conjunto de cambios. La afinación personalizada de guitarra de versiones anteriores se conserva.

El piano cubre A0–C8 en temperamento igual. Los perfiles de batería proponen alturas para tres toms. El timbre, la resonancia y el micrófono del teléfono influyen en la lectura, especialmente en percusión y registros extremos.

En **Ajustes avanzados → Notación de notas** puedes elegir C–D–E o Do–Re–Mi. **Aviso al verificar una cuerda** reproduce un sonido corto al aparecer una nueva marca ✓. Ambas preferencias se guardan.

En **Clavijero**, toca una clavija para fijar su cuerda o pulsa **Auto** para seguir tocando. **Orientación → Zurda** refleja las posiciones y mantiene legibles las notas. Puedes volver a **Fila de notas** en cualquier momento.

La pala muestra veta de nogal, cejuela ranurada y herrajes propios de cada instrumento. En los clavijeros abiertos se ven los rodillos; en el violín, las clavijas de ébano; y en el bajo, las paletas de trébol. En el arpa, las cuerdas de Do y Fa llevan marcas de color y la cuerda seleccionada toma el color de luz del tema.

La distribución sigue el encordado. La mandolina muestra cuatro pares, el bajo quinto cinco y el bajo sexto seis. En el banjo de cinco cuerdas, la quinta clavija aparece en el lateral del mástil. El arpa tiene una consola desplazable con sus 26 cuerdas. Para guitarras de seis y siete cuerdas y bajos hay varias disposiciones que puedes elegir según tu instrumento.

En modo manual y en el recorrido guiado, el detector usa la cuerda seleccionada para comprobar posibles errores de octava. Si predomina el segundo armónico, compara cómo se repite la señal a ambos períodos y conserva la desviación medida en cents.

En **Auto**, si la señal alterna entre dos cuerdas, se mantiene el objetivo y aparece **Entre dos cuerdas**. Toca la clavija (o la nota en la vista de fila) para fijar la cuerda en modo manual. También puedes seguir tocando una sola cuerda para que Auto retome la lectura.

El modo **Recorrido** (**Escuchar y avanzar** en el selector compacto) activa el micrófono y selecciona la primera cuerda pendiente. Verifica cada cuerda al mantenerse estable dentro de la tolerancia y pasa a la siguiente. Entre dos cuerdas al unísono, apaga la anterior antes de tocar la siguiente. Al completar la ronda, se pausa el micrófono.

## Afinar de oído

En instrumentos con clavijero, **Afinar de oído** abre la afinación seleccionada. Toca una clavija para escuchar su cuerda. **Anterior**, **Siguiente** y **Tocar esta nota** permiten recorrerla de oído. **Repetir nota** alterna el tono con una pausa para tocar y comparar. Ajusta la pausa con **−** y **+**, entre 1 y 10 segundos (3 inicialmente). Si eliges otra clavija, la repetición continúa con esa cuerda. **Recorrer notas** empieza en la clavija seleccionada e ilumina cada cuerda al sonar. Usa la misma pausa y vuelve a la primera cuerda después de la última. Toca otra clavija para continuar desde ella o pulsa **Parar recorrido** para terminar. La app recuerda la pausa y detiene la reproducción al salir.

Para elegir un tono libre, pulsa **Cambiar a tono libre** cuando aparezca el clavijero, elige la nota y la octava (A0–C8) y toca **Reproducir tono**. El tono usa el La4 configurado y suena hasta pulsar **Detener tono**, cerrar el apartado o salir de la app. Puedes cambiar la nota mientras suena. La selección se recuerda al volver y funciona con el micrófono apagado.

En **Afinar de oído → Recorrer afinación**, se reproduce la primera posición (o el objetivo manual actual). Usa **Anterior**, **Tocar esta nota** y **Siguiente** para escuchar cada posición del perfil en orden.

Con el micrófono activo, una lectura estable dentro de la tolerancia durante 0.4 segundos deja una marca ✓. Una lectura estable fuera de tolerancia retira la marca de esa posición. En automático, ≈ identifica una altura compartida por varias cuerdas; selecciona cada cuerda en manual para verificarla por separado. **Reiniciar** borra la ronda actual.

## Catálogo

Guitarra (6, 7 y 12 cuerdas), bajo (4, 5 y 6 cuerdas), banjo, batería, mandolina, ukelele, violín, violonchelo, piano, bajo sexto, tololoche, requinto romántico, viola, contrabajo, bajo quinto, guitalele, charango, cuatro venezolano y arpa diatónica (26 cuerdas en Do mayor, C3–G6). El catálogo editable se encuentra en [Catalog.java](app/src/main/java/mx/beatniz/btuner/Catalog.java).

La guitarra de 12 cuerdas ofrece seis pares y el charango permite seleccionar por separado los dos Mi del tercer par. El guitalele usa La–Re–Sol–Do–Mi–La. [Afinación del guitalele Yamaha](https://usa.yamaha.com/products/musical_instruments/guitars_basses/cl_guitars/gl/index.html) · [Órdenes del charango, UNLP](https://sedici.unlp.edu.ar/bitstream/handle/10915/73952/Documento_completo.pdf-PDFA.pdf)

Los perfiles regionales incluyen las cuerdas compañeras del bajo sexto, el tololoche en La–Re–Sol–Do y el requinto romántico una cuarta por encima de la guitarra. [Encordado de bajo sexto](https://www.daddario.com/products/ej86-bajo-sexto-strings) · [Encordado de tololoche](https://thegcs.co/shop/tololoche) · [Referencia del requinto](https://escholarship.org/content/qt59b695pb/qt59b695pb_noSplash_cba486db7a0429a6e6d8f382e89bb200.pdf)

La pantalla permanece encendida durante la escucha y la reproducción de tonos, incluidas las pausas de un recorrido de oído. Al detener la afinación o enviar la app al fondo, vuelve a regir el tiempo de apagado del dispositivo.

## Apariencia y controles

En **Apariencia** puedes combinar los temas Bosque, Grafito, Astro Skull, El Centauro, BLSC, CyC, LLADTH, Dallas o Pink Floyd, fondo claro u oscuro y 19 colores de luz. Cada luz tiene tonos claro y oscuro. Elige **Tema** o **Luz** para abrir sus opciones. La vista previa se aplica al afinador completo. Puedes desplazarte para revisar el clavijero y los controles. Si el micrófono está en pausa, el medidor muestra una nota de ejemplo con tu referencia de afinación. **Aplicar** guarda la combinación y **Cancelar** conserva el aspecto anterior. El texto y los trazos se ajustan para que sigan siendo legibles. El color de afinación conserva su significado al cambiar de luz. Las preferencias se guardan entre sesiones.

Los temas utilizan una aguja con pivote y una escala de −50 a +50 cents. Un arco de neón del color elegido sigue la aguja y gana brillo al acercarse a la afinación correcta. La clavija activa también se ilumina al tocar la cuerda o reproducir su tono de referencia. En pausa se muestra el La de referencia o la nota objetivo. Cada tema tiene una púa propia en el selector, la cabecera, el lanzador y la pantalla de inicio.

| Tema | Acabado del afinador |
| --- | --- |
| Bosque | Pinos sobre musgo, ramillas grabadas y tornillos de latón en una caja de esmalte verde. |
| Grafito | Diapasón de acero sobre un bloque de grafito, ranuras mecanizadas y cifras monoespaciadas. |
| Astro Skull | Casco de grafito con calavera tras el visor y una luna en segundo plano. Carátula de carbón o gris cerámico, metal cepillado, ranuras biseladas y controles de navegación espacial. |
| El Centauro | Máscara de cuernos en rojo lacado, firma del grupo y grabados sobre cobre. |
| BLSC | Máscara de porcelana con corazón sobre satén azul eléctrico, firma y filetes escalonados. |
| CyC | Nopal y roca al anochecer, monograma y chevrones sobre metal estriado. |
| LLADTH | Dragón de latón con escamas en relieve, volutas de nube y acabado martillado. |
| Dallas | Estrella de cinco puntas en esmalte azul marino con canto plateado, sobre un panel acanalado. |
| Pink Floyd | Un haz blanco atraviesa un prisma de vidrio pulido y se abre en un espectro bajo la aguja facetada, sobre carbón o marfil. |

El acabado del tema se extiende al clavijero, a los controles de «Afinar de oído» y a los diálogos. Las teclas tienen relieve al soltarlas y se hunden al pulsarlas. Las lecturas y los campos editables van en superficies rebajadas. En Apariencia, cada muestra de luz conserva el color elegido en el centro de la lente.

Para ver las fotografías y dibujos de CyC o LLADTH, abre **Apariencia → Tema → Imágenes de referencia**.

Toca una cuerda para fijarla o pulsa **Auto** para seguir el perfil. Abre la estrella y pulsa **Guardar perfil actual** para crear un favorito con nombre. Toca una tarjeta para activar su instrumento, variante y afinación. La marca **✓ Activo** identifica el favorito en uso. **Editar** permite cambiar su nombre o reemplazar su perfil. El control de tono reproduce el objetivo. Los ajustes avanzados permiten cambiar la sensibilidad, el suavizado, la vibración y la reproducción de referencia al seleccionar una cuerda.

El botón **PB**, a la izquierda de la estrella, abre **Pitch black** con el tema, la luz, la notación y la referencia de La4 actuales. **Cromática** muestra el historial de energía del micrófono en doce líneas, de Si arriba a Do abajo. **Aguja** sigue las notas de la afinación elegida y muestra debajo botones para cada cuerda, tecla o tambor. Toca uno para fijar el objetivo; toca de nuevo el mismo para volver al seguimiento automático. Cada botón tiene su color de luz; una nota estable dentro de la tolerancia queda iluminada y marcada. El silencio y los ataques breves conservan la confirmación; una desviación sostenida la retira. Los unísonos se indican con ≈ hasta seleccionar y verificar cada cuerda por separado. **Cuerdas** usa las notas del instrumento seleccionado y permite tocar una línea para fijar el objetivo o volver al seguimiento automático. **Volver a B-Tuner** regresa al afinador principal. En Astro Skull la aguja óptica cambia de color al acercarse al centro del medidor analógico.

En **Pitch black**, desliza a la izquierda o derecha sobre el afinador para alternar entre Cromática, Aguja y Cuerdas. El recorrido es circular. La tercera vista se adapta al instrumento: **Cuerdas**, **Teclas** para piano, **Batería** con su set o **Notas** para el perfil cromático. Los toques fijan el objetivo y el desplazamiento vertical permite recorrer listas grandes. En piano, desliza sobre el teclado para recorrer sus 88 teclas; desliza fuera de él para cambiar de vista. La transición sigue el dedo y vuelve suavemente si el gesto es corto. Las confirmaciones se comparten con el afinador principal durante la ronda.


Los iconos, emblemas, sellos y adornos usan el material del tema, con biseles suaves y reflejos contenidos. Los acabados se calculan al preparar cada asset y se reutilizan durante la afinación: latón y esmalte de campo (Bosque), metal fresado (Grafito), titanio mate (Astro Skull), cobre y laca carmín (El Centauro), porcelana y plata (BLSC), acero y latón (CyC), bronce (LLADTH), esmalte azul marino y plata (Dallas), vidrio ahumado (Pink Floyd) y esmalte blanco/azul (Puebla FC). La luz elegida sigue coloreando los controles.

La vista de líneas **Cuerdas** es exclusiva de **Pitch black**. En el afinador principal y en «Afinar de oído» se mantienen la fila de notas y los clavijeros físicos, con sus distribuciones y orientación zurda. Las preferencias antiguas que abrían las líneas se migran al clavijero predeterminado.

En la versión 1.80.0, las cuerdas de Pitch Black distinguen las familias: arpa vertical con longitudes progresivas y desplazamiento horizontal, instrumentos de arco verticales con puente y cintura, banjo con membrana y quinta corta cuando corresponde, bajo con puente y pastilla, y demás instrumentos pulsados con cuerdas horizontales. El anillo giratorio queda reservado a la guitarra. Las cuerdas dobles se agrupan por pares sin mezclar sus notas ni sus controles. La selección detectada se mantiene visible al recorrer instrumentos grandes. La orientación zurda, los colores individuales y las confirmaciones persistentes se conservan. Piano y batería mantienen teclado y set, respectivamente.

Pitch black presenta las tres interfaces sin cabecera y mantiene tres controles inferiores: micrófono, regreso a B-Tuner e instrumento. Cambiar de instrumento conserva la modalidad y actualiza notas, distribución y objetivo. La aguja incorpora un pivote de metal y vidrio oscuro cuyo aro acompaña el color de precisión. En Cuerdas, las líneas verificadas conservan su propio color al cambiar de objetivo, pausar o recorrer las vistas; solo una desafinación sostenida retira la confirmación. Tocar otra vez la cuerda o tecla fijada devuelve el seguimiento automático.

La cromática permite separar **88 notas (A0–C8)** por octava y muestra hasta 24 filas a la vez, según el alto de pantalla. Deslizar verticalmente recorre el registro; tocar la cabecera interna alterna con las doce clases de nota originales. El registro sigue la señal hasta que se desplaza manualmente. Las bandas por octava proceden del análisis espectral, no de duplicar las doce líneas. Los armónicos de la fundamental detectada reciben menor intensidad. Las vistas de cuerdas y piano aprovechan el alto libre y conservan desplazamiento cuando hace falta. Al volver a abrir la app se recupera B-Tuner o Pitch Black y su última vista; un arranque nuevo recupera la pantalla con el micrófono pausado.

Desde 1.81.0, Pitch Black muestra a Albedo confirmando la nota afinada en la edición Albedo y, en la completa, únicamente con el tema Albedo activo. La onda cromática, el arco del medidor y las plumas de cuerdas/teclas acompañan una tarjeta breve con la nota y su posición. No se repite por lecturas consecutivas ni por silencio; una desafinación sostenida permite una nueva confirmación. Respeta la luz, el modo claro/oscuro y la preferencia de movimiento reducido de Android. El afinador principal y las otras ediciones no incorporan esta animación. Arte, prompt y procedimiento de prueba: `docs/albedo-assets.txt`.


### Identidad por tema e idiomas

El nombre B-Tuner se presenta como una inscripción metálica, esmaltada o de porcelana según el tema. Los cuatro controles superiores conservan blancos táctiles de 48 dp y adoptan biseles, siluetas y grabados de su edición; la iluminación sigue el color elegido. El Centauro combina la máscara con su logotipo vectorial transparente ampliado y un escorpión grabado en la esfera, tanto en claro como en oscuro.

En Ajustes → Idioma / Language se puede elegir Español (México), English (UK), 日本語 o Русский. La elección persiste, se aplica a controles, mensajes, accesibilidad y catálogo, y conserva la afinación y las marcas confirmadas al recrear la pantalla. Los nombres propios de temas, favoritos y afinaciones creadas por el usuario permanecen intactos. La notación C–D–E / Do–Re–Mi es una preferencia independiente.

Las traducciones se mantienen en `tools/ui-translations.tsv`. Ejecutar `python tools/generate_locales.py` valida las claves y los marcadores de formato y regenera los recursos nativos Android de los cuatro idiomas. Usar `I18n.t(...)` en el punto de presentación; no traducir identificadores guardados ni entradas del usuario.

Las dos bandas luminosas ópticas pertenecen exclusivamente al modo Aguja de Pitch Black. El afinador principal, las vistas previas y el modo escenario conservan sus fondos ilustrados, luz ambiental y estela, sin superponer esas bandas.


### Edición Albedo

`scripts/compilar-release.ps1 -Edition albedo` genera `mx.beatniz.btuner.albedo`, independiente de la completa y de las otras ediciones. Incluye únicamente Albedo (predeterminado), Bosque, Grafito, Astro Skull y LLADTH. En una instalación nueva arranca en modo oscuro y luz ámbar; las preferencias del usuario se conservan al actualizar.

El tema usa obsidiana y marfil, herrajes dorados, una púa con el retrato de Albedo, alas grabadas en el fondo del medidor, aguja con pluma y un sello de pluma animado al afinar. Tiene versiones clara y oscura y admite todos los colores de luz. El nombre, los controles, diálogos, clavijeros y pantalla de inicio siguen el acabado del tema. Arte y procedencia: `docs/albedo-assets.txt`.

### 1.82.0

Los ajustes avanzados se abren desde Settings, junto al acceso a apariencia, sin ocupar espacio en el afinador. Pitch Black conserva su última vista (cromática, aguja o cuerdas/teclas) al volver a abrirse. La prueba aislada del dispositivo verifica los tres reinicios y el acceso a ajustes avanzados.

### 1.83.0

El afinador principal aprovecha la altura disponible tras medir los controles y los márgenes del sistema. El selector y el modo se compactan en una fila; se mantiene desplazamiento de respaldo para accesibilidad y configuraciones extensas, sin reducir las áreas táctiles.

### 1.84.0

Fondos del dial recompuestos sobre el eje de la aguja y tratados como impresiones sobre esmalte. Astro Skull usa un cráneo espacial frontal sin luna flotante; BLSC recupera el cantante masculino con corazón y abrigo azul. Dallas y Puebla quedan centrados, Grafito reduce el diapasón y Bosque armoniza su ícono con verdes salvia. Se conserva la composición de El Centauro.

### 1.85.0

Escucha automática en primer plano en B-Tuner y Pitch Black (con permiso de micrófono). No hay interruptores de micrófono. Panel inferior temático con acceso de oído, referencia y tolerancia; en Pitch Black el acceso de oído sustituye al interruptor. Tonos armónicos más audibles, ataque suave y caída de 1.1 s; se respeta el volumen del sistema. El audio generado se excluye de la detección y el micrófono se libera al salir.

### Ediciones activas (2026-11-29)

Se mantienen y compilan habitualmente solo **Completa** y **RG DS**. Las ediciones específicas por tema quedan fuera del ciclo de entregas; sus configuraciones y los temas se conservan. `scripts/compilar-ediciones.ps1` genera únicamente las dos ediciones activas y prepara sus APK dentro de `build/` del repositorio.

### 1.86.0

Barra inferior alineada con las tarjetas, controles separados y sin contornos luminosos superpuestos. Indicaciones de escucha y objetivo en una fila compacta, con descripciones accesibles. Clavijeros, herrajes, teclas y batería adoptan acabados del tema y variantes acústicas/eléctricas; BLSC, Puebla FC y Dallas conservan su aspecto. Los cambios se comparten con RG DS, manteniendo el afinador en la pantalla superior y los controles en la táctil.

### 1.87.0

Tema **Cruz Azul FC** en Completa y RG DS: esmalte azul cobalto, porcelana blanca, herrajes plateados y acentos rojos. Incluye púa de inicio y multitarea, ícono monocromático, dial con medallón integrado, aguja grabada, botones, acabados de instrumentos y sello animado de afinación. Respeta modo claro/oscuro y todos los colores de luz. Se elige en Ajustes → Apariencia; actualizar no sustituye el tema guardado. Arte vectorial original y regenerable: `tools/generate_cruz_azul_assets.py`.

### 1.87.1

Púa de Cruz Azul reconstruida con esmalte azul de profundidad, cruz en relieve, marco rojo, anillo de acero cepillado, tornillos y reflejos de estudio. PNG con transparencia usado por cabecera, selector de temas, inicio y multitarea; se conserva el ícono monocromático para launchers temáticos.

### 1.87.2

Medallón del dial de Cruz Azul con esmalte y acero cepillado realistas, transparencia y pigmento ajustados en claro/oscuro. Mantiene proporción circular en pantallas altas, bajo el cristal, la escala y la aguja; la púa de inicio se conserva. Disponible en Completa y RG DS.


### 1.88.1 — Formas reconocibles de los instrumentos

Arpas diatónicas, de palancas y de pedales con marco, caja de resonancia, cuerdas ancladas y mecanismos propios. Koto y guzheng con puentes individuales; salterio, dulcémele, steel, sitar, erhu y shamisen con cuerpos distintos. Los ocho vientos incluyen cuerpos, boquillas, llaves, válvulas, varas o campanas según corresponda.

La silueta permanece completa mientras se desplazan los objetivos de afinación. Selección, cuerdas confirmadas y vibración se reflejan en el instrumento; los vientos resaltan la zona de ajuste sin simular digitaciones. Las vistas se comparten entre B-Tuner, Pitch Black y Afinar de oído, conservando tema, luz, modo claro/oscuro y orientación zurda.

Verificación en Samsung SM-A165M: láminas de 20 diseños en claro/oscuro y recorridos de seis familias en pantalla principal, Pitch Black y tonos de referencia. Comprobadas las notas seleccionables, la reproducción y la orientación zurda. La edición RG DS incluye el mismo dibujo con altura compacta; no se validó en la consola física en esta revisión.

### 1.88.0 — Catálogo ampliado

41 instrumentos nuevos, variantes de guitarra y arpa, búsqueda por instrumento, órdenes triples/mixtos y transposición de afinaciones propias. Vientos con tono real y nota escrita; percusión y cítaras con paneles propios en B-Tuner, Pitch Black y Afinar de oído. Se conservan favoritos, idiomas, temas y la edición RG DS. Consulta [el catálogo detallado, sus límites y las fuentes musicales](docs/instrumentos-ampliados.md).
