package com.draxer.soulsborne.integration;

import com.draxer.soulsborne.core.*;
import com.draxer.soulsborne.network.Packets;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import java.util.WeakHashMap;

public final class CombatEvents {
    private CombatEvents() {}
    private static final WeakHashMap<ServerPlayer, CombatSession> SESSIONS = new WeakHashMap<>();
    private static final WeakHashMap<ServerPlayer, ItemStack> TWO_HANDED = new WeakHashMap<>();
    private static CombatSession session(ServerPlayer p) { return SESSIONS.computeIfAbsent(p, ignored -> new CombatSession()); }

    public static boolean twoHanded(ServerPlayer player) {
        ItemStack held = TWO_HANDED.get(player);
        if (held == null) return false;
        if (held != player.getMainHandItem() || !player.getOffhandItem().isEmpty()) {
            TWO_HANDED.remove(player);
            return false;
        }
        return true;
    }

    public static boolean toggleGrip(ServerPlayer player) {
        if (twoHanded(player)) {
            TWO_HANDED.remove(player);
            return false;
        }
        if (!(player.getMainHandItem().getItem() instanceof WeaponItem) || !player.getOffhandItem().isEmpty()) return false;
        TWO_HANDED.put(player, player.getMainHandItem());
        return true;
    }
    /** Placeholder weights until individual equipment definitions are registered. */
    public static double weight(ServerPlayer p) {
        double weight = 0;
        for (var slot : net.minecraft.world.entity.EquipmentSlot.values()) {
            var stack = p.getItemBySlot(slot);
            if (!stack.isEmpty()) weight += switch (slot.name()) {
                case "HEAD" -> 4; case "CHEST" -> 12; case "LEGS" -> 8; case "FEET" -> 4;
                case "MAINHAND", "OFFHAND" -> stack.getItem() instanceof WeaponItem weapon ? weapon.profile().weight() : 5;
                default -> 0;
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
        WeaponCombos.clear(p);
        p.setSprinting(false);
        p.setDeltaMovement(vector.scale(speed).add(0, 0.12, 0));
        p.hurtMarked = true;
        PlayerData.write(p,state); return true;
    }
    public static void tick(ServerPlayer p, PlayerState state) {
        twoHanded(p);
        WeaponCombos.tick(p);
        var s = session(p); s.tick();
        boolean overloaded = Combat.load(weight(p),state.maxLoad()) == Combat.Load.OVERLOADED;
        if (!s.sprint(state,p.isSprinting(),overloaded)) p.setSprinting(false);
    }
    public static void attack(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || event.isCanceled()) return;
        var state = PlayerData.read(p);
        var stack = p.getMainHandItem();
        int cost = stack.isEmpty() ? 6 : 10;
        var attack = WeaponAttack.LIGHT;
        if (stack.getItem() instanceof WeaponItem weapon) {
            if (!event.getTarget().isAttackable()
                || !p.isWithinAttackRange(stack, event.getTarget().getBoundingBox(), 0)) {
                event.setCanceled(true);
                return;
            }
            boolean twoHanded = twoHanded(p);
            if (!p.isCreative() && !weapon.profile().meetsRequirements(state, twoHanded)) {
                p.connection.send(new ClientboundSetActionBarTextPacket(
                    Component.translatable("message.soulsborne.weapon_requirements")));
                event.setCanceled(true);
                return;
            }
            cost = weapon.profile().staminaCost(twoHanded);
            attack = WeaponAttack.forInput(p.isShiftKeyDown(), p.getAttackStrengthScale(0.5f));
        }
        if (!session(p).attack(state, cost, attack)) {
            event.setCanceled(true);
        } else {
            PlayerData.write(p, state);
            WeaponCombos.begin(p, event.getTarget(), attack);
            WeaponPosture.begin(p, event.getTarget(), attack);
            if (stack.getItem() instanceof WeaponItem && !(p instanceof FakePlayer)) {
                var motion = attack == WeaponAttack.HEAVY ? WeaponMotion.HEAVY : WeaponMotion.LIGHT;
                PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new Packets.AttackMotion(p.getId(), motion));
            }
        }
    }

    public static void critical(CriticalHitEvent event) {
        if (event.isCriticalHit() && event.getEntity() instanceof ServerPlayer player
            && player.getMainHandItem().getItem() instanceof WeaponItem weapon) {
            event.setDamageMultiplier(event.getDamageMultiplier() * weapon.profile().critical() / 1.5f);
        }
    }
    public static void damage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        // Only direct entity attacks and projectiles; environmental damage remains active.
        if (session(p).invulnerable() && event.getSource().getEntity()!=null) event.setCanceled(true);
    }
}
