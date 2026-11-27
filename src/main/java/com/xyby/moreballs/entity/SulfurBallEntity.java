package com.xyby.moreballs.entity;

import com.xyby.moreballs.MoreThrowingBallsMod;
import com.xyby.moreballs.registry.ModEntities;
import com.xyby.moreballs.registry.ModItems;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.entity.projectile.thrown.ThrownItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class SulfurBallEntity extends ThrownItemEntity {
    public static final RegistryKey<DamageType> SULFUR_DAMAGE = RegistryKey.of(
            RegistryKeys.DAMAGE_TYPE, Identifier.of(MoreThrowingBallsMod.MOD_ID, "sulfur_ball")
    );
    private int lifeTicks = 0;

    public SulfurBallEntity(EntityType<? extends ThrownItemEntity> type, World world) {
        super(type, world);
    }

    public SulfurBallEntity(LivingEntity owner, World world, ItemStack stack) {
        super(ModEntities.SULFUR_BALL, owner, world, stack);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.get("sulfur_ball");
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.getWorld() instanceof ServerWorld world)) return;
        lifeTicks++;
        if (lifeTicks % 4 == 0) {
            world.spawnParticles(ParticleTypes.ITEM_SLIME, this.getX(), this.getY(), this.getZ(), 1, 0.05, 0.05, 0.05, 0.0);
        }
        if (lifeTicks >= 1920) { // 96s
            world.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENTITY_SLIME_SQUISH_SMALL, SoundCategory.NEUTRAL, 1.0f, 1.0f);
            world.spawnParticles(ParticleTypes.ITEM_SLIME, this.getX(), this.getY(), this.getZ(), 10, 0.2, 0.2, 0.2, 0.1);
            this.discard();
        }
    }

    @Override
    protected void onEntityHit(EntityHitResult result) {
        if (!(this.getWorld() instanceof ServerWorld world)) return;
        if (result.getEntity() instanceof LivingEntity living && result.getEntity() != this.getOwner()) {
            DamageSource src = new DamageSource(
                    world.getRegistryManager().getOrThrow(RegistryKeys.DAMAGE_TYPE).getOrThrow(SULFUR_DAMAGE),
                    this, this.getOwner()
            );
            living.damage(world, src, 2.0f);
            this.setVelocity(this.getVelocity().multiply(-0.8));
        }
    }

    @Override
    protected void onBlockHit(BlockHitResult result) {
        Vec3d v = this.getVelocity();
        Vec3d n = Vec3d.of(result.getSide().getVector());
        double dot = v.dotProduct(n);
        Vec3d reflected = v.subtract(n.multiply(2.0 * dot)).multiply(0.95);
        this.setVelocity(reflected);
    }
}
