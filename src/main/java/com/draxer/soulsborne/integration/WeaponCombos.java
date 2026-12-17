package com.draxer.soulsborne.integration;

import com.draxer.soulsborne.core.WeaponAttack;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

public final class WeaponCombos {
    private static final double FINISHER_MULTIPLIER = 1.25;
    private static final int FINISHER = 3;
    private static final int FOLLOW_UP_TICKS = 12;
    private static final WeakHashMap<ServerPlayer, Strike> STRIKES = new WeakHashMap<>();

    private record Strike(ItemStack weapon, UUID target, int step, int tick, int window, boolean confirmed) {
        boolean matches(ServerPlayer player, Entity entity) {
            return weapon == player.getMainHandItem() && target.equals(entity.getUUID());
        }

        boolean pendingFor(ServerPlayer player, Entity entity) {
            return !confirmed && tick == player.tickCount && matches(player, entity);
        }
    }

    private WeaponCombos() {}

    static void begin(ServerPlayer player, Entity target, WeaponAttack attack) {
        var previous = STRIKES.remove(player);
        var stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof WeaponItem weapon)
            || attack != WeaponAttack.LIGHT || player.getAttackStrengthScale(0.5f) < 1) return;

        int step = 1;
        if (previous != null && previous.confirmed() && previous.matches(player, target)
            && player.tickCount - previous.tick() <= previous.window()) {
            step = previous.step() + 1;
        }
        int window = (int) Math.ceil(20 / weapon.profile().speed()) + FOLLOW_UP_TICKS;
        STRIKES.put(player, new Strike(stack, target.getUUID(), step, player.tickCount, window, false));
    }

    static double multiplier(ServerPlayer player, Entity target) {
        var strike = STRIKES.get(player);
        return strike != null && strike.step() == FINISHER && strike.pendingFor(player, target)
            ? FINISHER_MULTIPLIER : 1;
    }

    public static void confirm(LivingDamageEvent.Post event) {
        var source = event.getSource();
        if (!(source.getDirectEntity() instanceof ServerPlayer player) || !source.is(DamageTypes.PLAYER_ATTACK)
            || event.getHealthDamage() <= 0) return;

        var strike = STRIKES.get(player);
        if (strike == null || !strike.pendingFor(player, event.getEntity())) return;

        if (strike.step() == FINISHER) {
            STRIKES.remove(player);
        } else {
            STRIKES.put(player, new Strike(strike.weapon(), strike.target(), strike.step(), strike.tick(),
                strike.window(), true));
        }
    }

    static void clear(ServerPlayer player) {
        STRIKES.remove(player);
    }

    static void tick(ServerPlayer player) {
        var strike = STRIKES.get(player);
        if (strike == null) return;
        int age = player.tickCount - strike.tick();
        if (strike.weapon() != player.getMainHandItem() || age > (strike.confirmed() ? strike.window() : 0)) {
            clear(player);
        }
    }
}
