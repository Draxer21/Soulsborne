package com.draxer.soulsborne.network;
import com.draxer.soulsborne.core.HudState;
import com.draxer.soulsborne.core.WeaponMotion;
import com.draxer.soulsborne.integration.*;
import net.minecraft.resources.Identifier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.WeakHashMap;
public final class Packets {
    public record Action(int code) implements CustomPacketPayload {
        public static final Type<Action> TYPE=new Type<>(Identifier.fromNamespaceAndPath("soulsborne","action"));
        public static final StreamCodec<FriendlyByteBuf,Action> CODEC=StreamCodec.of((b,a)->b.writeVarInt(a.code), b->new Action(b.readVarInt()));
        public Type<Action> type(){return TYPE;}
    }
    public record Status(HudState state) implements CustomPacketPayload {
        public static final Type<Status> TYPE=new Type<>(Identifier.fromNamespaceAndPath("soulsborne","status"));
        public static final StreamCodec<FriendlyByteBuf,Status> CODEC=StreamCodec.of((b,p)->{
            var s=p.state; b.writeFloat(s.health());b.writeFloat(s.maxHealth());b.writeVarInt(s.stamina());b.writeVarInt(s.maxStamina());b.writeVarInt(s.focus());b.writeVarInt(s.maxFocus());b.writeVarLong(s.souls());b.writeVarInt(s.estus());b.writeDouble(s.weight());b.writeDouble(s.capacity());b.writeVarInt(s.level());
        }, b->new Status(new HudState(b.readFloat(),b.readFloat(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarLong(),b.readVarInt(),b.readDouble(),b.readDouble(),b.readVarInt())));
        public Type<Status> type(){return TYPE;}
    }
    public record AttackMotion(int entityId, WeaponMotion motion) implements CustomPacketPayload {
        public static final Type<AttackMotion> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("soulsborne", "attack_motion"));
        public static final StreamCodec<FriendlyByteBuf, AttackMotion> CODEC = StreamCodec.of(
            (buf, value) -> {
                buf.writeVarInt(value.entityId());
                buf.writeBoolean(value.motion() == WeaponMotion.HEAVY);
            },
            buf -> new AttackMotion(buf.readVarInt(), buf.readBoolean() ? WeaponMotion.HEAVY : WeaponMotion.LIGHT)
        );

        @Override
        public Type<AttackMotion> type() {
            return TYPE;
        }
    }

    private static final WeakHashMap<ServerPlayer,Integer> LAST=new WeakHashMap<>();
    public static void register(RegisterPayloadHandlersEvent e){
        var r=e.registrar("2");
        r.playToClient(Status.TYPE,Status.CODEC);
        r.playToClient(AttackMotion.TYPE, AttackMotion.CODEC);
        r.playToServer(Action.TYPE,Action.CODEC,(a,c)->{
            if(!(c.player() instanceof ServerPlayer p)||!p.isAlive()||p.isSpectator()||a.code<0||a.code>4)return;
            Integer last=LAST.get(p);if(last!=null && p.tickCount-last<4)return;
            LAST.put(p,p.tickCount);
            if(a.code==4)CycleEvents.drink(p);else CombatEvents.dodge(p,new String[]{"forward","back","left","right"}[a.code]);
        });
    }
    public static void send(ServerPlayer p){
        var s=PlayerData.read(p);
        PacketDistributor.sendToPlayer(p,new Status(new HudState(p.getHealth(),p.getMaxHealth(),s.stamina(),s.maxStamina(),s.focus(),s.maxFocus(),s.souls(),CycleData.read(p).charges(),CombatEvents.weight(p),s.maxLoad(),s.level())));
    }
}
