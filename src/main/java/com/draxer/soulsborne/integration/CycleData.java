package com.draxer.soulsborne.integration;
import com.draxer.soulsborne.core.SoulCycle;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.BlockPos;
public final class CycleData {
    private static final String KEY="soulsborne_cycle";
    private CycleData(){}
    public static SoulCycle.Site site(ServerPlayer p,BlockPos pos){
        return new SoulCycle.Site(p.level().dimension().identifier().toString(),pos.getX(),pos.getY(),pos.getZ());
    }
    private static CompoundTag encode(SoulCycle.Site s){
        var t=new CompoundTag();t.putString("dimension",s.dimension());t.putInt("x",s.x());t.putInt("y",s.y());t.putInt("z",s.z());return t;
    }
    private static SoulCycle.Site decode(CompoundTag t){
        return new SoulCycle.Site(t.getStringOr("dimension",""),t.getIntOr("x",0),t.getIntOr("y",0),t.getIntOr("z",0));
    }
    public static SoulCycle read(ServerPlayer p){
        var t=p.getPersistentData().getCompound(KEY).orElse(new CompoundTag());
        var checkpoint=t.getCompound("checkpoint").map(CycleData::decode).orElse(null);
        var remnant=t.getCompound("remnant").map(r->{long n=r.getLongOr("souls",0);return n>0?new SoulCycle.Remnant(decode(r),n):null;}).orElse(null);
        return SoulCycle.restore(remnant,checkpoint,t.getIntOr("charges",SoulCycle.MAX_ESTUS));
    }
    public static void write(ServerPlayer p,SoulCycle cycle){
        var t=new CompoundTag();t.putInt("charges",cycle.charges());
        if(cycle.checkpoint()!=null)t.put("checkpoint",encode(cycle.checkpoint()));
        if(cycle.remnant()!=null){var r=encode(cycle.remnant().site());r.putLong("souls",cycle.remnant().souls());t.put("remnant",r);}
        p.getPersistentData().put(KEY,t);
    }
}
