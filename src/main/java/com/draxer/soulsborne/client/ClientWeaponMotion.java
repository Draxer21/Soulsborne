package com.draxer.soulsborne.client;

import com.draxer.soulsborne.core.WeaponMotion;
import com.draxer.soulsborne.integration.WeaponItem;
import com.draxer.soulsborne.network.Packets;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

@EventBusSubscriber(modid = "soulsborne", value = Dist.CLIENT)
public final class ClientWeaponMotion {
    private record Playback(WeaponMotion motion, long started) {}

    private static final Map<Integer, Playback> SWINGS = new HashMap<>();
    private static ClientLevel level;

    private ClientWeaponMotion() {}

    static void receive(Packets.AttackMotion payload) {
        refreshLevel();
        if (level != null) SWINGS.put(payload.entityId(), new Playback(payload.motion(), level.getGameTime()));
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        refreshLevel();
        if (level != null) {
            long now = level.getGameTime();
            SWINGS.values().removeIf(swing -> now - swing.started() >= swing.motion().duration());
        }
    }

    @SubscribeEvent
    public static void register(RegisterRenderStateModifiersEvent event) {
        event.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override
            public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) {
                var swing = SWINGS.get(avatar.getId());
                if (swing == null || level != avatar.level() || avatar.isUsingItem()
                    || !(avatar.getMainHandItem().getItem() instanceof WeaponItem)) return;

                float partialTick = Math.clamp(state.ageInTicks - avatar.tickCount, 0, 1);
                float elapsed = level.getGameTime() - swing.started() + partialTick;
                if (elapsed >= swing.motion().duration()) return;

                var pose = swing.motion().sample(elapsed);
                float turn = state.mainArm == HumanoidArm.RIGHT ? pose.torsoYaw() : -pose.torsoYaw();
                state.attackArm = state.mainArm;
                state.attackTime = pose.swing();
                state.bodyRot += turn;
                state.yRot -= turn;
            }
        });
    }

    private static void refreshLevel() {
        var current = Minecraft.getInstance().level;
        if (current != level) {
            level = current;
            SWINGS.clear();
        }
    }
}
