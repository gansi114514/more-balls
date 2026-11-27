package com.xyby.moreballs.item;

public record BallDefinition(
        String id,
        float power,
        float gravity,
        float minDamage,
        float maxDamage,
        boolean knockback,
        int cooldownTicks,
        boolean hasLore,
        boolean glint,
        boolean piercing,
        boolean zeroGravity
) {
    public static BallDefinition simple(String id, float minDmg, float maxDmg) {
        return new BallDefinition(id, 1.5f, 0.03f, minDmg, maxDmg, true, 0, false, false, false, false);
    }

    public static BallDefinition simple(String id, float power, float gravity, float minDmg, float maxDmg) {
        return new BallDefinition(id, power, gravity, minDmg, maxDmg, true, 0, false, false, false, false);
    }

    public BallDefinition withLore() {
        return new BallDefinition(id, power, gravity, minDamage, maxDamage, knockback, cooldownTicks, true, glint, piercing, zeroGravity);
    }

    public BallDefinition withGlint() {
        return new BallDefinition(id, power, gravity, minDamage, maxDamage, knockback, cooldownTicks, hasLore, true, piercing, zeroGravity);
    }

    public BallDefinition withCooldown(int ticks) {
        return new BallDefinition(id, power, gravity, minDamage, maxDamage, knockback, ticks, hasLore, glint, piercing, zeroGravity);
    }

    public BallDefinition withPiercing() {
        return new BallDefinition(id, power, gravity, minDamage, maxDamage, knockback, cooldownTicks, hasLore, glint, true, zeroGravity);
    }

    public BallDefinition withNoKnockback() {
        return new BallDefinition(id, power, gravity, minDamage, maxDamage, false, cooldownTicks, hasLore, glint, piercing, zeroGravity);
    }

    public BallDefinition withZeroGravity() {
        return new BallDefinition(id, power, 0.0f, minDamage, maxDamage, knockback, cooldownTicks, hasLore, glint, piercing, true);
    }
}
