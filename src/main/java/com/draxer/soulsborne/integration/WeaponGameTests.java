package com.draxer.soulsborne.integration;

import com.draxer.soulsborne.core.WeaponCatalog;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class WeaponGameTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> TESTS =
        DeferredRegister.create(Registries.TEST_FUNCTION, "soulsborne");

    static {
        TESTS.register("weapon_registry", () -> WeaponGameTests::checkRegistry);
    }

    private WeaponGameTests() {}

    public static void register(IEventBus modBus) {
        TESTS.register(modBus);
    }

    private static void checkRegistry(GameTestHelper test) {
        for (var entry : WeaponCatalog.values()) {
            var id = Identifier.fromNamespaceAndPath("soulsborne", entry.id());
            var item = BuiltInRegistries.ITEM.getValue(id);
            test.assertTrue(item instanceof WeaponItem, "Missing registered weapon " + id);
            var stack = new ItemStack(item);
            var range = stack.get(DataComponents.ATTACK_RANGE);
            test.assertTrue(range != null && range.maxReach() == entry.profile().reach(), "Wrong attack range for " + id);
            test.assertTrue(stack.getMaxDamage() == entry.profile().durability(), "Wrong durability for " + id);
            test.assertTrue(stack.getMaxStackSize() == 1, "Weapon must not stack: " + id);
        }
        test.succeed();
    }
}
