package com.meliutils;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.mojang.logging.LogUtils;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public class ServerEvents {

    // =====================================================================
    //  COMANDOS:  /meliutils ...   (alias: /meli ...)
    // =====================================================================
    @SubscribeEvent
    public void onCommands(RegisterCommandsEvent e) {
        CommandDispatcher<CommandSourceStack> d = e.getDispatcher();
        LiteralCommandNode<CommandSourceStack> root = d.register(Commands.literal("meliutils")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("ragelock")
                        .then(Commands.literal("on")
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(c -> setLock(c, true))))
                        .then(Commands.literal("off")
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(c -> setLock(c, false))))
                        .then(Commands.literal("list").executes(this::listLocks)))
                .then(Commands.literal("scan")
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(this::scan)))
                .then(Commands.literal("keywords").executes(this::keywords))
                .then(Commands.literal("mods")
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(this::mods)))
                .then(Commands.literal("window")
                        .then(Commands.literal("on").executes(c -> setWatch(c, true)))
                        .then(Commands.literal("off").executes(c -> setWatch(c, false))))
                .then(screenTree())
                .then(voteTree()));
        d.register(Commands.literal("meli").requires(s -> s.hasPermission(2)).redirect(root));
    }

    private LiteralArgumentBuilder<CommandSourceStack> screenTree() {
        return Commands.literal("screen")
                .then(Commands.literal("mode")
                        .then(Commands.literal("players").executes(c -> screenMode(c, "players")))
                        .then(Commands.literal("vote").executes(c -> screenMode(c, "vote")))
                        .then(Commands.literal("off").executes(c -> screenMode(c, "off"))))
                .then(Commands.literal("auto")
                        .then(Commands.literal("on").executes(c -> screenAuto(c, true)))
                        .then(Commands.literal("off").executes(c -> screenAuto(c, false))))
                .then(Commands.literal("set")
                        .then(Commands.argument("numero", IntegerArgumentType.integer(0, 999))
                                .executes(c -> screenSet(c, false))))
                .then(Commands.literal("roll")
                        .then(Commands.argument("numero", IntegerArgumentType.integer(0, 999))
                                .executes(c -> screenSet(c, true))))
                .then(Commands.literal("text")
                        .then(Commands.argument("izq", StringArgumentType.word())
                                .then(Commands.argument("centro", StringArgumentType.word())
                                        .then(Commands.argument("der", StringArgumentType.word())
                                                .executes(this::screenText)))))
                .then(Commands.literal("refresh").executes(this::screenRefresh))
                .then(Commands.literal("status").executes(this::screenStatus));
    }

    private LiteralArgumentBuilder<CommandSourceStack> voteTree() {
        return Commands.literal("vote")
                .then(Commands.literal("open").executes(c -> vote(c, "open")))
                .then(Commands.literal("close").executes(c -> vote(c, "close")))
                .then(Commands.literal("prestart").executes(c -> vote(c, "prestart")))
                .then(Commands.literal("start").executes(c -> vote(c, "start")))
                .then(Commands.literal("stop").executes(c -> vote(c, "stop")))
                .then(Commands.literal("reset").executes(c -> vote(c, "reset")))
                .then(Commands.literal("status").executes(c -> vote(c, "status")))
                .then(Commands.literal("booth")
                        .then(Commands.literal("place").executes(this::boothPlace))
                        .then(Commands.literal("remove").executes(this::boothRemove))
                        .then(Commands.literal("list").executes(this::boothList)))
                .then(Commands.literal("pass")
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(this::votePass)));
    }

    private static boolean coreOff(CommandContext<CommandSourceStack> c) {
        if (CoreApi.ok()) return false;
        c.getSource().sendFailure(Component.literal("MeliUtils esta desactivado: falta MeliCore en el servidor."));
        return true;
    }

    private static void say(CommandContext<CommandSourceStack> c, String msg, boolean log) {
        c.getSource().sendSuccess(() -> Component.literal(msg), log);
    }

    // ---------- ragelock ----------
    private int setLock(CommandContext<CommandSourceStack> c, boolean value) throws CommandSyntaxException {
        if (coreOff(c)) return 0;
        Collection<ServerPlayer> players = EntityArgument.getPlayers(c, "targets");
        LockData data = LockData.get(c.getSource().getServer());
        for (ServerPlayer p : players) {
            data.set(p.getUUID(), value);
            Net.CH.send(PacketDistributor.PLAYER.with(() -> p), new LockPacket(value));
        }
        say(c, "Ragelock " + (value ? "ACTIVADO" : "DESACTIVADO") + " para " + players.size() + " jugador(es)", true);
        return players.size();
    }

    private int listLocks(CommandContext<CommandSourceStack> c) {
        if (coreOff(c)) return 0;
        MinecraftServer server = c.getSource().getServer();
        LockData data = LockData.get(server);
        StringBuilder sb = new StringBuilder();
        for (UUID id : data.all()) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (sb.length() > 0) sb.append(", ");
            sb.append(p != null ? p.getGameProfile().getName() : id + " (offline)");
        }
        say(c, sb.length() == 0 ? "Nadie tiene ragelock" : "Con ragelock: " + sb, false);
        return data.all().size();
    }

    // ---------- scan / keywords / mods ----------
    private int scan(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        if (coreOff(c)) return 0;
        if (!MeliConfig.ANTICHEAT_ENABLED.get()) {
            c.getSource().sendFailure(Component.literal(
                    "El anticheat esta desactivado en config/meliutils-common.toml (anticheat.enabled)."));
            return 0;
        }
        Collection<ServerPlayer> players = EntityArgument.getPlayers(c, "targets");
        UUID who = c.getSource().getEntity() instanceof ServerPlayer sp ? sp.getUUID() : AntiCheat.CONSOLE;
        for (ServerPlayer p : players) AntiCheat.request(p, who);
        say(c, "Revisando " + players.size() + " jugador(es)... el resultado sale aqui en unos segundos.", false);
        return players.size();
    }

    private int keywords(CommandContext<CommandSourceStack> c) {
        if (coreOff(c)) return 0;
        say(c, "Palabras bloqueadas: " + MeliConfig.KEYWORDS.get(), false);
        return 1;
    }

    private int mods(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        if (coreOff(c)) return 0;
        return ModsCheck.request(c.getSource(), EntityArgument.getPlayer(c, "target"));
    }

    // ---------- window on/off (cada admin para si mismo) ----------
    private int setWatch(CommandContext<CommandSourceStack> c, boolean value) throws CommandSyntaxException {
        if (coreOff(c)) return 0;
        ServerPlayer admin = c.getSource().getPlayerOrException();
        LockData.get(c.getSource().getServer()).setWatcher(admin.getUUID(), value);
        say(c, "Avisos de cambio de ventana " + (value ? "ACTIVADOS" : "DESACTIVADOS") + " para ti", false);
        return 1;
    }

    // ---------- screen ----------
    private int screenMode(CommandContext<CommandSourceStack> c, String mode) {
        if (coreOff(c)) return 0;
        MinecraftServer s = c.getSource().getServer();
        LockData d = LockData.get(s);
        d.screenMode = mode;
        d.setDirty();
        ScreenManager.refresh(s);
        say(c, "Pantalla en modo " + mode, true);
        return 1;
    }

    private int screenAuto(CommandContext<CommandSourceStack> c, boolean on) {
        if (coreOff(c)) return 0;
        MinecraftServer s = c.getSource().getServer();
        LockData d = LockData.get(s);
        d.screenAuto = on;
        if (on && "off".equals(d.screenMode)) d.screenMode = "players";
        d.setDirty();
        ScreenManager.refresh(s);
        say(c, "Contador automatico de jugadores " + (on ? "ACTIVADO (vivos: " + ScreenManager.aliveCount(s) + ")" : "DESACTIVADO"), true);
        return 1;
    }

    private int screenSet(CommandContext<CommandSourceStack> c, boolean roll) {
        if (coreOff(c)) return 0;
        MinecraftServer s = c.getSource().getServer();
        LockData d = LockData.get(s);
        d.screenAuto = false; // un numero manual desactiva el automatico
        d.screenMode = "players";
        d.setDirty();
        int n = IntegerArgumentType.getInteger(c, "numero");
        if (roll) ScreenManager.roll(s, n, MeliConfig.SCREEN_ROLL_FRAMES.get());
        else ScreenManager.showNumber(s, n);
        say(c, "Pantalla: " + n + " (contador automatico apagado)", true);
        return 1;
    }

    private int screenText(CommandContext<CommandSourceStack> c) {
        if (coreOff(c)) return 0;
        MinecraftServer s = c.getSource().getServer();
        LockData d = LockData.get(s);
        d.screenAuto = false;
        d.setDirty();
        ScreenManager.setRaw(s, StringArgumentType.getString(c, "izq"),
                StringArgumentType.getString(c, "centro"), StringArgumentType.getString(c, "der"));
        say(c, "Textos de la pantalla actualizados", false);
        return 1;
    }

    private int screenRefresh(CommandContext<CommandSourceStack> c) {
        if (coreOff(c)) return 0;
        ScreenManager.refresh(c.getSource().getServer());
        say(c, "Pantalla redibujada", false);
        return 1;
    }

    private int screenStatus(CommandContext<CommandSourceStack> c) {
        if (coreOff(c)) return 0;
        say(c, ScreenManager.status(c.getSource().getServer()), false);
        return 1;
    }

    // ---------- vote ----------
    private int vote(CommandContext<CommandSourceStack> c, String action) {
        if (coreOff(c)) return 0;
        MinecraftServer s = c.getSource().getServer();
        String msg = switch (action) {
            case "open" -> { VoteManager.setArea(s, true); yield "Zona de votacion ABIERTA"; }
            case "close" -> { VoteManager.setArea(s, false); yield "Zona de votacion CERRADA"; }
            case "prestart" -> { VoteManager.prestart(s); yield "Prestart iniciado"; }
            case "start" -> { VoteManager.start(s); yield "Votacion INICIADA"; }
            case "stop" -> { VoteManager.stop(s); yield "Votacion TERMINADA"; }
            case "reset" -> { VoteManager.reset(s); yield "Votos reiniciados"; }
            default -> VoteManager.status(s);
        };
        say(c, msg, true);
        return 1;
    }

    // ---------- cabina (entidad) ----------
    /** Pone una cabina en el bloque que miras, con el panel de botones mirando hacia ti. */
    private int boothPlace(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        if (coreOff(c)) return 0;
        ServerPlayer p = c.getSource().getPlayerOrException();
        ServerLevel lvl = p.serverLevel();
        HitResult hit = p.pick(6.0, 1.0f, false);
        Vec3 at = (hit instanceof BlockHitResult bhr && hit.getType() == HitResult.Type.BLOCK)
                ? Vec3.atBottomCenterOf(bhr.getBlockPos().relative(bhr.getDirection()))
                : p.position();
        float yaw = Math.round(p.getYRot() / 90f) * 90f;
        BoothEntity booth = ModEntities.BOOTH.get().create(lvl);
        if (booth == null) {
            c.getSource().sendFailure(Component.literal("No se pudo crear la cabina"));
            return 0;
        }
        booth.moveTo(at.x, at.y, at.z, yaw, 0f);
        lvl.addFreshEntity(booth);
        say(c, "Cabina colocada. Visto desde el panel: izquierda = X, derecha = circulo.", true);
        return 1;
    }

    /** Quita la cabina mas cercana (hasta 8 bloques). */
    private int boothRemove(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        if (coreOff(c)) return 0;
        ServerPlayer p = c.getSource().getPlayerOrException();
        List<BoothEntity> near = p.serverLevel().getEntities(ModEntities.BOOTH.get(),
                p.getBoundingBox().inflate(8), e -> true);
        if (near.isEmpty()) {
            c.getSource().sendFailure(Component.literal("No hay cabinas a menos de 8 bloques"));
            return 0;
        }
        near.sort(Comparator.comparingDouble(e -> e.distanceToSqr(p)));
        near.get(0).discard();
        say(c, "Cabina eliminada", true);
        return 1;
    }

    private int boothList(CommandContext<CommandSourceStack> c) {
        if (coreOff(c)) return 0;
        StringBuilder sb = new StringBuilder();
        int n = 0;
        for (ServerLevel lvl : c.getSource().getServer().getAllLevels()) {
            for (Entity e : lvl.getAllEntities()) {
                if (e instanceof BoothEntity) {
                    n++;
                    sb.append("\n- ").append(lvl.dimension().location()).append(" ")
                            .append((int) e.getX()).append(" ").append((int) e.getY()).append(" ").append((int) e.getZ());
                }
            }
        }
        say(c, "Cabinas cargadas: " + n + sb, false);
        return n;
    }

    private int votePass(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        if (coreOff(c)) return 0;
        Collection<ServerPlayer> players = EntityArgument.getPlayers(c, "targets");
        VoteManager.pass(c.getSource().getServer(), players);
        say(c, players.size() + " jugador(es) pasaron", true);
        return players.size();
    }

    // =====================================================================
    //  Texto "Estas en otra ventana"
    // =====================================================================
    public static void sendHud(ServerPlayer p) {
        Net.CH.send(PacketDistributor.PLAYER.with(() -> p), new HudConfigPacket(MeliConfig.WINDOW_TEXT_POSITION.get()));
    }

    public static void broadcastHud(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) sendHud(p);
    }

    // =====================================================================
    //  Eventos
    // =====================================================================
    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        sendHud(p); // el texto de ventana funciona siempre
        if (!CoreApi.ok()) return;
        if (LockData.get(p.server).isLocked(p.getUUID())) {
            Net.CH.send(PacketDistributor.PLAYER.with(() -> p), new LockPacket(true));
        }
        AntiCheat.request(p);
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Scheduler.tick();
        AntiCheat.tick(e.getServer());
        ModsCheck.tick(e.getServer());
        if (CoreApi.ok()) ScreenManager.tick(e.getServer());
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        AntiCheat.forget(p.getUUID());
        ModsCheck.forget(p.getUUID());
        WindowWatch.forget(p.getUUID());
        if (CoreApi.ok() && LockData.get(p.server).isLocked(p.getUUID())) {
            Component msg = Component.literal("[MeliUtils] " + p.getGameProfile().getName()
                    + " se desconecto estando con ragelock.");
            for (ServerPlayer op : p.server.getPlayerList().getPlayers()) {
                if (op.hasPermissions(2)) op.sendSystemMessage(msg);
            }
        }
    }

    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent e) {
        if (!CoreApi.ok()) {
            LogUtils.getLogger().error("[MeliUtils] DESACTIVADO: falta MeliCore en el servidor.");
            return;
        }
        MinecraftServer s = e.getServer();
        Scheduler.after(100, () -> ScreenManager.refresh(s)); // redibuja la pantalla guardada al arrancar
    }

    @SubscribeEvent
    public void onServerStopped(ServerStoppedEvent e) {
        Scheduler.clear();
        ScreenManager.reset();
    }
}
