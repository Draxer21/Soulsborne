package com.draxer.soulsborne.core;

/** Transient server-owned combat state. All durations use game ticks. */
public final class CombatSession {
    private Combat.Dodge dodge;
    private int elapsed, sprintTicks, attackCooldown;
    public boolean rolling() { return dodge != null; }
    public boolean invulnerable() { return rolling() && dodge.invulnerable(elapsed); }
    public boolean roll(PlayerState state, double weight) {
        if (rolling() || attackCooldown > 0) return false;
        var candidate = Combat.dodge(Combat.load(weight, state.maxLoad()));
        if (candidate == null || !state.spendStamina(candidate.cost())) return false;
        dodge = candidate; elapsed = 0; return true;
    }
    public boolean attack(PlayerState state, int cost) {
        return attack(state, cost, WeaponAttack.LIGHT);
    }
    public boolean attack(PlayerState state, int cost, WeaponAttack attack) {
        if (rolling() || attackCooldown > 0 || !state.spendStamina(attack.staminaCost(cost))) return false;
        attackCooldown = attack.recoveryTicks();
        return true;
    }
    public boolean block(PlayerState state, int cost) {
        return !rolling() && state.spendStamina(cost);
    }
    /** Returns false when sprinting must stop. */
    public boolean sprint(PlayerState state, boolean active, boolean overloaded) {
        if (!active || overloaded || rolling()) { sprintTicks = 0; return !active; }
        if (state.stamina() == 0) return false;
        if (++sprintTicks < 5) return true;
        sprintTicks = 0; return state.spendStamina(3);
    }
    public void tick() {
        if (attackCooldown > 0) attackCooldown--;
        if (rolling() && ++elapsed >= dodge.duration()) { dodge = null; elapsed = 0; }
    }
}
