package com.draxer.soulsborne.integration;

import com.draxer.soulsborne.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import java.util.WeakHashMap;

public final class CombatEvents {
    private CombatEvents() {}
    private static final WeakHashMap<ServerPlayer, CombatSession> SESSIONS = new WeakHashMap<>();
    private static CombatSession session(ServerPlayer p) { return SESSIONS.computeIfAbsent(p, ignored -> new CombatSession()); }
    /** Placeholder weights until individual equipment definitions are registered. */
    public static double weight(ServerPlayer p) {
        double weight = 0;
        for (var slot : net.minecraft.world.entity.EquipmentSlot.values()) {
            if (!p.getItemBySlot(slot).isEmpty()) weight += switch (slot.name()) {
                case "HEAD" -> 4; case "CHEST" -> 12; case "LEGS" -> 8; case "FEET" -> 4;
                case "MAINHAND", "OFFHAND" -> 5; default -> 0;
            };
        }
        return weight;
    }
    public static boolean dodge(ServerPlayer p, String direction) {
        if (!p.isAlive() || p.isSpectator() || p.isPassenger() || !p.onGround() || p.isInWater()) return false;
        var forward = Vec3.directionFromRotation(0, p.getYRot());
        var right = new Vec3(-forward.z, 0, forward.x);
        Vec3 vector = switch (direction) {
            case "forward" -> forward; case "back" -> forward.scale(-1);
            case "right" -> right; case "left" -> right.scale(-1); default -> null;
        };
        if (vector == null) return false;
        var state = PlayerData.read(p); double w = weight(p);
        if (!session(p).roll(state, w)) return false;
        double speed = switch (Combat.load(w,state.maxLoad())) {
            case LIGHT -> 0.95; case MEDIUM -> 0.75; case HEAVY -> 0.45; default -> 0;
        };
        p.setSprinting(false);
        p.setDeltaMovement(vector.scale(speed).add(0, 0.12, 0));
        p.hurtMarked = true;
        PlayerData.write(p,state); return true;
    }
    public static void tick(ServerPlayer p, PlayerState state) {
        var s = session(p); s.tick();
        boolean overloaded = Combat.load(weight(p),state.maxLoad()) == Combat.Load.OVERLOADED;
        if (!s.sprint(state,p.isSprinting(),overloaded)) p.setSprinting(false);
    }
    public static void attack(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || event.isCanceled()) return;
        var state = PlayerData.read(p);
        if (!session(p).attack(state, p.getMainHandItem().isEmpty()? 6 : 10)) event.setCanceled(true);
        else PlayerData.write(p,state);
    }
    public static void damage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        // Only direct entity attacks and projectiles; environmental damage remains active.
        if (session(p).invulnerable() && event.getSource().getEntity()!=null) event.setCanceled(true);
    }
}
