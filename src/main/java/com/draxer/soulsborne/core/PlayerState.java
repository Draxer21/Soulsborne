package com.draxer.soulsborne.core;
import java.util.EnumMap;
import java.util.Map;
public final class PlayerState {
    private final EnumMap<Stat,Integer> stats = new EnumMap<>(Stat.class);
    private long souls;
    private int stamina, focus, regenDelay;
    public PlayerState() { for (Stat s : Stat.values()) stats.put(s,10); stamina=maxStamina(); focus=maxFocus(); }
    public int stat(Stat s) { return stats.get(s); }
    public Map<Stat,Integer> stats() { return Map.copyOf(stats); }
    public int level() { return 1 + stats.values().stream().mapToInt(v -> v-10).sum(); }
    public int maxStamina() { return 80 + 2*stat(Stat.ENDURANCE); }
    public int maxFocus() { return 30 + 3*stat(Stat.MIND); }
    public double maxHealth() { return 20 + (stat(Stat.VIGOR)-10)*0.5; }
    public double maxLoad() { return 30 + 2*stat(Stat.VITALITY); }
    public int stamina() { return stamina; }
    public int focus() { return focus; }
    public long souls() { return souls; }
    public long levelCost() { long l=level(); return 100+15*l*l; }
    public void award(long amount) { if(amount<0) throw new IllegalArgumentException(); souls=amount>Long.MAX_VALUE-souls?Long.MAX_VALUE:souls+amount; }
    public long dropSouls() { long amount=souls; souls=0; return amount; }
    public boolean spendSouls(long amount) {
        if (amount < 0 || souls < amount) return false;
        souls -= amount;
        return true;
    }
    public boolean upgrade(Stat stat) { if(stat(stat)>=99 || !spendSouls(levelCost())) return false; stats.merge(stat,1,Integer::sum); return true; }
    public boolean spendStamina(int amount) { if(amount<0 || stamina<amount) return false; stamina-=amount; regenDelay=20; return true; }
    public boolean spendFocus(int amount) { if(amount<0 || focus<amount) return false; focus-=amount; return true; }
    public void tick() { if(regenDelay>0) regenDelay--; else stamina=Math.min(maxStamina(),stamina+2); }
    public record Snapshot(Map<Stat,Integer> stats,long souls,int stamina,int focus,int regenDelay) {
        public Snapshot { stats=Map.copyOf(stats); }
    }
    public Snapshot snapshot() { return new Snapshot(stats,souls,stamina,focus,regenDelay); }
    public static PlayerState restore(Snapshot data) {
        var p=new PlayerState();
        for(var stat:Stat.values()) p.stats.put(stat,Math.max(10,Math.min(99,data.stats().getOrDefault(stat,10))));
        p.souls=Math.max(0,data.souls());
        p.stamina=Math.max(0,Math.min(p.maxStamina(),data.stamina()));
        p.focus=Math.max(0,Math.min(p.maxFocus(),data.focus()));
        p.regenDelay=Math.max(0,Math.min(20,data.regenDelay()));
        return p;
    }
    public void rest() { stamina=maxStamina(); focus=maxFocus(); regenDelay=0; }
}
