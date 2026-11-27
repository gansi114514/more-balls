package com.xyby.moreballs.entity;

import com.xyby.moreballs.registry.ModEntities;
import com.xyby.moreballs.registry.ModItems;
import net.minecraft.entity.*;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.thrown.ThrownItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.Comparator;
import java.util.List;

public class HomingShulkerBallEntity extends ThrownItemEntity {
    private boolean homingMode = false;
    private int lifeTicks = 0;

    public HomingShulkerBallEntity(EntityType<? extends ThrownItemEntity> type, World world) {
        super(type, world);
    }

    public HomingShulkerBallEntity(LivingEntity owner, World world, ItemStack stack) {
        super(ModEntities.SHULKER_BULLET, owner, world, stack);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.get("shulker_ball");
    }

    @Override
    protected double getGravity() {
        return homingMode ? 0.0 : 0.03;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.getWorld() instanceof ServerWorld world)) return;

        if (homingMode) {
            lifeTicks++;
            if (lifeTicks % 3 == 0) {
                world.spawnParticles(ParticleTypes.END_ROD, this.getX(), this.getY(), this.getZ(), 1, 0.05, 0.05, 0.05, 0.01);
            }
            if (lifeTicks >= 1280) { // 64s
                world.spawnEntity(new ItemEntity(world, this.getX(), this.getY(), this.getZ(), new ItemStack(ModItems.get("shulker_ball"))));
                this.discard();
                return;
            }

            List<HostileEntity> targets = world.getEntitiesByClass(HostileEntity.class, this.getBoundingBox().expand(60.0), LivingEntity::isAlive);
            if (!targets.isEmpty()) {
                HostileEntity nearest = targets.stream()
                        .min(Comparator.comparingDouble(e -> e.squaredDistanceTo(this)))
                        .orElse(null);
                if (nearest != null) {
                    Vec3d dir = nearest.getEyePos().subtract(this.getPos()).normalize().multiply(0.35);
                    this.setVelocity(dir);
                    if (this.squaredDistanceTo(nearest) < 1.2) {
                        nearest.damage(world, world.getDamageSources().mobProjectile(this, this.getOwner() instanceof LivingEntity l ? l : null), 8.0f);
                        nearest.addStatusEffect(new StatusEffectInstance(StatusEffects.LEVITATION, 400, 0));
                        this.discard();
                    }
                }
            } else if (this.getOwner() instanceof PlayerEntity owner && this.squaredDistanceTo(owner) > 9.0) {
                Vec3d dir = owner.getEyePos().subtract(this.getPos()).normalize().multiply(0.35);
                this.setVelocity(dir);
            } else {
                this.setVelocity(Vec3d.ZERO);
            }
        }
    }

    @Override
    public ActionResult interact(PlayerEntity player, Hand hand) {
        if (!this.getWorld().isClient && homingMode) {
            ItemStack item = new ItemStack(ModItems.get("shulker_ball"));
            if (!player.getInventory().insertStack(item)) {
                player.dropItem(item, false);
            }
            this.discard();
            return ActionResult.SUCCESS;
        }
        return super.interact(player, hand);
    }

    @Override
    protected void onEntityHit(EntityHitResult result) {
        if (!(this.getWorld() instanceof ServerWorld world)) return;
        if (result.getEntity() instanceof LivingEntity living && result.getEntity() != this.getOwner()) {
            living.damage(world, world.getDamageSources().mobProjectile(this, this.getOwner() instanceof LivingEntity l ? l : null), 8.0f);
            living.addStatusEffect(new StatusEffectInstance(StatusEffects.LEVITATION, 400, 0));
            this.discard();
        }
    }

    @Override
    protected void onBlockHit(BlockHitResult result) {
        if (!homingMode && this.getWorld() instanceof ServerWorld world) {
            homingMode = true;
            this.setNoGravity(true);
            this.setVelocity(0, 0.15, 0);
            world.spawnParticles(ParticleTypes.END_ROD, this.getX(), this.getY(), this.getZ(), 10, 0.2, 0.2, 0.2, 0.05);
        }
    }

    @Override
    public boolean canHit() {
        return true;
    }
}
