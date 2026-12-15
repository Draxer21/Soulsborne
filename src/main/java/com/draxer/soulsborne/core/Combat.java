package com.draxer.soulsborne.core;
public final class Combat {
    private Combat() {}
    public enum Load { LIGHT, MEDIUM, HEAVY, OVERLOADED }
    public record Dodge(int cost,int duration,int invulnerableFrom,int invulnerableUntil) {
        public boolean invulnerable(int elapsed) { return elapsed>=invulnerableFrom && elapsed<invulnerableUntil; }
    }
    public static Load load(double weight,double capacity) {
        if(!Double.isFinite(weight)||!Double.isFinite(capacity)||weight<0||capacity<=0) throw new IllegalArgumentException();
        double r=weight/capacity;
        return r<.3?Load.LIGHT:r<.7?Load.MEDIUM:r<1?Load.HEAVY:Load.OVERLOADED;
    }
    public static Dodge dodge(Load load) { return switch(load) {
        case LIGHT -> new Dodge(15,12,1,8);
        case MEDIUM -> new Dodge(20,15,2,9);
        case HEAVY -> new Dodge(30,22,3,7);
        case OVERLOADED -> null;
    }; }
    public static final class Posture {
        private final double max;
        private double damage;
        private int delay;
        public Posture(double max) { if(!Double.isFinite(max)||max<=0) throw new IllegalArgumentException(); this.max=max; }
        public boolean hit(double amount) { if(!Double.isFinite(amount)||amount<0) throw new IllegalArgumentException(); damage+=amount; delay=60; if(damage>=max){damage=0;return true;}return false; }
        public void tick() { if(delay>0) delay--; else damage=Math.max(0,damage-max/100); }
        public double fraction() { return damage/max; }
    }
}
