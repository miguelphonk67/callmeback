package com.meliutils;

import com.mojang.logging.LogUtils;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;

/** Utilidades compartidas por la pantalla y la votacion. */
public class MUtil {
    private static final Logger LOG = LogUtils.getLogger();

    public static ServerLevel level(MinecraftServer s) {
        ResourceLocation rl = ResourceLocation.tryParse(MeliConfig.DIMENSION.get());
        if (rl != null) {
            ServerLevel l = s.getLevel(ResourceKey.create(Registries.DIMENSION, rl));
            if (l != null) return l;
        }
        return s.overworld();
    }

    public static Vec3 vec(String s) {
        String[] p = s.trim().split("\\s+");
        return new Vec3(Double.parseDouble(p[0]), Double.parseDouble(p[1]), Double.parseDouble(p[2]));
    }

    public static BlockPos blockPos(String s) {
        Vec3 v = vec(s);
        return BlockPos.containing(v.x, v.y, v.z);
    }

    public static BlockState state(String text) {
        try {
            return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), text, false).blockState();
        } catch (Exception e) {
            LOG.error("[MeliUtils] bloque invalido en el config: {}", text);
            return Blocks.AIR.defaultBlockState();
        }
    }

    /** Equivale a /fill desde hasta <nuevo> replace <filtro>. */
    public static void fillReplace(ServerLevel lvl, BlockPos a, BlockPos b, Block filter, BlockState to) {
        List<BlockPos> hit = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(a, b)) {
            if (!lvl.isLoaded(p)) continue;
            if (lvl.getBlockState(p).is(filter)) hit.add(p.immutable());
        }
        for (BlockPos p : hit) lvl.setBlock(p, to, 3);
    }

    /** Equivale a /fill desde hasta <bloque>. */
    public static void fillAll(ServerLevel lvl, BlockPos a, BlockPos b, BlockState to) {
        List<BlockPos> all = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(a, b)) {
            if (lvl.isLoaded(p)) all.add(p.immutable());
        }
        for (BlockPos p : all) lvl.setBlock(p, to, 3);
    }

    /** Reproduce un sonido (de resource pack o vanilla) a todos, en la posicion de cada jugador. */
    public static void playAll(MinecraftServer s, String id, float vol, float pitch, SoundSource src) {
        if (id == null || id.isBlank()) return;
        ResourceLocation rl = ResourceLocation.tryParse(id.trim());
        if (rl == null) return;
        Holder<SoundEvent> h = Holder.direct(SoundEvent.createVariableRangeEvent(rl));
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            p.connection.send(new ClientboundSoundPacket(h, src, p.getX(), p.getY(), p.getZ(), vol, pitch,
                    p.getRandom().nextLong()));
        }
    }

    public static void stopSounds(MinecraftServer s) {
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            p.connection.send(new ClientboundStopSoundPacket(null, null));
        }
    }

    /** Subtitulo grande a todos durante N segundos. */
    public static void subtitleAll(MinecraftServer s, String text, int seconds) {
        Component sub = Component.literal(text.replace('&', '§'));
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            p.connection.send(new ClientboundSetTitlesAnimationPacket(5, Math.max(1, seconds) * 20, 10));
            p.connection.send(new ClientboundSetSubtitleTextPacket(sub));
            p.connection.send(new ClientboundSetTitleTextPacket(Component.empty()));
        }
    }

    public static void teleport(ServerPlayer p, ServerLevel lvl, Vec3 v) {
        p.teleportTo(lvl, v.x, v.y, v.z, p.getYRot(), p.getXRot());
    }

    public static void runCommands(MinecraftServer s, List<? extends String> cmds, ServerPlayer p) {
        for (String c : cmds) {
            String cmd = c.replace("%player%", p.getGameProfile().getName());
            try {
                s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), cmd);
            } catch (Throwable t) {
                LOG.error("[MeliUtils] fallo el comando '{}'", cmd, t);
            }
        }
    }
}
