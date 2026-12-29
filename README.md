# Soulsborne: Shattered Realms
Minecraft 26.2 / NeoForge 26.2.0.95 / Java 25 / ModDevGradle 2.0.150.

## 0.0.6-alpha · Primera integración de armas

- 16 armas en la pestaña de combate. Cada arma tiene peso, coste de aguante, alcance, cadencia, durabilidad y multiplicador crítico propios. Las dagas favorecen golpes rápidos y críticos, las lanzas ganan alcance y las armas colosales exigen más aguante y carga.
- `/soulsborne weapon` muestra los requisitos y grados de escalado del arma en la mano principal. El servidor comprueba los requisitos antes de gastar aguante. En creativo se pueden usar todas las armas para probarlas.
- `/soulsborne weapon grip` alterna el agarre con la mano secundaria vacía. A dos manos, la Fuerza efectiva aumenta un 50 % y el coste de aguante un 25 %, redondeado hacia arriba. Al cambiar de arma o llenar la mano secundaria se pierde el agarre. El cambio es mecánico y usa la pose de mano estándar.
- `/soulsborne weapon reinforce` refuerza el arma en la mano principal cerca de la última hoguera visitada. Cada nivel otorga 8 % de daño de arma adicional. El coste sube de 100 a 500 almas y el nivel se guarda en la pieza hasta +5.
- El motor calcula seis canales y grados de escalado E–S. El catálogo inicial parte con daño físico y se puede infundir en una hoguera. Cada arma tiene un valor propio de daño de postura.
- Los modelos de mano y los iconos de las 16 armas son recursos nuevos del mod.

- `/soulsborne weapon affinity standard|magic|fire|lightning|holy|dark` cambia la afinidad de la pieza equipada en la última hoguera encendida. Aplicar una afinidad elemental cuesta 150 almas y volver a estándar es gratis. Los refuerzos se conservan.
- Las afinidades convierten el 35 % del daño físico base con una eficiencia del 90 % y escalado B. Magia escala con Inteligencia, fuego y sagrado con Fe, eléctrico con Destreza y oscuro con Arcano. `/soulsborne weapon` muestra el desglose por canal a carga completa, antes de la mitigación. El servidor ajusta cada canal según el tipo de criatura y aplica la suma en un solo golpe. La armadura y el bloqueo de Minecraft se procesan después.

Las resistencias iniciales se pueden ampliar con etiquetas de tipos de entidad en un datapack.

| Criatura | Canal | Efecto en el canal |
| --- | --- | --- |
| Blaze, cubo de magma, ghast y strider | Fuego | −65 % |
| Bruja e ilusionista | Magia | −35 % |
| Wither y esqueleto del Wither | Oscuro | −40 % |
| Guardián y guardián anciano | Eléctrico | +25 % |
| No muertos de la etiqueta de Minecraft | Sagrado | +30 % |

- Para dar un golpe pesado, agáchate y ataca con el indicador de ataque lleno. El golpe aplica un 35 % más de daño de arma por un 50 % más de aguante, redondeado hacia arriba, y tiene un mínimo de 12 ticks de recuperación. Un ataque antes de llenar el indicador se procesa como golpe ligero, incluso al agacharte. Si falta aguante para un pesado, el golpe se cancela.

- Encadena tres golpes ligeros con el indicador lleno, la misma arma y el mismo objetivo. Los dos primeros deben quitar salud para habilitar el tercero, que causa un 25 % más de daño de arma. Tras cada golpe hay una ventana de una recarga de arma más 12 ticks. Rodar, cambiar de arma u objetivo, o ejecutar un golpe pesado reinicia la cadena.

- Los golpes de arma que quitan salud a una criatura acumulan daño de postura. Los pesados aplican el 175 % del valor de postura del arma y los ligeros se ajustan a la carga. El umbral aumenta con la salud máxima de la criatura. Al romper su postura aparece un aviso y la criatura recibe un 20 % más de daño de arma durante 30 ticks. La postura se recupera tras 60 ticks sin golpes confirmados. Durante la apertura puedes ejecutar un remate con un golpe pesado. El remate aplica un multiplicador de postura de ×1,50 en lugar de ×1,20, además del multiplicador propio del golpe pesado. El remate consume la apertura solo si quita salud. Los golpes ligeros conservan el bono normal y dejan la apertura disponible. La criatura puede seguir moviéndose y atacando.

