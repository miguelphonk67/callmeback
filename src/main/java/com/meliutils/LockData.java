package com.meliutils;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Datos guardados en el mundo: ragelock, avisos de ventana, pantalla y votacion. */
public class LockData extends SavedData {
    private final Set<UUID> locked = new HashSet<>();
    private final Set<UUID> watchers = new HashSet<>();

    // pantalla
    public String screenMode = "off"; // off | players | vote
    public boolean screenAuto = false;

    // votacion
    public boolean voteActive = false;
    public int voteO = 0;
    public int voteX = 0;
    public boolean entitiesMoved = false;
    public final Map<UUID, Integer> votes = new HashMap<>(); // 1 = X, 2 = circulo

    public static LockData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(LockData::load, LockData::new, MeliUtils.MODID);
    }

    public static LockData load(CompoundTag tag) {
        LockData d = new LockData();
        for (Tag t : tag.getList("locked", Tag.TAG_INT_ARRAY)) d.locked.add(NbtUtils.loadUUID(t));
        for (Tag t : tag.getList("watchers", Tag.TAG_INT_ARRAY)) d.watchers.add(NbtUtils.loadUUID(t));
        if (tag.contains("screenMode")) d.screenMode = tag.getString("screenMode");
        d.screenAuto = tag.getBoolean("screenAuto");
        d.voteActive = tag.getBoolean("voteActive");
        d.voteO = tag.getInt("voteO");
        d.voteX = tag.getInt("voteX");
        d.entitiesMoved = tag.getBoolean("entitiesMoved");
        ListTag vl = tag.getList("votes", Tag.TAG_COMPOUND);
        for (int i = 0; i < vl.size(); i++) {
            CompoundTag c = vl.getCompound(i);
            d.votes.put(c.getUUID("id"), c.getInt("v"));
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag l = new ListTag();
        for (UUID id : locked) l.add(NbtUtils.createUUID(id));
        tag.put("locked", l);
        ListTag w = new ListTag();
        for (UUID id : watchers) w.add(NbtUtils.createUUID(id));
        tag.put("watchers", w);
        tag.putString("screenMode", screenMode);
        tag.putBoolean("screenAuto", screenAuto);
        tag.putBoolean("voteActive", voteActive);
        tag.putInt("voteO", voteO);
        tag.putInt("voteX", voteX);
        tag.putBoolean("entitiesMoved", entitiesMoved);
        ListTag vl = new ListTag();
        for (Map.Entry<UUID, Integer> en : votes.entrySet()) {
            CompoundTag c = new CompoundTag();
            c.putUUID("id", en.getKey());
            c.putInt("v", en.getValue());
            vl.add(c);
        }
        tag.put("votes", vl);
        return tag;
    }

    public boolean isLocked(UUID id) { return locked.contains(id); }

    public void set(UUID id, boolean value) {
        if (value ? locked.add(id) : locked.remove(id)) setDirty();
    }

    public Set<UUID> all() { return locked; }

    public void setWatcher(UUID id, boolean value) {
        if (value ? watchers.add(id) : watchers.remove(id)) setDirty();
    }

    public Set<UUID> watchers() { return watchers; }
}
