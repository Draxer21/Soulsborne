package com.draxer.soulsborne.integration;

import com.draxer.soulsborne.core.Combat;
import com.draxer.soulsborne.core.WeaponAttack;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

public final class WeaponPosture {
    private static final int BREAK_TICKS = 30;
    private static final double OPEN_GUARD_MULTIPLIER = 1.20;
    private static final double RIPOSTE_MULTIPLIER = 1.50;
    private static final int FULL_RECOVERY_TICKS = 160;
    private static final WeakHashMap<Mob, Guard> GUARDS = new WeakHashMap<>();
    private static final WeakHashMap<ServerPlayer, Strike> STRIKES = new WeakHashMap<>();

    private record Strike(ItemStack weapon, UUID target, int tick, double postureDamage, boolean heavy) {
        boolean matches(ServerPlayer player, Entity entity) {
            return weapon == player.getMainHandItem() && tick == player.tickCount && target.equals(entity.getUUID());
        }
    }

    private static final class Guard {
        final Combat.Posture posture;
        int lastTick;
        int breakTicks;

        Guard(Mob target) {
            posture = new Combat.Posture(12 + 0.40 * target.getMaxHealth());
            lastTick = target.tickCount;
        }

        void advance(int tick) {
            int elapsed = Math.min(FULL_RECOVERY_TICKS, Math.max(0, tick - lastTick));
            lastTick = tick;
            int recovering = Math.min(elapsed, breakTicks);
            breakTicks -= recovering;
            for (int i = recovering; i < elapsed && posture.fraction() > 0; i++) posture.tick();
        }
    }

    private WeaponPosture() {}

    static void begin(ServerPlayer player, Entity target, WeaponAttack attack) {
        STRIKES.remove(player);
        var stack = player.getMainHandItem();
        if (!(target instanceof Mob) || !(stack.getItem() instanceof WeaponItem weapon)) return;

        float charge = player.getAttackStrengthScale(0.5f);
        double strength = attack == WeaponAttack.HEAVY ? 1.75 : 0.2 + 0.8 * charge * charge;
        STRIKES.put(player, new Strike(stack, target.getUUID(), player.tickCount,
            weapon.profile().posture() * strength, attack == WeaponAttack.HEAVY));
    }

    public static void confirm(LivingDamageEvent.Post event) {
        var source = event.getSource();
        if (!(event.getEntity() instanceof Mob target) || !(source.getDirectEntity() instanceof ServerPlayer player)
            || !source.is(DamageTypes.PLAYER_ATTACK)) return;

        var strike = STRIKES.get(player);
        if (strike == null || !strike.matches(player, target)) return;
        STRIKES.remove(player);
        if (event.getHealthDamage() <= 0) return;

        var guard = GUARDS.get(target);
        if (guard != null) {
            guard.advance(target.tickCount);
            if (guard.breakTicks > 0) {
                if (strike.heavy()) guard.breakTicks = 0;
                return;
            }
        }
        if (!target.isAlive()) return;
        if (guard == null) {
            guard = new Guard(target);
            GUARDS.put(target, guard);
        }
        if (guard.posture.hit(strike.postureDamage())) {
            guard.breakTicks = BREAK_TICKS;
            player.connection.send(new ClientboundSetActionBarTextPacket(
                Component.translatable("message.soulsborne.posture_broken", target.getDisplayName())));
        }
    }

    static double multiplier(ServerPlayer player, Entity target) {
        if (!(target instanceof Mob mob)) return 1;
        var guard = GUARDS.get(mob);
        if (guard == null) return 1;
        guard.advance(mob.tickCount);
        if (guard.breakTicks == 0) return 1;

        var strike = STRIKES.get(player);
        return strike != null && strike.heavy() && strike.matches(player, target)
            ? RIPOSTE_MULTIPLIER : OPEN_GUARD_MULTIPLIER;
    }
}
