package com.draxer.soulsborne;
import net.neoforged.fml.common.Mod;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import com.draxer.soulsborne.integration.*;
@Mod("soulsborne")
public final class Soulsborne {
    public Soulsborne(net.neoforged.bus.api.IEventBus modBus) {
        WeaponItems.register(modBus);
        WeaponGameTests.register(modBus);
        modBus.addListener(com.draxer.soulsborne.network.Packets::register);
        NeoForge.EVENT_BUS.addListener(PlayerEvents::tick);
        NeoForge.EVENT_BUS.addListener(CycleEvents::interact);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, CombatEvents::attack);
        NeoForge.EVENT_BUS.addListener(CombatEvents::critical);
        NeoForge.EVENT_BUS.addListener(CombatEvents::damage);
        NeoForge.EVENT_BUS.addListener(WeaponCombos::confirm);
        NeoForge.EVENT_BUS.addListener(WeaponPosture::confirm);
        NeoForge.EVENT_BUS.addListener(PlayerEvents::clonePlayer);
        NeoForge.EVENT_BUS.addListener(PlayerEvents::death);
        NeoForge.EVENT_BUS.addListener(PlayerCommands::register);
    }
}
