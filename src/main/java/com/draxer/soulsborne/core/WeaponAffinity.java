package com.draxer.soulsborne.core;

import com.draxer.soulsborne.core.WeaponProfile.DamageType;
import java.util.Locale;

public enum WeaponAffinity {
    STANDARD(DamageType.PHYSICAL, Stat.STRENGTH, 0),
    MAGIC(DamageType.MAGIC, Stat.INTELLIGENCE, 150),
    FIRE(DamageType.FIRE, Stat.FAITH, 150),
    LIGHTNING(DamageType.LIGHTNING, Stat.DEXTERITY, 150),
    HOLY(DamageType.HOLY, Stat.FAITH, 150),
    DARK(DamageType.DARK, Stat.ARCANE, 150);

    private static final double CONVERTED_SHARE = 0.35;
    private static final double CONVERSION_EFFICIENCY = 0.90;
    private final DamageType channel;
    private final Stat scalingStat;
    private final int cost;

    WeaponAffinity(DamageType channel, Stat scalingStat, int cost) {
        this.channel = channel;
        this.scalingStat = scalingStat;
        this.cost = cost;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public int cost() {
        return cost;
    }

    public static WeaponAffinity fromId(String id) {
        for (var affinity : values()) {
            if (affinity.id().equals(id)) return affinity;
        }
        return STANDARD;
    }

    public double damage(WeaponProfile profile, DamageType type, PlayerState player, boolean twoHanded) {
        double nativeDamage = profile.damage(type, player, twoHanded);
        if (this == STANDARD) return nativeDamage;
        if (type == DamageType.PHYSICAL) return nativeDamage * (1 - CONVERTED_SHARE);
        if (type != channel) return nativeDamage;

        double physicalBase = profile.damage().getOrDefault(DamageType.PHYSICAL, 0.0);
        double scaling = WeaponProfile.Scaling.B.bonus(player.stat(scalingStat));
        return nativeDamage + physicalBase * CONVERTED_SHARE * CONVERSION_EFFICIENCY * (1 + scaling);
    }
}
