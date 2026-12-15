package com.draxer.soulsborne.integration;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.monster.Monster;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import com.draxer.soulsborne.core.PlayerState;

public final class PlayerEvents {
    private PlayerEvents() {}
    public static void tick(PlayerTickEvent.Post event) {
        if(!(event.getEntity() instanceof ServerPlayer p)||!p.isAlive()) return;
        var state=PlayerData.read(p);
        state.tick();
        CombatEvents.tick(p,state);
        PlayerData.write(p,state);
        if(p.tickCount%20==0) CycleEvents.recover(p);
        if(p.tickCount%5==0) com.draxer.soulsborne.network.Packets.send(p);
    }
    public static void clonePlayer(PlayerEvent.Clone event) {
        if(!(event.getEntity() instanceof ServerPlayer p)) return;
        var state=PlayerData.read(event.getOriginal());
        var original=(ServerPlayer)event.getOriginal();
        var cycle=CycleData.read(original);
        if(event.isWasDeath()) {cycle.death(state,CycleData.site(original,original.blockPosition()));state.rest();}
        CycleData.write(p,cycle);
        PlayerData.write(p,state);
    }
    public static void death(LivingDeathEvent event) {
        if(!(event.getEntity() instanceof Monster mob)) return;
        if(!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        var state=PlayerData.read(player);
        long reward=Math.max(10,Math.min(10000,Math.round(mob.getMaxHealth()*2.5)));
        state.award(reward);
        PlayerData.write(player,state);
    }
    public static void show(ServerPlayer p,PlayerState s) {
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket(Component.literal("Nv. "+s.level()+" | ST "+s.stamina()+"/"+s.maxStamina()+" | FP "+s.focus()+"/"+s.maxFocus()+" | Almas "+s.souls()+" | Estus "+CycleData.read(p).charges())));
    }
}
