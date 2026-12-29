package com.draxer.soulsborne.integration;

import com.draxer.soulsborne.core.WeaponAffinity;
import com.draxer.soulsborne.core.WeaponCatalog;
import com.draxer.soulsborne.core.WeaponProfile.DamageType;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class WeaponGameTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> TESTS =
        DeferredRegister.create(Registries.TEST_FUNCTION, "soulsborne");

    static {
        TESTS.register("weapon_registry", () -> WeaponGameTests::checkRegistry);
        TESTS.register("weapon_combat", () -> WeaponGameTests::checkCombat);
        TESTS.register("elemental_resistances", () -> WeaponGameTests::checkElementalResistances);
        TESTS.register("heavy_attack", () -> WeaponGameTests::checkHeavyAttack);
        TESTS.register("light_combo", () -> WeaponGameTests::checkLightCombo);
        TESTS.register("weapon_posture", () -> WeaponGameTests::checkPosture);
    }

    private WeaponGameTests() {}

    public static void register(IEventBus modBus) {
        TESTS.register(modBus);
    }

    private static void checkRegistry(GameTestHelper test) {
        for (var entry : WeaponCatalog.values()) {
            var id = Identifier.fromNamespaceAndPath("soulsborne", entry.id());
            var item = stack(entry).getItem();
            test.assertTrue(item instanceof WeaponItem, "Missing registered weapon " + id);
            var stack = new ItemStack(item);
            var range = stack.get(DataComponents.ATTACK_RANGE);
            test.assertTrue(range != null && range.maxReach() == entry.profile().reach(), "Wrong attack range for " + id);
            test.assertTrue(stack.getMaxDamage() == entry.profile().durability(), "Wrong durability for " + id);
            test.assertTrue(stack.getMaxStackSize() == 1, "Weapon must not stack: " + id);
            test.assertTrue(WeaponItem.reinforcement(stack) == 0, "New weapon must start at +0: " + id);
            var spare = stack.copy();
            WeaponItem.reinforce(spare, 2);
            test.assertTrue(WeaponItem.reinforcement(spare.copy()) == 2, "Reinforcement must travel with the stack: " + id);
            test.assertTrue(WeaponItem.reinforcement(stack) == 0, "Reinforcement must not affect another weapon: " + id);

            WeaponItem.setAffinity(spare, WeaponAffinity.FIRE);
            var copied = spare.copy();
            test.assertTrue(WeaponItem.affinity(copied) == WeaponAffinity.FIRE, "Affinity must travel with the stack: " + id);
            test.assertTrue(WeaponItem.reinforcement(copied) == 2, "Applying affinity must preserve reinforcement: " + id);
            test.assertTrue(WeaponItem.affinity(stack) == WeaponAffinity.STANDARD, "Affinity must stay on one stack: " + id);
            WeaponItem.setAffinity(copied, WeaponAffinity.STANDARD);
            test.assertTrue(WeaponItem.affinity(copied) == WeaponAffinity.STANDARD, "Clearing affinity must restore standard: " + id);
            test.assertTrue(WeaponItem.reinforcement(copied) == 2, "Clearing affinity must preserve reinforcement: " + id);
        }
        test.succeed();
    }

    private static void checkCombat(GameTestHelper test) {
        var player = new FakePlayer(test.getLevel(), new GameProfile(UUID.randomUUID(), "weapon-test"));
        player.setGameMode(GameType.SURVIVAL);
        test.assertTrue(player.gameMode() == GameType.SURVIVAL, "Test player must use survival rules");
        player.setPos(test.absoluteVec(new Vec3(1.5, 1, 1.5)));
        var target = test.spawn(EntityTypes.PIG, new Vec3(1.5, 1, 2.6));
        float health = target.getHealth();
        int stamina = PlayerData.read(player).stamina();

        player.setItemSlot(EquipmentSlot.MAINHAND, stack(WeaponCatalog.GREATSWORD));
        player.attack(target);
        test.assertTrue(target.getHealth() == health, "Unmet weapon requirements must prevent damage");
        test.assertTrue(PlayerData.read(player).stamina() == stamina, "Rejected attack must preserve stamina");

        player.setItemSlot(EquipmentSlot.MAINHAND, stack(WeaponCatalog.DAGGER));
        player.attack(target);
        test.assertTrue(target.getHealth() < health, "Eligible dagger attack must damage the target");
        test.assertTrue(PlayerData.read(player).stamina() == stamina - WeaponCatalog.DAGGER.profile().stamina(),
            "Accepted attack must charge the dagger's stamina cost");
        test.succeed();
    }

    private static void checkElementalResistances(GameTestHelper test) {
        var player = new FakePlayer(test.getLevel(), new GameProfile(UUID.randomUUID(), "element-test"));
        var pig = test.spawn(EntityTypes.PIG, new Vec3(1.5, 1, 1.5));
        var blaze = test.spawn(EntityTypes.BLAZE, new Vec3(2.5, 1, 1.5));
        var zombie = test.spawn(EntityTypes.ZOMBIE, new Vec3(3.5, 1, 1.5));
        var stack = stack(WeaponCatalog.LONGSWORD);
        player.setItemSlot(EquipmentSlot.MAINHAND, stack);
        var weapon = (WeaponItem) stack.getItem();
        var source = player.damageSources().playerAttack(player);

        test.assertTrue(weapon.getAttackDamageBonus(pig, 6, source) == weapon.getAttackDamageBonus(blaze, 6, source),
            "Fire resistance must leave standard melee damage unchanged");
        WeaponItem.setAffinity(stack, WeaponAffinity.FIRE);
        double fire = weapon.damage(DamageType.FIRE, PlayerData.read(player), false, WeaponAffinity.FIRE, 0);
        float charge = player.getAttackStrengthScale(0.5f);
        double expectedReduction = fire * 0.65 * (0.2 + 0.8 * charge * charge);
        double actualReduction = weapon.getAttackDamageBonus(pig, 6, source) - weapon.getAttackDamageBonus(blaze, 6, source);
        test.assertTrue(Math.abs(actualReduction - expectedReduction) < 1e-5, "Fire resistance must reduce only fire");

        WeaponItem.setAffinity(stack, WeaponAffinity.HOLY);
        test.assertTrue(weapon.getAttackDamageBonus(zombie, 6, source) > weapon.getAttackDamageBonus(pig, 6, source),
            "Undead must be more vulnerable to holy damage");
        test.succeed();
    }

    private static void checkHeavyAttack(GameTestHelper test) {
        var light = testAttacker(test, false, 1);
        var heavy = testAttacker(test, true, 1);
        var early = testAttacker(test, true, 0.5f);
        var exhausted = testAttacker(test, true, 1);

        var lightTarget = test.spawn(EntityTypes.PIG, new Vec3(1.5, 1, 2.5));
        var heavyTarget = test.spawn(EntityTypes.PIG, new Vec3(2.5, 1, 2.5));
        var earlyTarget = test.spawn(EntityTypes.PIG, new Vec3(0.5, 1, 2.5));
        var exhaustedTarget = test.spawn(EntityTypes.PIG, new Vec3(1.5, 1, 0.5));
        float lightHealth = lightTarget.getHealth();
        float heavyHealth = heavyTarget.getHealth();
        float exhaustedHealth = exhaustedTarget.getHealth();
        int cost = WeaponCatalog.DAGGER.profile().stamina();
        int stamina = PlayerData.read(light).stamina();
        var tired = PlayerData.read(exhausted);
        tired.spendStamina(stamina - cost);
        PlayerData.write(exhausted, tired);

        light.attack(lightTarget);
        heavy.attack(heavyTarget);
        early.attack(earlyTarget);
        exhausted.attack(exhaustedTarget);

        test.assertTrue(lightTarget.getHealth() < lightHealth, "Charged light attack must land");
        test.assertTrue(heavyHealth - heavyTarget.getHealth() > lightHealth - lightTarget.getHealth(),
            "Heavy hit must cause more damage than charged light hit");
        test.assertTrue(PlayerData.read(light).stamina() == stamina - cost, "Light attack must charge the normal cost");
        test.assertTrue(PlayerData.read(heavy).stamina() == stamina - (int) Math.ceil(cost * 1.5),
            "Heavy attack must charge extra stamina");
        test.assertTrue(PlayerData.read(early).stamina() == stamina - cost, "Early crouched hit must count as light");
        test.assertTrue(exhaustedTarget.getHealth() == exhaustedHealth && PlayerData.read(exhausted).stamina() == cost,
            "Heavy attack with insufficient stamina must be rejected without spending stamina");
        test.succeed();
    }

    private static void checkLightCombo(GameTestHelper test) {
        var player = testAttacker(test, false, 1);
        var target = test.spawn(EntityTypes.PIG, new Vec3(1.5, 1, 2.5));
        var other = test.spawn(EntityTypes.PIG, new Vec3(2.5, 1, 2.5));
        float first = comboHit(player, target, 12);
        float second = comboHit(player, target, 12);
        float third = comboHit(player, target, 12);
        test.assertTrue(first > 0 && Math.abs(first - second) < 1e-5, "First two light hits must deal normal damage");
        test.assertTrue(third > second, "Third confirmed light hit must gain the finisher bonus");

        float restart = comboHit(player, target, 12);
        test.assertTrue(Math.abs(restart - first) < 1e-5, "Finisher must reset the sequence");
        comboHit(player, target, 12);
        float switched = comboHit(player, other, 12);
        test.assertTrue(Math.abs(switched - first) < 1e-5, "Changing target must reset the sequence");
        comboHit(player, other, 30);
        float expired = comboHit(player, other, 12);
        test.assertTrue(Math.abs(expired - first) < 1e-5, "Combo must expire when hits are too far apart");
        test.succeed();
    }

    private static float comboHit(FakePlayer player, LivingEntity target, int wait) {
        target.invulnerableTime = 0;
        float health = target.getHealth();
        player.attack(target);
        for (int tick = 0; tick < wait; tick++) {
            player.tickCount++;
            CombatEvents.tick(player, PlayerData.read(player));
        }
        return health - target.getHealth();
    }

    private static void checkPosture(GameTestHelper test) {
        var player = testAttacker(test, true, 1);
        var weapon = stack(WeaponCatalog.LONGSWORD);
        player.setItemSlot(EquipmentSlot.MAINHAND, weapon);
        var target = test.spawn(EntityTypes.ZOMBIE, new Vec3(1.5, 1, 2.5));
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40);
        target.setHealth(40);
        float first = comboHit(player, target, 12);
        test.assertTrue(first > 0 && WeaponPosture.multiplier(player, target) == 1, "One heavy longsword hit must leave guard intact");

        target.tickCount += 12;
        target.setInvulnerable(true);
        test.assertTrue(comboHit(player, target, 12) == 0, "Invulnerable target must take no damage");
        test.assertTrue(WeaponPosture.multiplier(player, target) == 1, "A hit without health damage must not break guard");

        target.tickCount += 12;
        target.setInvulnerable(false);
        float second = comboHit(player, target, 12);
        test.assertTrue(Math.abs(second - first) < 1e-5, "Breaking hit must use pre-break damage");
        test.assertTrue(WeaponPosture.multiplier(player, target) == 1.20, "Two confirmed heavy hits must break zombie guard");

        var light = testAttacker(test, false, 1);
        target.tickCount += 6;
        test.assertTrue(comboHit(light, target, 12) > 0, "A light attack must still land during the opening");
        test.assertTrue(WeaponPosture.multiplier(player, target) == 1.20, "A light hit must leave the opening available");

        target.tickCount += 6;
        target.setInvulnerable(true);
        test.assertTrue(comboHit(player, target, 12) == 0, "A blocked heavy attack must deal no health damage");
        test.assertTrue(WeaponPosture.multiplier(player, target) == 1.20, "A blocked heavy attack must preserve the opening");

        target.tickCount += 12;
        target.setInvulnerable(false);
        target.setHealth(40);
        float riposte = comboHit(player, target, 12);
        test.assertTrue(riposte > second, "A confirmed heavy riposte must deal extra damage");
        test.assertTrue(WeaponPosture.multiplier(player, target) == 1, "A heavy riposte must consume the opening");
        target.setHealth(40);
        var state = PlayerData.read(player);
        state.rest();
        PlayerData.write(player, state);

        target.tickCount += 12;
        comboHit(player, target, 12);
        target.tickCount += 12;
        comboHit(player, target, 12);
        test.assertTrue(WeaponPosture.multiplier(player, target) == 1.20, "A fresh guard break must open another window");
        target.tickCount += 30;
        test.assertTrue(WeaponPosture.multiplier(player, target) == 1, "An unused opening must expire after 30 target ticks");
        test.succeed();
    }

    private static FakePlayer testAttacker(GameTestHelper test, boolean crouching, float charge) {
        var player = new FakePlayer(test.getLevel(), new GameProfile(UUID.randomUUID(), "attack-test")) {
            @Override
            public float getAttackStrengthScale(float partialTick) {
                return charge;
            }
        };
        player.setGameMode(GameType.SURVIVAL);
        player.setShiftKeyDown(crouching);
        player.setPos(test.absoluteVec(new Vec3(1.5, 1, 1.5)));
        player.setItemSlot(EquipmentSlot.MAINHAND, stack(WeaponCatalog.DAGGER));
        return player;
    }

    private static ItemStack stack(WeaponCatalog entry) {
        var id = Identifier.fromNamespaceAndPath("soulsborne", entry.id());
        return new ItemStack(BuiltInRegistries.ITEM.getValue(id));
    }
}
