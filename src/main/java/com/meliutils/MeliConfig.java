package com.meliutils;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

public class MeliConfig {
    public static final List<String> POSITIONS = List.of("bottom_left", "bottom_right", "top_left", "top_right");

    public static final ForgeConfigSpec SPEC;

    // general
    public static final ForgeConfigSpec.ConfigValue<String> DIMENSION;

    // anticheat
    public static final ForgeConfigSpec.BooleanValue ANTICHEAT_ENABLED;
    public static final ForgeConfigSpec.IntValue TIMEOUT_SECONDS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> KEYWORDS;

    // window
    public static final ForgeConfigSpec.ConfigValue<String> WINDOW_TEXT_POSITION;

    // screen
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> SCREEN_TITLE_TAGS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> SCREEN_LEFT_TAGS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> SCREEN_MIDDLE_TAGS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> SCREEN_RIGHT_TAGS;
    public static final ForgeConfigSpec.ConfigValue<String> SCREEN_TITLE_TEXT;
    public static final ForgeConfigSpec.ConfigValue<String> SCREEN_ALIVE_TEAM;
    public static final ForgeConfigSpec.BooleanValue SCREEN_COUNT_CREATIVE;
    public static final ForgeConfigSpec.IntValue SCREEN_ROLL_FRAMES;
    public static final ForgeConfigSpec.IntValue SCREEN_ROLL_FRAME_TICKS;
    public static final ForgeConfigSpec.IntValue SCREEN_AUTO_ROLL_FRAMES;
    public static final ForgeConfigSpec.IntValue SCREEN_AUTO_TICKS;
    public static final ForgeConfigSpec.ConfigValue<String> SCREEN_SOUND;
    public static final ForgeConfigSpec.DoubleValue SCREEN_SOUND_VOLUME;
    public static final ForgeConfigSpec.DoubleValue SCREEN_SOUND_PITCH;

    // vote
    public static final ForgeConfigSpec.ConfigValue<String> VOTE_AREA_FROM;
    public static final ForgeConfigSpec.ConfigValue<String> VOTE_AREA_TO;
    public static final ForgeConfigSpec.ConfigValue<String> VOTE_CLOSED_BLOCK;
    public static final ForgeConfigSpec.ConfigValue<String> VOTE_OPEN_BLOCK;
    public static final ForgeConfigSpec.ConfigValue<String> VOTE_HALL_TEAM;
    public static final ForgeConfigSpec.ConfigValue<String> VOTE_HALL_POS;
    public static final ForgeConfigSpec.ConfigValue<String> VOTE_X_TP;
    public static final ForgeConfigSpec.ConfigValue<String> VOTE_O_TP;
    public static final ForgeConfigSpec.IntValue VOTE_LIGHT_LEVEL;
    public static final ForgeConfigSpec.BooleanValue VOTE_BOOTH_SWAP;
    public static final ForgeConfigSpec.BooleanValue VOTE_BOOTH_LIGHT;
    public static final ForgeConfigSpec.ConfigValue<String> VOTE_PASS_POS;
    public static final ForgeConfigSpec.ConfigValue<String> VOTE_SND_LIGHTS_OFF;
    public static final ForgeConfigSpec.ConfigValue<String> VOTE_SND_LIGHTS_ON;
    public static final ForgeConfigSpec.ConfigValue<String> VOTE_SND_MUSIC;
    public static final ForgeConfigSpec.ConfigValue<String> VOTE_SND_X;
    public static final ForgeConfigSpec.ConfigValue<String> VOTE_SND_O;
    public static final ForgeConfigSpec.ConfigValue<String> VOTE_SND_PRESTART;
    public static final ForgeConfigSpec.BooleanValue VOTE_NIGHT_VISION;
    public static final ForgeConfigSpec.BooleanValue VOTE_KILL_ITEMS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> VOTE_MOVE_ENTITIES;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> VOTE_ON_X;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> VOTE_ON_O;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> VOTE_PRESTART_LINES;

