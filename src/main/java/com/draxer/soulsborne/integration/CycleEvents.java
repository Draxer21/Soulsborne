package com.draxer.soulsborne.integration;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
public final class CycleEvents {
    private CycleEvents(){}
    public static boolean lit(ServerPlayer p,BlockPos pos){
        var b=p.level().getBlockState(pos);
        return (b.is(Blocks.CAMPFIRE)||b.is(Blocks.SOUL_CAMPFIRE)) && b.getValue(CampfireBlock.LIT);
    }
    public static boolean nearBonfire(ServerPlayer p){
        var checkpoint=CycleData.read(p).checkpoint();
        if(checkpoint==null||!checkpoint.near(CycleData.site(p,p.blockPosition()),4))return false;
        return lit(p,new BlockPos(checkpoint.x(),checkpoint.y(),checkpoint.z()));
    }
    public static void interact(PlayerInteractEvent.RightClickBlock e){
        if(!(e.getEntity() instanceof ServerPlayer p)||e.getHand()!=InteractionHand.MAIN_HAND||!p.isShiftKeyDown()||!p.getMainHandItem().isEmpty()||!lit(p,e.getPos()))return;
        var state=PlayerData.read(p);var cycle=CycleData.read(p);
        cycle.rest(state,CycleData.site(p,e.getPos()));p.setHealth(p.getMaxHealth());
        PlayerData.write(p,state);CycleData.write(p,cycle);
        p.sendSystemMessage(Component.literal("Hoguera: recursos y Estus restaurados."));
        e.setCancellationResult(InteractionResult.SUCCESS);e.setCanceled(true);
    }
    public static int drink(ServerPlayer p){
        if (!p.isAlive() || p.isSpectator()) return 0;
        var cycle = CycleData.read(p);
        float healthBefore = p.getHealth();
        if (healthBefore >= p.getMaxHealth() || cycle.charges() == 0) return 0;

        p.heal(8);
        if (!cycle.drink(p.getHealth() > healthBefore)) return 0;
        CycleData.write(p, cycle);
        p.sendSystemMessage(Component.literal("Estus: " + cycle.charges()));
        return 1;
    }
    public static int recover(ServerPlayer p){
        if(!p.isAlive())return 0;
        var cycle=CycleData.read(p);var state=PlayerData.read(p);
        long n=cycle.recover(state,CycleData.site(p,p.blockPosition()));
        if(n==0)return 0;
        PlayerData.write(p,state);CycleData.write(p,cycle);
        p.sendSystemMessage(Component.literal("Almas recuperadas: "+n));return 1;
    }
}
