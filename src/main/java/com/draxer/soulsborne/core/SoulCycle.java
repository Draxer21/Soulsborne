package com.draxer.soulsborne.core;
import java.util.Objects;
/** One recoverable death site per player; persisted independently of RPG stats. */
public final class SoulCycle {
    public record Site(String dimension, int x, int y, int z) {
        public Site { Objects.requireNonNull(dimension); }
        public boolean near(Site other, double radius) {
            if (!dimension.equals(other.dimension)) return false;
            double dx=(double)x-other.x, dy=(double)y-other.y, dz=(double)z-other.z;
            return dx*dx+dy*dy+dz*dz<=radius*radius;
        }
    }
    public record Remnant(Site site,long souls) {
        public Remnant { Objects.requireNonNull(site); if(souls<=0) throw new IllegalArgumentException(); }
    }
    public static final int MAX_ESTUS=3;
    private Remnant remnant;
    private Site checkpoint;
    private int charges=MAX_ESTUS;
    public Remnant remnant(){return remnant;}
    public Site checkpoint(){return checkpoint;}
    public int charges(){return charges;}
    public void death(PlayerState state, Site site){
        long souls=state.dropSouls(); remnant=souls>0?new Remnant(site,souls):null;
    }
    public long recover(PlayerState state, Site current){
        if(remnant==null || !remnant.site().near(current,3)) return 0;
        long amount=remnant.souls(); state.award(amount); remnant=null; return amount;
    }
    public void rest(PlayerState state, Site site){checkpoint=site; charges=MAX_ESTUS; state.rest();}
    public boolean drink(boolean injured){if(!injured || charges<=0)return false; charges--;return true;}
    public static SoulCycle restore(Remnant remnant,Site checkpoint,int charges){
        var cycle=new SoulCycle(); cycle.remnant=remnant; cycle.checkpoint=checkpoint;
        cycle.charges=Math.max(0,Math.min(MAX_ESTUS,charges)); return cycle;
    }
}
