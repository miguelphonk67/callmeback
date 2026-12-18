# MeliUtils

Mod de utilidades para Minecraft **1.20.1 · Forge 47.4.10** (Java 17).

Requiere el mod [MeliCore](../MeliCore) **en el servidor** y [GeckoLib](https://www.curseforge.com/minecraft/mc-mods/geckolib) (4.4 o mas) en servidor y clientes. Sin MeliCore, MeliUtils queda desactivado.

## Instalacion
| Mod | Servidor | Clientes |
|---|---|---|
| MeliUtils | si | **si (obligatorio para entrar)** |
| MeliCore | si | no |
| [GeckoLib](https://www.curseforge.com/minecraft/mc-mods/geckolib) 4.4+ | **si** | **si** |

Servidor y clientes deben tener la misma version de MeliUtils.

## Comandos (OP nivel 2) — todos son `/meliutils ...` o su alias `/meli ...`

### Ragelock
- `ragelock on|off <@a | @s | nick>`: Escape sigue funcionando, pero el boton de **desconexion** queda deshabilitado y **Alt+F4 / cerrar la ventana** no funciona.
- `ragelock list`

### Ventana y anticheat
- `window on|off`: cada admin activa/desactiva para si mismo los avisos en el chat cuando alguien sale o vuelve a la ventana del juego.
- `scan <@a | @s | nick>`: revision anti-cliente no permitido, con resultado en el chat.
- `keywords`: palabras bloqueadas.
- `mods <nick>`: mods del jugador (nombre del jar -> ids).

### Pantalla (`screen`)
Maneja los `text_display` del tablero por **tags** (configurables en `screen.*`):
titulo = `none`; izquierda = `screen_1` u `o`; centro = `screen_2` o `slash`; derecha = `screen_3` o `x`.
- `screen mode players|vote|off`: modo jugadores (titulo + 3 digitos) o modo votacion (O azul | X rojo).
- `screen auto on|off`: el numero sigue solo a los jugadores vivos y **baja con ruleta cada vez que eliminan a alguien**.
  Cuenta como vivo todo jugador que no este en espectador (y, si `screen.aliveTeam` tiene un team, solo ese team).
- `screen set <0-999>`: numero directo. `screen roll <0-999>`: ruleta y numero final. Ambos apagan el modo auto.
- `screen text <izq> <centro> <der>`: textos sueltos (como el `/screen a b c` viejo).
- `screen refresh`: redibuja. `screen status`: modo, vivos y cuantos displays encontro.

### Votacion (`vote`) — reemplaza a `/votacion` de ConditionalEvents
- `vote open|close`: abre/cierra la zona (barrier <-> structure_void).
- `vote prestart`: sonido y subtitulos del aviso previo.
- `vote start`: tp del team, luces, cierra la zona, pantalla en modo votacion.
- `vote stop`: apaga todo, abre la zona, vision nocturna, borra items, pantalla en modo jugadores.
- `vote reset`: borra votos y conteos. `vote pass <jugadores>`: los manda a la zona de "pasaron". `vote status`.
- **Cabina (entidad con tu modelo):** `vote booth place` la pone en el bloque que miras, con el panel hacia ti; `vote booth remove` quita la mas cercana; `vote booth list`.
  Tambien sirve `/summon meliutils:votacion`. Se vota con **clic derecho en la cabina**: visto desde el panel, la mitad izquierda es la **X** y la derecha el **circulo**
  (si te sale al reves, `vote.boothSwapSides = true`). Cada jugador vota una vez; se reproduce la animacion del boton (`x` / `o`).

Todo (coordenadas, bloques, sonidos, comandos de morpher, subtitulos, teams) se edita en `config/meliutils-common.toml`.

## Texto "Estas en otra ventana"
Siempre activo: mientras la ventana del juego no tiene el foco se dibuja el texto en la esquina `window.textPosition`
(`bottom_left`, `bottom_right`, `top_left`, `top_right`).

## Compilar
Con Java 17 y Gradle 8.x:

    gradle build

El jar queda en `build/libs/`. En GitHub se compila solo con cada push (pestana **Actions**).
