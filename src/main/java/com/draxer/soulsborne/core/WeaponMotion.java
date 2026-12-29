package com.draxer.soulsborne.core;

/** Visual timings in client ticks. Combat and hit validation use WeaponAttack. */
public enum WeaponMotion {
    LIGHT(6, 15, 0.30f),
    HEAVY(12, 32, 0.25f);

    public record Pose(float swing, float torsoYaw) {}

    private final int duration;
    private final float turn;
    private final float peak;

    WeaponMotion(int duration, float turn, float peak) {
        this.duration = duration;
        this.turn = turn;
        this.peak = peak;
    }

    public int duration() {
        return duration;
    }

    public Pose sample(float ticks) {
        float phase = Math.clamp(ticks / duration, 0, 1);
        float weight = phase < peak ? phase / peak : (1 - phase) / (1 - peak);
        float yaw = turn * weight * weight * (3 - 2 * weight);
        return new Pose(phase * phase * (3 - 2 * phase), yaw);
    }
}
