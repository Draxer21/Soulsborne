package com.draxer.soulsborne.integration;

import com.draxer.soulsborne.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import java.util.EnumMap;

/** Server-owned data, saved inside vanilla player NBT by NeoForge. */
public final class PlayerData {
    private static final String KEY="soulsborne_state";
    private PlayerData() {}
    public static PlayerState read(Player player) {
        var root=player.getPersistentData().getCompound(KEY);
        if(root.isEmpty()) return new PlayerState();
        var tag=root.get();
        var stats=new EnumMap<Stat,Integer>(Stat.class);
        for(var stat:Stat.values()) stats.put(stat,tag.getIntOr(stat.name(),10));
        var baseline=PlayerState.restore(new PlayerState.Snapshot(stats,0,Integer.MAX_VALUE,Integer.MAX_VALUE,0));
        return PlayerState.restore(new PlayerState.Snapshot(stats,tag.getLongOr("souls",0),
            tag.getIntOr("stamina",baseline.maxStamina()),tag.getIntOr("focus",baseline.maxFocus()),tag.getIntOr("regen_delay",0)));
    }
    public static void write(Player player,PlayerState state) {
        var snap=state.snapshot();
        var tag=new CompoundTag();
        tag.putInt("schema",1);
        snap.stats().forEach((stat,value)->tag.putInt(stat.name(),value));
        tag.putLong("souls",snap.souls());
        tag.putInt("stamina",snap.stamina());
        tag.putInt("focus",snap.focus());
        tag.putInt("regen_delay",snap.regenDelay());
        player.getPersistentData().put(KEY,tag);
    }
}
