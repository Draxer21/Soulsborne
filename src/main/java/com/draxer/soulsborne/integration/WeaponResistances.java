package com.draxer.soulsborne.integration;

import com.draxer.soulsborne.core.WeaponProfile.DamageType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

final class WeaponResistances {
    private static final TagKey<EntityType<?>> FIRE_RESISTANT = tag("resists_fire");
    private static final TagKey<EntityType<?>> MAGIC_RESISTANT = tag("resists_magic");
    private static final TagKey<EntityType<?>> DARK_RESISTANT = tag("resists_dark");
    private static final TagKey<EntityType<?>> LIGHTNING_WEAK = tag("weak_to_lightning");
    private static final TagKey<EntityType<?>> HOLY_WEAK = tag("weak_to_holy");

    private WeaponResistances() {}

    static double multiplier(Entity target, DamageType type) {
        var entityType = target.typeHolder();
        return switch (type) {
            case PHYSICAL -> 1;
            case FIRE -> entityType.is(FIRE_RESISTANT) ? 0.35 : 1;
            case MAGIC -> entityType.is(MAGIC_RESISTANT) ? 0.65 : 1;
            case DARK -> entityType.is(DARK_RESISTANT) ? 0.60 : 1;
            case LIGHTNING -> entityType.is(LIGHTNING_WEAK) ? 1.25 : 1;
            case HOLY -> entityType.is(HOLY_WEAK) ? 1.30 : 1;
        };
    }

    private static TagKey<EntityType<?>> tag(String path) {
        return TagKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("soulsborne", path));
    }
}
