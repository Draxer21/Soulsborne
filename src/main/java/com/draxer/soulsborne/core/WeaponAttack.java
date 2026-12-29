package com.draxer.soulsborne.core;

public enum WeaponAttack {
    LIGHT(1, 1, 6),
    HEAVY(1.35, 1.5, 12);

    private final double damageMultiplier;
    private final double staminaMultiplier;
    private final int recoveryTicks;

    WeaponAttack(double damageMultiplier, double staminaMultiplier, int recoveryTicks) {
        this.damageMultiplier = damageMultiplier;
        this.staminaMultiplier = staminaMultiplier;
        this.recoveryTicks = recoveryTicks;
    }

    public static WeaponAttack forInput(boolean crouching, float charge) {
        return crouching && charge >= 1 ? HEAVY : LIGHT;
    }

    public int staminaCost(int baseCost) {
        return (int) Math.ceil(baseCost * staminaMultiplier);
    }

    public double damageMultiplier() {
        return damageMultiplier;
    }

    public int recoveryTicks() {
        return recoveryTicks;
    }
}
