package com.meliutils;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Team;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Votacion X / circulo: lo que antes hacia ConditionalEvents con /votacion. */
public class VoteManager {
    private static final Logger LOG = LogUtils.getLogger();
    private static int prestartGen = 0;

    // ---------- zona ----------
    public static void setArea(MinecraftServer s, boolean open) {
        ServerLevel lvl = MUtil.level(s);
        BlockPos a = MUtil.blockPos(MeliConfig.VOTE_AREA_FROM.get());
        BlockPos b = MUtil.blockPos(MeliConfig.VOTE_AREA_TO.get());
        BlockState closed = MUtil.state(MeliConfig.VOTE_CLOSED_BLOCK.get());
        BlockState opened = MUtil.state(MeliConfig.VOTE_OPEN_BLOCK.get());
        if (open) MUtil.fillReplace(lvl, a, b, closed.getBlock(), opened);
        else MUtil.fillReplace(lvl, a, b, opened.getBlock(), closed);
    }

    private static void moveEntities(MinecraftServer s, int sign) {
        ServerLevel lvl = MUtil.level(s);
        for (String line : MeliConfig.VOTE_MOVE_ENTITIES.get()) {
            try {
                String[] p = line.split(";");
                UUID id = UUID.fromString(p[0].trim());
                double dx = Double.parseDouble(p[1].trim()) * sign;
                double dy = Double.parseDouble(p[2].trim()) * sign;
                double dz = Double.parseDouble(p[3].trim()) * sign;
                Entity e = lvl.getEntity(id);
                if (e != null) e.moveTo(e.getX() + dx, e.getY() + dy, e.getZ() + dz);
                else LOG.warn("[MeliUtils] no encontre la entidad {} (esta cargada?)", id);
            } catch (Exception ex) {
                LOG.warn("[MeliUtils] moveEntities invalido: {}", line);
            }
        }
    }

    // ---------- comandos ----------
    public static void prestart(MinecraftServer s) {
        int gen = ++prestartGen;
        MUtil.playAll(s, MeliConfig.VOTE_SND_PRESTART.get(), 2f, 1f, SoundSource.AMBIENT);
        long t = 0;
        for (String line : MeliConfig.VOTE_PRESTART_LINES.get()) {
            String[] p = line.split(";", 3);
            if (p.length < 3) continue;
            try {
                final int visible = Integer.parseInt(p[0].trim());
                final int wait = Integer.parseInt(p[1].trim());
                final String text = p[2];
                Scheduler.after(t, () -> {
                    if (gen == prestartGen) MUtil.subtitleAll(s, text, visible);
                });
                t += wait * 20L;
            } catch (NumberFormatException ex) {
                LOG.warn("[MeliUtils] prestartLines invalido: {}", line);
            }
        }
        Scheduler.after(t + 10, () -> {
            if (gen == prestartGen) MUtil.stopSounds(s);
        });
    }

    public static void start(MinecraftServer s) {
        ServerLevel lvl = MUtil.level(s);
        LockData d = LockData.get(s);

        String team = MeliConfig.VOTE_HALL_TEAM.get().trim();
        if (!team.isEmpty()) {
            Vec3 hall = MUtil.vec(MeliConfig.VOTE_HALL_POS.get());
            for (ServerPlayer p : s.getPlayerList().getPlayers()) {
                Team t = p.getTeam();
                if (t != null && t.getName().equals(team)) MUtil.teleport(p, lvl, hall);
            }
        }
        MUtil.playAll(s, MeliConfig.VOTE_SND_LIGHTS_OFF.get(), 10f, 1f, SoundSource.MASTER);
        if (MeliConfig.VOTE_NIGHT_VISION.get()) {
            for (ServerPlayer p : s.getPlayerList().getPlayers()) p.removeEffect(MobEffects.NIGHT_VISION);
        }
        setArea(s, false); // cerrar
        MUtil.playAll(s, MeliConfig.VOTE_SND_MUSIC.get(), 10f, 1f, SoundSource.MASTER);

        d.voteActive = true;
        if (!d.entitiesMoved) {
            moveEntities(s, 1);
            d.entitiesMoved = true;
        }
        d.screenMode = "vote";
        d.setDirty();
        ScreenManager.voteColored = true;
        ScreenManager.refresh(s);
    }