- Las armas de Soulsborne tienen una primera animación en tercera persona. El servidor sincroniza el movimiento con el atacante y quienes lo ven. El ligero tiene un arco rápido de 6 ticks y el pesado un giro de torso de 12 ticks. Es un ajuste de la pose del avatar de Minecraft en fase de golpe y recuperación. La preparación previa al impacto, las poses a dos manos y la primera persona quedan para otra iteración. Usa la misma compilación en cliente y servidor.

### Compilar y probar esta versión

En Windows ejecuta `.\gradlew.bat build` y `.\gradlew.bat runClient` desde un JDK 25. En Linux o macOS usa `./gradlew`. El Wrapper fija Gradle 9.2.1. GitHub Actions ejecuta las pruebas Java, compila el JAR y arranca un servidor dedicado local antes de publicar el artefacto. El JAR va en `mods/` en un perfil NeoForge 26.2.0.95.

El GameTest de armas verifica en Minecraft que las 16 entradas estén registradas y tengan los componentes esperados de alcance, durabilidad y tamaño de pila.

1. Crea un mundo de pruebas con comandos y usa `/give @s soulsborne:dagger`, `/give @s soulsborne:spear` y `/give @s soulsborne:greatsword`. Comprueba que los iconos aparezcan en el inventario y al equiparlos.
2. Cambia a supervivencia y ejecuta `/soulsborne weapon` con el arma colosal en mano. Con Fuerza inferior a 17, intenta golpear a una criatura. Debe aparecer el aviso y el aguante debe conservarse.
3. Compara daga y lanza contra el mismo tipo de criatura. La daga debe recuperar su indicador de ataque antes. La lanza debe alcanzar desde más lejos. Comprueba en el HUD que golpear con la lanza consuma más aguante.
4. En servidor dedicado repite la prueba con dos jugadores. Comprueba que su equipo, sus requisitos y el gasto de aguante sean independientes. Si hay una diferencia, guarda `logs/latest.log` y una captura o grabación con el arma, la distancia y el HUD visibles.
5. A Fuerza 10, sube Destreza a 11 y prueba `/soulsborne weapon grip` con `soulsborne:claymore`. El arma debe pasar su requisito de Fuerza a dos manos. A una mano o con un escudo en la secundaria, debe volver a fallar.
6. Descansa en una hoguera y refuerza una daga con al menos 100 almas. Comprueba el +1 con `/soulsborne weapon`. Cambia a una segunda daga y revisa que siga en +0. Reinicia el mundo y comprueba que cada una conserva su nivel.

## 0.0.5.1-alpha

- El modo espectador bloquea el rodamiento y Estus tanto con teclas como con comandos.
- Estus gasta una carga solo si el jugador recupera salud. Conserva las cargas si la salud ya está al máximo o si se cancela la curación.
- Para probar en Minecraft, ejecuta `/soulsborne dodge forward` y `/soulsborne estus` en modo espectador. En supervivencia, verifica que Estus cure hasta 8 HP y gaste una sola carga. Si otro mod cancela la curación, el contador de Estus debe conservar su valor.

## Integración experimental
Datos RPG en NBT persistente de NeoForge, copia al reaparecer, regeneración por tick del servidor, recompensa por matar Monster (2.5 almas por HP máximo, mínimo 10 y máximo 10000), indicador actionbar cada segundo, comandos de consulta y mejora. Las almas se conservan al morir hasta implementar marcadores recuperables. La salud calculada, el gasto en combate y el peso todavía no alteran Minecraft. No hay paquetes personalizados ni HUD gráfico. La actionbar puede competir con otros mods. Las mejoras están permitidas en cualquier lugar temporalmente.

## Compilar y probar
Instalar JDK 25 y Gradle compatible o copiar wrapper del MDK oficial https://github.com/NeoForgeMDKs/MDK-26.2-ModDevGradle. Ejecutar `gradle build`, `gradle runClient`. No incluye wrapper ni JAR. No se ha compilado contra NeoForge en este entorno (Java 21, sin Gradle). Las firmas de integración requieren verificación en el juego.

1. Crear mundo y matar zombis; comprobar el saldo en `/soulsborne stats`.
2. Con 115 almas o más, ejecutar `/soulsborne upgrade endurance` y comprobar nivel y coste.
3. Salir y volver a entrar; comprobar persistencia de atributos y almas.
4. Morir y reaparecer; comprobar que no se pierdan atributos ni almas y se restauren ST/FP.
5. Cambiar dimensión y probar con dos jugadores: datos deben ser independientes.

