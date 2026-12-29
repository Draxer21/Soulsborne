package com.draxer.soulsborne.integration;

import com.draxer.soulsborne.core.WeaponCatalog;
import java.util.Arrays;
import java.util.List;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class WeaponItems {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("soulsborne");
    private static final List<DeferredItem<WeaponItem>> WEAPONS = Arrays.stream(WeaponCatalog.values())
        .map(weapon -> ITEMS.registerItem(weapon.id(), properties -> new WeaponItem(properties, weapon.profile())))
        .toList();

    private WeaponItems() {}

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        modBus.addListener(WeaponItems::addToCombatTab);
    }

    private static void addToCombatTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(CreativeModeTabs.COMBAT)) {
            for (var weapon : WEAPONS) event.accept(weapon.get());
        }
    }
}
