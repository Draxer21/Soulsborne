package com.draxer.soulsborne.integration;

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
import net.minecraft.world.item.component.ItemAttributeModifiers;

public final class WeaponItem extends Item {
    private static final Identifier REACH = Identifier.fromNamespaceAndPath("soulsborne", "weapon_reach");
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

    @Override
    public float getAttackDamageBonus(Entity target, float damage, DamageSource source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) return 0;

        var state = PlayerData.read(player);
        double extra = 0;
        for (var type : profile.damage().keySet()) {
            extra += profile.damage(type, state) - profile.damage().get(type);
        }
        float charge = player.getAttackStrengthScale(0.5f);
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
