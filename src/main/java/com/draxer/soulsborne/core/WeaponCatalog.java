package com.draxer.soulsborne.core;

import java.util.Locale;
import java.util.Map;
import static com.draxer.soulsborne.core.WeaponProfile.Category.*;
import static com.draxer.soulsborne.core.WeaponProfile.Scaling.*;

public enum WeaponCatalog {
    DAGGER(WeaponProfile.Category.DAGGER, 3.5, 10, 10, E, B, 1.8, 6, 2.6f, 2.5f, 3, 1.8f, 150),
    BANDITS_KNIFE(WeaponProfile.Category.DAGGER, 4, 10, 11, E, A, 2.2, 7, 2.7f, 2.4f, 4, 1.9f, 170),
    LONGSWORD(STRAIGHT_SWORD, 6, 10, 10, C, C, 4, 10, 3.1f, 1.75f, 8, 1.5f, 255),
    BROADSWORD(STRAIGHT_SWORD, 6.8, 11, 10, B, D, 4.8, 11, 2.9f, 1.65f, 10, 1.5f, 270),
    CLAYMORE(WeaponProfile.Category.GREATSWORD, 8.5, 13, 11, C, C, 8, 15, 3.4f, 1.3f, 16, 1.45f, 350),
    BASTARD_SWORD(WeaponProfile.Category.GREATSWORD, 9, 14, 10, B, D, 9, 16, 3.2f, 1.25f, 18, 1.45f, 370),
    ZWEIHANDER(COLOSSAL_SWORD, 11, 15, 12, B, D, 13, 22, 3.7f, 0.95f, 24, 1.35f, 470),
    GREATSWORD(COLOSSAL_SWORD, 12, 17, 10, A, E, 16, 25, 3.5f, 0.85f, 28, 1.35f, 520),
    UCHIGATANA(KATANA, 6.5, 10, 12, D, A, 5, 11, 3.25f, 1.9f, 9, 1.65f, 245),
    NAGAKIBA(KATANA, 7, 11, 14, E, A, 6.3, 13, 3.65f, 1.65f, 11, 1.65f, 260),
    SPEAR(WeaponProfile.Category.SPEAR, 5.5, 10, 10, D, B, 4.5, 9, 4.0f, 1.55f, 7, 1.45f, 230),
    PARTISAN(WeaponProfile.Category.SPEAR, 6.5, 12, 12, C, B, 6, 12, 4.2f, 1.45f, 10, 1.45f, 285),
    BATTLE_AXE(AXE, 8, 13, 10, A, E, 7, 14, 3.0f, 1.35f, 16, 1.55f, 315),
    HAND_AXE(AXE, 6, 11, 10, B, E, 3.7, 10, 2.75f, 1.7f, 11, 1.6f, 225),
    MACE(HAMMER, 7.5, 12, 10, B, E, 6, 14, 2.85f, 1.4f, 19, 1.4f, 350),
    MORNING_STAR(HAMMER, 8, 13, 10, B, D, 6.8, 15, 3.0f, 1.3f, 21, 1.4f, 370);

    private final WeaponProfile profile;

    WeaponCatalog(WeaponProfile.Category category, double damage, int strength, int dexterity,
        WeaponProfile.Scaling strengthScaling, WeaponProfile.Scaling dexterityScaling,
        double weight, int stamina, float reach, float speed, int posture, float critical, int durability) {
        profile = new WeaponProfile(category, Map.of(WeaponProfile.DamageType.PHYSICAL, damage),
            Map.of(Stat.STRENGTH, strengthScaling, Stat.DEXTERITY, dexterityScaling),
            Map.of(Stat.STRENGTH, strength, Stat.DEXTERITY, dexterity),
            weight, stamina, reach, speed, posture, critical, durability);
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public WeaponProfile profile() {
        return profile;
    }
}
