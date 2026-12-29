package com.draxer.soulsborne.integration;

import com.draxer.soulsborne.core.Stat;
import com.draxer.soulsborne.core.WeaponAffinity;
import com.draxer.soulsborne.core.WeaponProfile;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import java.util.Locale;
import java.util.StringJoiner;

public final class PlayerCommands {
    private PlayerCommands() {}
    public static void register(RegisterCommandsEvent event) {
        var root=Commands.literal("soulsborne");
        var weaponCommand = Commands.literal("weapon").executes(ctx -> {
            var player = ctx.getSource().getPlayerOrException();
            if (!(player.getMainHandItem().getItem() instanceof WeaponItem weapon)) {
                player.sendSystemMessage(Component.literal("Equipa un arma de Soulsborne en la mano principal."));
                return 0;
            }
            var profile = weapon.profile();
            var state = PlayerData.read(player);
            boolean twoHanded = CombatEvents.twoHanded(player);
            int level = WeaponItem.reinforcement(player.getMainHandItem());
            player.sendSystemMessage(player.getMainHandItem().getHoverName().copy().append(" +" + level));
            player.sendSystemMessage(Component.literal(
                "Aguante " + profile.staminaCost(twoHanded) + " | Carga " + profile.weight()
                    + " | Alcance " + profile.reach() + " | Velocidad " + profile.speed()));
            var affinity = WeaponItem.affinity(player.getMainHandItem());
            var damage = new StringJoiner(" | ", "Afinidad " + affinity.id() + " | ", "");
            for (var type : WeaponProfile.DamageType.values()) {
                double value = weapon.damage(type, state, twoHanded, affinity, level);
                if (value > 0) damage.add(String.format(Locale.ROOT, "%s %.2f", type, value));
            }
            player.sendSystemMessage(Component.literal(damage.toString()));
            for (var stat : Stat.values()) {
                Integer required = profile.requirements().get(stat);
                if (required != null) {
                    var scaling = profile.scaling().get(stat);
                    player.sendSystemMessage(Component.literal(stat.name() + " "
                        + WeaponProfile.effectiveStat(state, stat, twoHanded) + "/" + required
                        + " | Escalado " + (scaling == null ? "-" : scaling.name())));
                }
            }
            return 1;
        });
        weaponCommand.then(Commands.literal("grip").executes(ctx -> {
            var player = ctx.getSource().getPlayerOrException();
            if (!(player.getMainHandItem().getItem() instanceof WeaponItem) || !player.getOffhandItem().isEmpty()) {
                player.sendSystemMessage(Component.literal("Equipa un arma de Soulsborne y deja libre la mano secundaria."));
                return 0;
            }
            boolean twoHanded = CombatEvents.toggleGrip(player);
            player.sendSystemMessage(Component.literal(twoHanded ? "Agarre a dos manos." : "Agarre a una mano."));
            return 1;
        }));
        weaponCommand.then(Commands.literal("reinforce").executes(ctx -> {
            var player = ctx.getSource().getPlayerOrException();
            var stack = player.getMainHandItem();
            if (!(stack.getItem() instanceof WeaponItem) || !CycleEvents.nearBonfire(player)) {
                player.sendSystemMessage(Component.literal("Equipa un arma de Soulsborne y acércate a tu última hoguera encendida."));
                return 0;
            }
            int level = WeaponItem.reinforcement(stack);
            if (level >= WeaponItem.MAX_REINFORCEMENT) {
                player.sendSystemMessage(Component.literal("El arma ya está reforzada al máximo."));
                return 0;
            }
            var state = PlayerData.read(player);
            long cost = WeaponItem.reinforcementCost(level);
            if (!state.spendSouls(cost)) {
                player.sendSystemMessage(Component.literal("Necesitas " + cost + " almas para reforzar el arma."));
                return 0;
            }
            WeaponItem.reinforce(stack, level + 1);
            PlayerData.write(player, state);
            player.sendSystemMessage(stack.getHoverName().copy().append(" +" + (level + 1) + " | -" + cost + " almas"));
            return 1;
        }));
        var affinityCommand = Commands.literal("affinity");
        for (var affinity : WeaponAffinity.values()) {
            affinityCommand.then(Commands.literal(affinity.id()).executes(ctx -> {
                var player = ctx.getSource().getPlayerOrException();
                var stack = player.getMainHandItem();
                if (!(stack.getItem() instanceof WeaponItem weapon) || !CycleEvents.nearBonfire(player)) {
                    player.sendSystemMessage(Component.literal("Equipa un arma de Soulsborne cerca de tu última hoguera encendida."));
                    return 0;
                }
                if (WeaponItem.affinity(stack) == affinity) {
                    player.sendSystemMessage(Component.literal("El arma ya tiene esa afinidad."));
                    return 0;
                }
                if (affinity != WeaponAffinity.STANDARD
                    && !weapon.profile().damage().containsKey(WeaponProfile.DamageType.PHYSICAL)) {
                    player.sendSystemMessage(Component.literal("El arma necesita daño físico para aplicar esa afinidad."));
                    return 0;
                }
                var state = PlayerData.read(player);
                if (!state.spendSouls(affinity.cost())) {
                    player.sendSystemMessage(Component.literal("Necesitas " + affinity.cost() + " almas para cambiar la afinidad."));
                    return 0;
                }
                WeaponItem.setAffinity(stack, affinity);
                PlayerData.write(player, state);
                player.sendSystemMessage(Component.literal("Afinidad del arma: " + affinity.id()));
                return 1;
            }));
        }
        weaponCommand.then(affinityCommand);
        root.then(weaponCommand);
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