## Pruebas Java independientes
`javac -d out src/main/java/com/draxer/soulsborne/core/*.java tests/*.java`
`java -ea -cp out CoreTest` y `java -ea -cp out PersistenceTest`.
Ambas pasaron; no prueban NBT, eventos ni red de Minecraft.

## Pendiente
Rodamiento con entrada y validación de servidor, daño y gasto de aguante, modificadores de atributos vanilla, sincronización para HUD gráfico, hogueras y recuperación de almas, armas, enemigos. Balance provisional, sin recursos propietarios.

## 0.0.3-alpha — combate experimental

- `/soulsborne dodge forward|back|left|right`: command-driven roll; grounded players only.
- Server-side transient roll state, attack cooldown (6 ticks), stamina costs (6 unarmed, 10 held item), sprint drain (3 per 5 ticks), and directional impulse.
- Entity-sourced damage cancellation during roll i-frames; environmental damage without an entity source remains active.
- Placeholder equipment weights: head 4, chest 12, legs 8, feet 4, each hand 5. Other slots ignored.
- Blocking cost exists in the standalone engine but is not hooked to shield events. No custom animation or keybind yet.
- Java 21 standalone tests: CoreTest, PersistenceTest, CombatSessionTest passed. Full NeoForge build and in-game behavior remain unverified; Java 25 and dependencies are required. No Gradle wrapper or JAR included.
- In-game smoke test: use dodge commands in four directions, compare empty and equipped load, check stamina and damage during roll, test sprint exhaustion and attack cooldown. Check multiplayer movement synchronization and compatibility with other event listeners.

## v0.0.4-alpha — Soul cycle
- Shift + right-click with empty main hand on a lit vanilla campfire or soul campfire to rest. Rest heals, restores ST/FP, refills three Estus charges and saves the last checkpoint coordinates.
- `/soulsborne estus` consumes a charge and heals 8 HP if injured. No physical flask item yet.
- Death replaces the previous remnant, including when carrying zero souls. Recovery is automatic once per second within three blocks in the same dimension, or manual via `/soulsborne recover`. `/soulsborne remnant` shows coordinates. No rendered marker yet.
- Upgrades require proximity to the last rested lit campfire. Checkpoint does not yet change respawn or enable travel. Rest does not reset mobs.
- Integration is uncompiled against NeoForge; core tests run with Java 21. Verify NBT and clone event behavior, block interaction and dimension identifier API in the target version.

## 0.0.5-alpha — HUD y controles
- HUD superior izquierdo con HP reales de Minecraft, FP, ST, almas, nivel, Estus y carga.
- R: rodar según teclas de movimiento (sin dirección: atrás; prioridad longitudinal).
- G: Estus. H: mostrar/ocultar HUD durante la sesión. Teclas reasignables.
- Paquetes propios: estado cada cinco ticks, acciones limitadas a una cada cuatro ticks y validadas por el servidor. Cliente y servidor deben tener el mod.
- HUD no sustituye corazones vanilla. Posición fija; fijación de objetivos y configuración persistente pendientes.
- Pruebas Java independientes: CoreTest, PersistenceTest, CombatSessionTest, SoulCycleTest, HudStateTest (ejecutar con -ea). Integración NeoForge no compilada: entorno Java 21, sin Gradle instalado. Se requiere JDK 25 y Gradle compatible con ModDevGradle; no se incluye wrapper. Ejecutar gradle build y gradle runClient para verificar; probar también servidor dedicado con dos clientes.
- Verificar R en cuatro direcciones, G con salud completa y baja, H, F1, reconexión, muerte y cambio de dimensión; comprobar rechazo de solicitudes repetidas y ausencia de HUD en servidores sin sincronización. Los controles y paquetes requieren pruebas reales.

## CI — Java 25
El workflow `.github/workflows/build.yml` ejecuta las cinco pruebas independientes con aserciones y compila con Gradle 9.2.1, la versión del wrapper del MDK 26.2 consultado. Si el build pasa, publica el JAR como artefacto en Actions. No implica pruebas dentro del juego. Se requiere la primera ejecución para confirmar compatibilidad.