    public static void stop(MinecraftServer s) {
        prestartGen++; // cancela un prestart en curso
        LockData d = LockData.get(s);
        MUtil.stopSounds(s);
        MUtil.playAll(s, MeliConfig.VOTE_SND_LIGHTS_ON.get(), 10f, 1f, SoundSource.MASTER);
        if (MeliConfig.VOTE_NIGHT_VISION.get()) {
            for (ServerPlayer p : s.getPlayerList().getPlayers()) {
                p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1_000_000, 255, false, false));
            }
        }
        setArea(s, true); // abrir
        if (MeliConfig.VOTE_KILL_ITEMS.get()) {
            List<Entity> items = new ArrayList<>();
            for (Entity e : MUtil.level(s).getAllEntities()) if (e instanceof ItemEntity) items.add(e);
            for (Entity e : items) e.discard();
        }
        d.voteActive = false;
        d.votes.clear(); // todos pueden volver a votar; los conteos siguen hasta /reset
        if (d.entitiesMoved) {
            moveEntities(s, -1);
            d.entitiesMoved = false;
        }
        d.screenMode = "players";
        d.setDirty();
        ScreenManager.refresh(s);
    }

    public static void reset(MinecraftServer s) {
        LockData d = LockData.get(s);
        d.votes.clear();
        d.voteO = 0;
        d.voteX = 0;
        d.setDirty();
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            p.removeTag("cross");
            p.removeTag("circle");
        }
        ScreenManager.voteColored = false;
        if ("vote".equals(d.screenMode)) ScreenManager.showVote(s);
    }

    public static void pass(MinecraftServer s, Collection<ServerPlayer> players) {
        ServerLevel lvl = MUtil.level(s);
        Vec3 v = MUtil.vec(MeliConfig.VOTE_PASS_POS.get());
        for (ServerPlayer p : players) MUtil.teleport(p, lvl, v);
    }

    public static String status(MinecraftServer s) {
        LockData d = LockData.get(s);
        return "Votacion: " + (d.voteActive ? "ACTIVA" : "apagada") + ", circulo(O)=" + d.voteO + ", X=" + d.voteX
                + ", han votado=" + d.votes.size();
    }

    // ---------- votar (clic derecho en la cabina) ----------
    public static void onBoothClick(ServerPlayer p, BoothEntity booth, boolean cross) {
        MinecraftServer s = p.server;
        LockData d = LockData.get(s);
        if (!d.voteActive) return;
        ServerLevel lvl = MUtil.level(s);
        if (p.level() != lvl) return;
        if (d.votes.containsKey(p.getUUID())) return; // ya voto

        d.votes.put(p.getUUID(), cross ? 1 : 2);
        if (cross) d.voteX++; else d.voteO++;
        d.setDirty();

        booth.triggerAnim("main", cross ? "x" : "o"); // animacion del boton
        MUtil.playAll(s, cross ? MeliConfig.VOTE_SND_X.get() : MeliConfig.VOTE_SND_O.get(), 10f, 1f, SoundSource.MASTER);

        BlockPos light = BlockPos.containing(booth.getX(), booth.getY() + 2.0, booth.getZ());
        boolean placed = false;
        if (MeliConfig.VOTE_BOOTH_LIGHT.get() && lvl.getBlockState(light).isAir()) {
            lvl.setBlock(light, Blocks.LIGHT.defaultBlockState()
                    .setValue(LightBlock.LEVEL, MeliConfig.VOTE_LIGHT_LEVEL.get()), 3);
            placed = true;
        }

        ScreenManager.voteColored = true;
        if ("vote".equals(d.screenMode)) ScreenManager.showVote(s);

        final boolean lightPlaced = placed;
        // 1 segundo despues: se apaga la luz, el jugador va a su lado y se aplican los comandos y el tag
        Scheduler.after(20, () -> {
            if (lightPlaced && lvl.getBlockState(light).is(Blocks.LIGHT)) lvl.setBlock(light, Blocks.AIR.defaultBlockState(), 3);
            if (p.hasDisconnected()) return;
            Vec3 dest = MUtil.vec(cross ? MeliConfig.VOTE_X_TP.get() : MeliConfig.VOTE_O_TP.get());
            MUtil.teleport(p, lvl, dest);
            MUtil.runCommands(s, cross ? MeliConfig.VOTE_ON_X.get() : MeliConfig.VOTE_ON_O.get(), p);
            p.addTag(cross ? "cross" : "circle");
        });
    }
}
