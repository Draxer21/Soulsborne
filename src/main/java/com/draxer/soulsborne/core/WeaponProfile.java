package com.draxer.soulsborne.core;

import java.util.Map;
import java.util.Set;

public record WeaponProfile(
    Category category, Map<DamageType, Double> damage, Map<Stat, Scaling> scaling,
    Map<Stat, Integer> requirements, double weight, int stamina, float reach,
    float speed, int posture, float critical, int durability
) {
    public enum Category {
        DAGGER, STRAIGHT_SWORD, GREATSWORD, COLOSSAL_SWORD, KATANA, SPEAR, AXE, HAMMER
    }

    public enum DamageType { PHYSICAL, MAGIC, FIRE, LIGHTNING, HOLY, DARK }

    public enum Scaling {
        E(0.10), D(0.20), C(0.35), B(0.50), A(0.70), S(0.95);

        private final double coefficient;

        Scaling(double coefficient) {
            this.coefficient = coefficient;
        }

        public double bonus(int level) {
            return coefficient * (level - 10) / 89;
        }
    }

    private static final Set<Stat> WEAPON_STATS =
        Set.of(Stat.STRENGTH, Stat.DEXTERITY, Stat.INTELLIGENCE, Stat.FAITH, Stat.ARCANE);

    public WeaponProfile {
        damage = Map.copyOf(damage);
        scaling = Map.copyOf(scaling);
        requirements = Map.copyOf(requirements);
        if (damage.isEmpty() || damage.values().stream().anyMatch(value -> !Double.isFinite(value) || value <= 0)
            || !Double.isFinite(weight) || weight <= 0 || !Float.isFinite(reach) || reach <= 0
            || !Float.isFinite(speed) || speed <= 0 || !Float.isFinite(critical) || critical <= 0
            || stamina <= 0 || posture <= 0 || durability <= 0
            || !WEAPON_STATS.containsAll(scaling.keySet()) || !WEAPON_STATS.containsAll(requirements.keySet())
            || requirements.values().stream().anyMatch(level -> level < 10 || level > 99)) {
            throw new IllegalArgumentException("Invalid weapon profile");
        }
    }

    public boolean meetsRequirements(PlayerState player) {
        return meetsRequirements(player, false);
    }

    public boolean meetsRequirements(PlayerState player, boolean twoHanded) {
        return requirements.entrySet().stream()
            .allMatch(entry -> effectiveStat(player, entry.getKey(), twoHanded) >= entry.getValue());
    }

    public double baseDamage() {
        return damage.values().stream().mapToDouble(Double::doubleValue).sum();
    }

    public double damage(DamageType type, PlayerState player) {
        return damage(type, player, false);
    }

    public double damage(DamageType type, PlayerState player, boolean twoHanded) {
        double multiplier = 1;
        for (var entry : scaling.entrySet()) {
            if (scalesDamage(entry.getKey(), type)) {
                int level = effectiveStat(player, entry.getKey(), twoHanded);
                multiplier += entry.getValue().bonus(level);
            }
        }
        return damage.getOrDefault(type, 0.0) * multiplier;
    }

    public int staminaCost(boolean twoHanded) {
        return twoHanded ? (int) Math.ceil(stamina * 1.25) : stamina;
    }

    public static int effectiveStat(PlayerState player, Stat stat, boolean twoHanded) {
        int level = player.stat(stat);
        return twoHanded && stat == Stat.STRENGTH ? Math.min(99, level * 3 / 2) : level;
    }

    private static boolean scalesDamage(Stat stat, DamageType type) {
        return switch (stat) {
            case STRENGTH -> type == DamageType.PHYSICAL || type == DamageType.FIRE;
            case DEXTERITY -> type == DamageType.PHYSICAL || type == DamageType.LIGHTNING;
            case INTELLIGENCE -> type == DamageType.MAGIC || type == DamageType.DARK;
            case FAITH -> type == DamageType.HOLY || type == DamageType.FIRE;
            case ARCANE -> type == DamageType.DARK || type == DamageType.PHYSICAL;
            default -> false;
        };
    }
}
