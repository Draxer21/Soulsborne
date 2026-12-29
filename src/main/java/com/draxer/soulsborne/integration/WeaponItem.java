package com.draxer.soulsborne.integration;

import com.draxer.soulsborne.core.PlayerState;
import com.draxer.soulsborne.core.WeaponAffinity;
import com.draxer.soulsborne.core.WeaponAttack;
import com.draxer.soulsborne.core.WeaponProfile;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemAttributeModifiers;

public final class WeaponItem extends Item {
    private static final Identifier REACH = Identifier.fromNamespaceAndPath("soulsborne", "weapon_reach");
    private static final String REINFORCEMENT_KEY = "soulsborne_reinforcement";
    private static final String AFFINITY_KEY = "soulsborne_affinity";
    public static final int MAX_REINFORCEMENT = 5;
    private final WeaponProfile profile;

    public WeaponItem(Properties properties, WeaponProfile profile) {
        super(properties.durability(profile.durability())
            .attributes(ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, modifier(BASE_ATTACK_DAMAGE_ID, profile.baseDamage() - 1),
                    EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, modifier(BASE_ATTACK_SPEED_ID, profile.speed() - 4),
                    EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ENTITY_INTERACTION_RANGE, modifier(REACH, profile.reach() - 3),
                    EquipmentSlotGroup.MAINHAND)
                .build())
            .component(DataComponents.ATTACK_RANGE,
                new AttackRange(0, profile.reach(), 0, profile.reach() + 2, 0, 1)));
        this.profile = profile;
    }

    public WeaponProfile profile() {
        return profile;
    }

    public static int reinforcement(ItemStack stack) {
        var customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData == null) return 0;
        return Math.clamp(customData.copyTag().getIntOr(REINFORCEMENT_KEY, 0), 0, MAX_REINFORCEMENT);
    }

    static WeaponAffinity affinity(ItemStack stack) {
        var customData = stack.get(DataComponents.CUSTOM_DATA);
        return customData == null ? WeaponAffinity.STANDARD
            : WeaponAffinity.fromId(customData.copyTag().getStringOr(AFFINITY_KEY, ""));
    }

    static void setAffinity(ItemStack stack, WeaponAffinity affinity) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            if (affinity == WeaponAffinity.STANDARD) {
                tag.remove(AFFINITY_KEY);
            } else {
                tag.putString(AFFINITY_KEY, affinity.id());
            }
        });
    }

    double damage(WeaponProfile.DamageType type, PlayerState player, boolean twoHanded,
        WeaponAffinity affinity, int reinforcement) {
        return affinity.damage(profile, type, player, twoHanded) * (1 + 0.08 * reinforcement);
    }

    static long reinforcementCost(int current) {
        return 100L * (current + 1);
    }

    static void reinforce(ItemStack stack, int level) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(REINFORCEMENT_KEY, level));
    }

    @Override
    public float getAttackDamageBonus(Entity target, float damage, DamageSource source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) return 0;

        var state = PlayerData.read(player);
        boolean twoHanded = CombatEvents.twoHanded(player);
        var held = player.getMainHandItem();
        var affinity = affinity(held);
        int reinforcement = reinforcement(held);
        double total = 0;
        for (var type : WeaponProfile.DamageType.values()) {
            double channelDamage = damage(type, state, twoHanded, affinity, reinforcement);
            if (channelDamage > 0) {
                total += channelDamage * WeaponResistances.multiplier(target, type);
            }
        }
        float charge = player.getAttackStrengthScale(0.5f);
        var attack = WeaponAttack.forInput(player.isShiftKeyDown(), charge);
        double strikeMultiplier = attack.damageMultiplier() * WeaponCombos.multiplier(player, target);
        double extra = total * strikeMultiplier * WeaponPosture.multiplier(player, target) - profile.baseDamage();
        return (float) (extra * (0.2 + 0.8 * charge * charge));
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, EquipmentSlot.MAINHAND);
    }

    private static AttributeModifier modifier(Identifier id, double value) {
        return new AttributeModifier(id, value, AttributeModifier.Operation.ADD_VALUE);
    }
}
