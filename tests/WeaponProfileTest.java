import com.draxer.soulsborne.core.*;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import static com.draxer.soulsborne.core.WeaponProfile.DamageType.*;

public class WeaponProfileTest {
    public static void main(String[] args) {
        var counts = new EnumMap<WeaponProfile.Category, Integer>(WeaponProfile.Category.class);
        var ids = new HashSet<String>();
        for (var weapon : WeaponCatalog.values()) {
            check(ids.add(weapon.id()));
            counts.merge(weapon.profile().category(), 1, Integer::sum);
        }
        check(counts.size() == 8 && counts.values().stream().allMatch(count -> count == 2));

        var player = new PlayerState();
        var dagger = WeaponCatalog.DAGGER.profile();
        var spear = WeaponCatalog.SPEAR.profile();
        var greatsword = WeaponCatalog.GREATSWORD.profile();
        check(dagger.meetsRequirements(player) && !greatsword.meetsRequirements(player));
        check(spear.reach() > dagger.reach() && dagger.speed() > greatsword.speed());
        check(dagger.stamina() < greatsword.stamina() && dagger.weight() < greatsword.weight());
        check(greatsword.posture() > dagger.posture() && dagger.critical() > greatsword.critical());
        check(new CombatSession().attack(player, greatsword.stamina()));
        check(player.stamina() == 75);

        var hybrid = new WeaponProfile(WeaponProfile.Category.STRAIGHT_SWORD,
            Map.of(PHYSICAL, 5.0, MAGIC, 3.0, FIRE, 2.0, LIGHTNING, 1.0, HOLY, 4.0, DARK, 2.5),
            Map.of(Stat.STRENGTH, WeaponProfile.Scaling.C, Stat.INTELLIGENCE, WeaponProfile.Scaling.S),
            Map.of(Stat.INTELLIGENCE, 15, Stat.FAITH, 11, Stat.ARCANE, 12), 4, 10, 3, 2, 8, 1.5f, 250);
        check(!hybrid.meetsRequirements(player));
        var leveled = PlayerState.restore(new PlayerState.Snapshot(
            Map.of(Stat.STRENGTH, 99, Stat.INTELLIGENCE, 99, Stat.FAITH, 11, Stat.ARCANE, 12), 0, 100, 60, 0));
        check(hybrid.meetsRequirements(leveled));
        check(hybrid.baseDamage() == 17.5);
        check(hybrid.damage(PHYSICAL, player) == 5);
        check(Math.abs(hybrid.damage(MAGIC, leveled) - 5.85) < 1e-8);
        check(Math.abs(hybrid.damage(DARK, leveled) - 4.875) < 1e-8);
        check(hybrid.damage(HOLY, leveled) == 4);
        check(dagger.damage(LIGHTNING, leveled) == 0);

        var claymore = WeaponCatalog.CLAYMORE.profile();
        var trained = PlayerState.restore(new PlayerState.Snapshot(Map.of(Stat.DEXTERITY, 11), 115, 100, 60, 0));
        check(!claymore.meetsRequirements(trained, false));
        check(claymore.meetsRequirements(trained, true));
        check(!claymore.meetsRequirements(player, true));
        check(claymore.damage(PHYSICAL, trained, true) > claymore.damage(PHYSICAL, trained, false));
        check(claymore.staminaCost(false) == 15 && claymore.staminaCost(true) == 19);
        check(!trained.spendSouls(116) && trained.souls() == 115);
        check(trained.spendSouls(100) && trained.souls() == 15);
        check(WeaponAffinity.fromId("unknown") == WeaponAffinity.STANDARD);
        check(WeaponAffinity.fromId("lightning") == WeaponAffinity.LIGHTNING);
        check(Math.abs(WeaponAffinity.MAGIC.damage(dagger, PHYSICAL, player, false) - 2.275) < 1e-8);
        check(Math.abs(WeaponAffinity.MAGIC.damage(dagger, MAGIC, player, false) - 1.1025) < 1e-8);
        check(Math.abs(WeaponAffinity.MAGIC.damage(dagger, MAGIC, leveled, false) - 1.65375) < 1e-8);
        check(WeaponAffinity.MAGIC.damage(dagger, HOLY, leveled, false) == 0);
        check(WeaponAffinity.MAGIC.damage(hybrid, FIRE, leveled, false) == hybrid.damage(FIRE, leveled));
        check(WeaponAffinity.STANDARD.damage(hybrid, MAGIC, leveled, false) == hybrid.damage(MAGIC, leveled));
        check(WeaponAttack.forInput(true, 1) == WeaponAttack.HEAVY);
        check(WeaponAttack.forInput(false, 1) == WeaponAttack.LIGHT);
        check(WeaponAttack.forInput(true, 0.99f) == WeaponAttack.LIGHT);
        var heavySession = new CombatSession();
        var heavyPlayer = new PlayerState();
        check(heavySession.attack(heavyPlayer, 7, WeaponAttack.HEAVY));
        check(heavyPlayer.stamina() == 89);
        for (int i = 0; i < 11; i++) heavySession.tick();
        check(!heavySession.attack(heavyPlayer, 7));
        heavySession.tick();
        check(heavySession.attack(heavyPlayer, 7));
        check(WeaponMotion.LIGHT.sample(0).swing() == 0);
        check(WeaponMotion.HEAVY.sample(12).swing() == 1);
        check(WeaponMotion.HEAVY.sample(3).torsoYaw() > WeaponMotion.LIGHT.sample(3).torsoYaw());
        check(WeaponMotion.HEAVY.sample(12).torsoYaw() == 0);
        System.out.println("WeaponProfileTest OK");
    }

    private static void check(boolean condition) {
        if (!condition) throw new AssertionError();
    }
}
