# B-Tuner

Afinador Android en español para 15 instrumentos y modo cromático. Procesa el micrófono en el dispositivo. La referencia inicial es La4 = 440 Hz y puede ajustarse entre 415 y 466 Hz.

## Instalar o compilar

Descarga [B-Tuner-debug.apk](apk/B-Tuner-debug.apk) en un teléfono con Android 6.0 o posterior y abre el archivo para instalar la versión de prueba.

Para compilar desde el código, abre la carpeta del proyecto en Android Studio o usa JDK 17 o posterior, Android SDK 36 y el Gradle Wrapper incluido. Configura `ANDROID_HOME` o la ruta `sdk.dir` en `local.properties`. En Windows ejecuta:

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

La compilación genera `app/build/outputs/apk/debug/app-debug.apk`. En macOS y Linux usa `./gradlew`.

## Afinar

1. Selecciona instrumento, variante y afinación. Las variantes que usan el mismo encordado comparten las notas de referencia.
2. Selecciona **Automático** para seguir la nota más cercana del perfil, o fija un objetivo para trabajar una cuerda, tecla o tom.
3. Pulsa **Activar micrófono**, concede el permiso y toca una nota a la vez. Con instrumentos eléctricos o digitales, usa un sonido limpio y coloca el teléfono cerca del altavoz.
4. Sigue la indicación para subir o bajar el tono. El indicador marca **Afinado** dentro de la tolerancia elegida (±3 cents en instalaciones nuevas). Para un instrumento muy desafinado, fija primero el objetivo.

La nota grande corresponde al sonido detectado. La línea **Objetivo** indica la nota y frecuencia contra las que se calcula la desviación. Por ejemplo, E4 corresponde a 329.63 Hz con La4 calibrado en 440 Hz. La confirmación requiere tres ventanas de señal consistente. Si el sonido desaparece, la lectura se limpia después de dos ventanas sin señal válida.

En guitarra, **Afinación → Personalizada → Editar las seis cuerdas** permite guardar un encordado propio. **Open D** también está disponible. Para identificar semitonos fuera de un encordado concreto, utiliza el modo cromático.

El piano cubre A0–C8 en temperamento igual. Los perfiles de batería proponen alturas para tres toms. El timbre, la resonancia y el micrófono del teléfono influyen en la lectura, especialmente en percusión y registros extremos.

## Catálogo

Guitarra, bajo, banjo, batería, mandolina, ukelele, violín, violonchelo, piano, bajo sexto, tololoche, requinto romántico, viola, contrabajo y bajo quinto. El catálogo editable se encuentra en [Catalog.java](app/src/main/java/mx/beatniz/btuner/Catalog.java).

Los perfiles regionales incluyen las cuerdas compañeras del bajo sexto, el tololoche en La–Re–Sol–Do y el requinto romántico una cuarta por encima de la guitarra. [Encordado de bajo sexto](https://www.daddario.com/products/ej86-bajo-sexto-strings) · [Encordado de tololoche](https://thegcs.co/shop/tololoche) · [Referencia del requinto](https://escholarship.org/content/qt59b695pb/qt59b695pb_noSplash_cba486db7a0429a6e6d8f382e89bb200.pdf)

## Apariencia y controles

En **Apariencia** puedes combinar los temas Bosque, Grafito, Astro Skull, El Centauro, El Bohemio, Centauros y Caudillos o Locomotion - LADTH, fondo claro u oscuro y 19 colores de luz. Cada luz tiene tonos claro y oscuro. Las muestras muestran el tono que aplicarás. El texto y los trazos se ajustan para que sigan siendo legibles. El color de afinación conserva su significado al cambiar de luz. Las preferencias se guardan entre sesiones. Astro Skull añade una insignia de calavera con casco, una carta celeste y controles orbitales. El anillo del casco adopta el color de luz activo. El Centauro combina el logotipo de la referencia con una máscara escarlata de dos cuernos y ornamentos de cartel grabado. El medidor conserva los colores funcionales en ambos fondos.

Toca una cuerda para fijarla o pulsa **Auto** para seguir el perfil. La estrella guarda un perfil favorito y la nota musical reproduce el objetivo. Los ajustes avanzados permiten cambiar la sensibilidad, el suavizado, la vibración y la reproducción de referencia al seleccionar una cuerda.

**El Bohemio** combina blanco y azul eléctrico con la máscara del corazón, la levita de escenario y un micrófono de época. La firma «Corazón» proviene del cartel de referencia. Puedes elegir **Azul eléctrico** en Color de luz y alternar entre los dos fondos.

**Centauros y Caudillos** usa una ilustración original de un centauro guitarrista, un sello de doble C y ondas inspiradas en un riff. El diseño combina tinta petróleo, cobre y marfil con la luz elegida. La estética de cartel de concierto toma como referencia el sonido de garage y stoner rock descrito por la agrupación en [su entrevista con El Popular](https://elpopular.mx/secciones/hello/2019/06/09/centauros-y-caudillos-la-banda-apuesta-por-temas-inclusivos).

**Locomotion - LADTH** usa el logotipo «Los Amantes De Tu Hermana», la fotografía del grupo y el dibujo original del dragón entre nubes. Toca la foto o el dibujo para ampliarlos. Los trazos se adaptan a los fondos tinta y papel.
