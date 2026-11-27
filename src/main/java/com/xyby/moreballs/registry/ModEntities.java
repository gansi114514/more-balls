package com.xyby.moreballs.registry;

import com.xyby.moreballs.MoreThrowingBallsMod;
import com.xyby.moreballs.entity.*;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public class ModEntities {
    public static EntityType<BallProjectileEntity> BALL_PROJECTILE;
    public static EntityType<BeaconZoneEntity> BEACON_ZONE;
    public static EntityType<CactusStickEntity> CACTUS_STICK;
    public static EntityType<EnderGravityEntity> ENDER_GRAVITY;
    public static EntityType<HomingShulkerBallEntity> SHULKER_BULLET;
    public static EntityType<SulfurBallEntity> SULFUR_BALL;

    public static void register() {
        BALL_PROJECTILE = registerEntity("ball_projectile",
                EntityType.Builder.<BallProjectileEntity>create(BallProjectileEntity::new, SpawnGroup.MISC)
                        .dimensions(0.25f, 0.25f)
                        .maxTrackingRange(8)
                        .trackingTickInterval(10));

        BEACON_ZONE = registerEntity("beacon_zone",
                EntityType.Builder.<BeaconZoneEntity>create(BeaconZoneEntity::new, SpawnGroup.MISC)
                        .dimensions(0.1f, 0.1f)
                        .maxTrackingRange(4));

        CACTUS_STICK = registerEntity("cactus_stick",
                EntityType.Builder.<CactusStickEntity>create(CactusStickEntity::new, SpawnGroup.MISC)
                        .dimensions(0.1f, 0.1f)
                        .maxTrackingRange(4));

        ENDER_GRAVITY = registerEntity("ender_gravity",
                EntityType.Builder.<EnderGravityEntity>create(EnderGravityEntity::new, SpawnGroup.MISC)
                        .dimensions(0.1f, 0.1f)
                        .maxTrackingRange(6));

        SHULKER_BULLET = registerEntity("shulker_bullet",
                EntityType.Builder.<HomingShulkerBallEntity>create(HomingShulkerBallEntity::new, SpawnGroup.MISC)
                        .dimensions(0.55f, 0.5f)
                        .maxTrackingRange(8));

        SULFUR_BALL = registerEntity("sulfur_ball",
                EntityType.Builder.<SulfurBallEntity>create(SulfurBallEntity::new, SpawnGroup.MISC)
                        .dimensions(0.25f, 0.25f)
                        .maxTrackingRange(8));
    }

    private static <T extends net.minecraft.entity.Entity> EntityType<T> registerEntity(String name, EntityType.Builder<T> builder) {
        Identifier id = Identifier.of(MoreThrowingBallsMod.MOD_ID, name);
        RegistryKey<EntityType<?>> key = RegistryKey.of(RegistryKeys.ENTITY_TYPE, id);
        return Registry.register(Registries.ENTITY_TYPE, key, builder.build(key));
    }
}
