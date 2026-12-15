package com.draxer.soulsborne.integration;

import com.draxer.soulsborne.core.Stat;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import java.util.Locale;

public final class PlayerCommands {
    private PlayerCommands() {}
    public static void register(RegisterCommandsEvent event) {
        var root=Commands.literal("soulsborne");
        root.then(Commands.literal("weapon").executes(ctx -> {
            var player = ctx.getSource().getPlayerOrException();
            if (!(player.getMainHandItem().getItem() instanceof WeaponItem weapon)) {
                player.sendSystemMessage(Component.literal("Equipa un arma de Soulsborne en la mano principal."));
                return 0;
            }
            var profile = weapon.profile();
            var state = PlayerData.read(player);
            player.sendSystemMessage(player.getMainHandItem().getHoverName());
            player.sendSystemMessage(Component.literal(
                "Aguante " + profile.stamina() + " | Carga " + profile.weight()
                    + " | Alcance " + profile.reach() + " | Velocidad " + profile.speed()));
            for (var stat : Stat.values()) {
                Integer required = profile.requirements().get(stat);
                if (required != null) {
                    player.sendSystemMessage(Component.literal(stat.name() + " " + state.stat(stat) + "/" + required
                        + " | Escalado " + profile.scaling().getOrDefault(stat, null)));
                }
            }
            return 1;
        }));
        root.then(Commands.literal("stats").executes(ctx->{
            var p=ctx.getSource().getPlayerOrException(); var s=PlayerData.read(p);
            p.sendSystemMessage(Component.literal("Nivel "+s.level()+" | Almas "+s.souls()+" | Siguiente nivel: "+s.levelCost()));
            for(var stat:Stat.values()) p.sendSystemMessage(Component.literal(stat.name()+": "+s.stat(stat)));
            return 1;
        }));
        var upgrade=Commands.literal("upgrade");
        for(var stat:Stat.values()) upgrade.then(Commands.literal(stat.name().toLowerCase(Locale.ROOT)).executes(ctx->{
            var p=ctx.getSource().getPlayerOrException(); var s=PlayerData.read(p);
            if(!CycleEvents.nearBonfire(p)) {p.sendSystemMessage(Component.literal("Descansa en una hoguera cercana primero."));return 0;}
            if(!s.upgrade(stat)) { p.sendSystemMessage(Component.literal("Almas insuficientes o atributo al máximo.")); return 0; }
            PlayerData.write(p,s); p.sendSystemMessage(Component.literal(stat.name()+" -> "+s.stat(stat))); return 1;
        }));
        root.then(upgrade);
        var dodge=Commands.literal("dodge");
        for(var direction:java.util.List.of("forward","back","left","right"))
            dodge.then(Commands.literal(direction).executes(ctx -> CombatEvents.dodge(ctx.getSource().getPlayerOrException(),direction)?1:0));
        root.then(dodge);
        root.then(Commands.literal("estus").executes(ctx->CycleEvents.drink(ctx.getSource().getPlayerOrException())));
        root.then(Commands.literal("recover").executes(ctx->CycleEvents.recover(ctx.getSource().getPlayerOrException())));
        root.then(Commands.literal("remnant").executes(ctx->{
            var p=ctx.getSource().getPlayerOrException();var r=CycleData.read(p).remnant();
            p.sendSystemMessage(Component.literal(r==null?"No hay almas perdidas.":r.souls()+" almas en "+r.site()));return 1;
        }));
        event.getDispatcher().register(root);
    }
}