    private static boolean vec3(Object o) {
        if (!(o instanceof String s)) return false;
        String[] p = s.trim().split("\\s+");
        if (p.length != 3) return false;
        try {
            for (String x : p) Double.parseDouble(x);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static ForgeConfigSpec.ConfigValue<List<? extends String>> list(
            ForgeConfigSpec.Builder b, String name, List<String> def, String comment) {
        return b.comment(comment).defineList(name, def, o -> o instanceof String);
    }

    private static ForgeConfigSpec.ConfigValue<String> pos(
            ForgeConfigSpec.Builder b, String name, String def, String comment) {
        return b.comment(comment + " (formato: x y z)").define(name, def, MeliConfig::vec3);
    }

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.push("general");
        DIMENSION = b.comment("Dimension donde estan las pantallas y la zona de votacion")
                .define("dimension", "minecraft:overworld");
        b.pop();

        b.push("anticheat");
        ANTICHEAT_ENABLED = b.comment("Activa la verificacion de clientes no permitidos al entrar al server")
                .define("enabled", true);
        TIMEOUT_SECONDS = b.comment("Segundos que tiene el cliente para responder a la verificacion antes de ser expulsado")
                .defineInRange("timeoutSeconds", 15, 5, 120);
        KEYWORDS = list(b, "blockedKeywords", List.of("doomsday"),
                "Palabras (en minusculas) que, si aparecen en mods, archivos, argumentos de Java o hilos del cliente, causan expulsion");
        b.pop();

        b.push("window");
        WINDOW_TEXT_POSITION = b.comment("Donde ven TODOS los jugadores el texto 'Estas en otra ventana': bottom_left, bottom_right, top_left o top_right")
                .define("textPosition", "top_left", o -> o instanceof String s && POSITIONS.contains(s));
        b.pop();

        b.push("screen");
        SCREEN_TITLE_TAGS = list(b, "titleTags", List.of("none"), "Tags del text_display del titulo (PLAYERS)");
        SCREEN_LEFT_TAGS = list(b, "leftTags", List.of("screen_1", "o"), "Tags del display izquierdo (primer digito / conteo O)");
        SCREEN_MIDDLE_TAGS = list(b, "middleTags", List.of("screen_2", "slash"), "Tags del display central (segundo digito / barra |)");
        SCREEN_RIGHT_TAGS = list(b, "rightTags", List.of("screen_3", "x"), "Tags del display derecho (tercer digito / conteo X)");
        SCREEN_TITLE_TEXT = b.comment("Texto del titulo en modo jugadores").define("titleText", "P L A Y E R S");
        SCREEN_ALIVE_TEAM = b.comment("Si no esta vacio, solo cuentan como vivos los jugadores de este team (vacio = todos). Los espectadores nunca cuentan.")
                .define("aliveTeam", "");
        SCREEN_COUNT_CREATIVE = b.comment("Contar a los jugadores en creativo como vivos").define("countCreative", false);
        SCREEN_ROLL_FRAMES = b.comment("Cuadros de la ruleta de /meliutils screen roll")
                .defineInRange("rollFrames", 20, 0, 200);
        SCREEN_ROLL_FRAME_TICKS = b.comment("Ticks entre cuadros de la ruleta (2 = 0.1 s)")
                .defineInRange("rollFrameTicks", 2, 1, 20);
        SCREEN_AUTO_ROLL_FRAMES = b.comment("Cuadros de ruleta cuando el contador automatico cambia (0 = cambia directo)")
                .defineInRange("autoRollFrames", 8, 0, 100);
        SCREEN_AUTO_TICKS = b.comment("Cada cuantos ticks se revisa cuantos jugadores quedan")
                .defineInRange("autoCheckTicks", 10, 5, 200);
        SCREEN_SOUND = b.comment("Sonido de cada cuadro de la ruleta (vacio = sin sonido)")
                .define("sound", "minecraft:sfx.main_board");
        SCREEN_SOUND_VOLUME = b.defineInRange("soundVolume", 10.0, 0.0, 100.0);
        SCREEN_SOUND_PITCH = b.defineInRange("soundPitch", 1.3, 0.5, 2.0);
        b.pop();

        b.push("vote");
        VOTE_AREA_FROM = pos(b, "areaFrom", "68 8 13", "Esquina 1 de la zona que se abre/cierra con barrier");
        VOTE_AREA_TO = pos(b, "areaTo", "41 5 67", "Esquina 2 de esa zona");
        VOTE_CLOSED_BLOCK = b.comment("Bloque que cierra la zona").define("closedBlock", "minecraft:barrier");
        VOTE_OPEN_BLOCK = b.comment("Bloque que queda cuando la zona esta abierta").define("openBlock", "minecraft:structure_void");
        VOTE_HALL_TEAM = b.comment("Al iniciar la votacion se teletransporta a los de este team (vacio = nadie)")
                .define("hallTeam", "nametag");
        VOTE_HALL_POS = pos(b, "hallPos", "55.03 6 22.95", "Donde se teletransportan al iniciar");
        VOTE_X_TP = pos(b, "xTeleport", "62 6 50", "A donde va el jugador que vota X");
        VOTE_O_TP = pos(b, "oTeleport", "47 6 50", "A donde va el jugador que vota circulo");
        VOTE_LIGHT_LEVEL = b.comment("Nivel de la luz que se enciende sobre la cabina al votar")
                .defineInRange("lightLevel", 7, 0, 15);
        VOTE_BOOTH_LIGHT = b.comment("Encender una luz sobre la cabina 1 segundo al votar").define("boothLight", true);
        VOTE_BOOTH_SWAP = b.comment("Si la X y el circulo salen al reves (visto desde el panel), pon true")
                .define("boothSwapSides", false);
        VOTE_PASS_POS = pos(b, "passPos", "55.03 6.58 31.00", "A donde va quien pasa con /meliutils vote pass");
        VOTE_SND_LIGHTS_OFF = b.define("soundLightsOff", "minecraft:sfx.main_lights_off");
        VOTE_SND_LIGHTS_ON = b.define("soundLightsOn", "minecraft:sfx.main_lights_on");
        VOTE_SND_MUSIC = b.define("soundMusic", "minecraft:sfx.votacion");
        VOTE_SND_X = b.define("soundVoteX", "minecraft:sfx.vote_x");
        VOTE_SND_O = b.define("soundVoteO", "minecraft:sfx.vote_o");
        VOTE_SND_PRESTART = b.define("soundPrestart", "minecraft:audio.votacionpre");
        VOTE_NIGHT_VISION = b.comment("Quitar la vision nocturna al iniciar y volver a darla al terminar")
                .define("nightVision", true);
        VOTE_KILL_ITEMS = b.comment("Borrar los items del suelo al terminar la votacion").define("killItemsOnStop", true);
        VOTE_MOVE_ENTITIES = list(b, "moveEntities",
                List.of("595f8f27-853f-40bc-8af5-5b1fc3ac5913;0;0;-1", "aaaf5334-1011-44d6-b501-602214bf1938;0;0;-1"),
                "Entidades que se mueven al iniciar (y vuelven al terminar). Formato: uuid;dx;dy;dz");
        VOTE_ON_X = list(b, "onVoteX",
                List.of("morpher %player% set extralayer remove parche_o", "morpher %player% set extralayer add parche_x"),
                "Comandos de consola al votar X (%player% = el jugador)");
        VOTE_ON_O = list(b, "onVoteO",
                List.of("morpher %player% set extralayer remove parche_x", "morpher %player% set extralayer add parche_o"),
                "Comandos de consola al votar circulo (%player% = el jugador)");
        VOTE_PRESTART_LINES = list(b, "prestartLines",
                List.of("2;2;atencion jugadores",
                        "2;2;ha llegado la hora de votar",
                        "6;5;votar &cx &fsi deseas parar de jugar",
                        "4;3;votar circulo, si deseas continuar jugando",
                        "3;2;para una votacion democratica",
                        "3;2;no toleraremos actitudes o acciones",
                        "4;1;que interfieran con el proceso de votar"),
                "Subtitulos del prestart. Formato: segundosVisible;segundosHastaElSiguiente;texto (& = colores)");
        b.pop();

        SPEC = b.build();
    }
}
