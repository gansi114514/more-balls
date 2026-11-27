package com.xyby.moreballs.item;

import com.xyby.moreballs.entity.BallProjectileEntity;
import com.xyby.moreballs.entity.HomingShulkerBallEntity;
import com.xyby.moreballs.entity.SulfurBallEntity;
import com.xyby.moreballs.registry.ModItems;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.Items;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;

public class BallItem extends Item {
    private final BallDefinition def;

    public BallItem(BallDefinition def, Settings settings) {
        super(settings);
        this.def = def;
    }

    public BallDefinition getDef() {
        return def;
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return def.glint() || super.hasGlint(stack);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        if (def.hasLore()) {
            tooltip.add(Text.translatable("tooltip.xyby." + def.id()));
        }
        super.appendTooltip(stack, context, tooltip, type);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        String id = def.id();
        if (!id.equals("ender_ball_teleport") && !id.equals("ender_ball_gathered")) {
            return super.useOnBlock(context);
        }
        PlayerEntity player = context.getPlayer();
        if (player == null) return ActionResult.PASS;
        World world = context.getWorld();
        BlockState state = world.getBlockState(context.getBlockPos());
        // Allow normal interaction with functional blocks
        if (state.isOf(Blocks.CRAFTING_TABLE) || state.isOf(Blocks.FURNACE) || state.isOf(Blocks.BLAST_FURNACE)
                || state.isOf(Blocks.SMOKER) || state.isOf(Blocks.CHEST) || state.isOf(Blocks.ENDER_CHEST)
                || state.isOf(Blocks.BARREL) || state.isOf(Blocks.ANVIL) || state.isOf(Blocks.CHIPPED_ANVIL)
                || state.isOf(Blocks.DAMAGED_ANVIL) || state.isOf(Blocks.ENCHANTING_TABLE)
                || state.isOf(Blocks.BREWING_STAND) || state.isOf(Blocks.SMITHING_TABLE)
                || state.isOf(Blocks.LOOM) || state.isOf(Blocks.GRINDSTONE) || state.isOf(Blocks.CARTOGRAPHY_TABLE)
                || state.isOf(Blocks.LECTERN) || state.isOf(Blocks.BEACON) || state.isOf(Blocks.HOPPER)
                || state.isOf(Blocks.DROPPER) || state.isOf(Blocks.DISPENSER) || state.isOf(Blocks.CRAFTER)
                || state.isOf(Blocks.NOTE_BLOCK) || state.isOf(Blocks.JUKEBOX)) {
            return ActionResult.PASS;
        }

        if (!world.isClient) {
            boolean isCreative = player.getAbilities().creativeMode;
            if (!isCreative) {
                int powderSlot = -1;
                for (int i = 0; i < player.getInventory().size(); i++) {
                    if (player.getInventory().getStack(i).isOf(Items.BLAZE_POWDER)) {
                        powderSlot = i;
                        break;
                    }
                }
                if (powderSlot == -1) {
                    return ActionResult.PASS;
                }
                player.getInventory().getStack(powderSlot).decrement(1);
            }
            ItemStack current = context.getStack();
            Item target = id.equals("ender_ball_teleport")
                    ? ModItems.get("ender_ball_gathered")
                    : ModItems.get("ender_ball_teleport");
            player.setStackInHand(context.getHand(), new ItemStack(target, current.getCount()));
            world.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_END_PORTAL_FRAME_FILL, SoundCategory.PLAYERS, 1.0f, 1.0f);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (user.getItemCooldownManager().isCoolingDown(stack)) {
            return ActionResult.FAIL;
        }

        if (!world.isClient && world instanceof ServerWorld serverWorld) {
            spawnBallProjectile(serverWorld, user, stack);
        }

        if (def.cooldownTicks() > 0) {
            user.getItemCooldownManager().set(stack, def.cooldownTicks());
        }

        // Single-stack reusable balls (ender balls, wither_ball, beacon_ball)
        boolean reusable = def.id().equals("ender_ball_teleport")
                || def.id().equals("ender_ball_gathered")
                || def.id().equals("wither_ball");
        if (!reusable) {
            stack.decrementUnlessCreative(1, user);
        }

        return ActionResult.SUCCESS;
    }

    private void spawnBallProjectile(ServerWorld world, PlayerEntity user, ItemStack stack) {
        String id = def.id();

        if (id.equals("sulfur_ball")) {
            SulfurBallEntity sulfur = new SulfurBallEntity(user, world, stack);
            sulfur.setVelocity(user, user.getPitch(), user.getYaw(), 0.0f, def.power(), 0.0f);
            world.spawnEntity(sulfur);
            world.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.ENTITY_SLIME_SQUISH_SMALL, SoundCategory.PLAYERS, 1.0f, 1.0f);
            return;
        }

        if (id.equals("shulker_ball")) {
            HomingShulkerBallEntity bullet = new HomingShulkerBallEntity(user, world, stack);
            bullet.setVelocity(user, user.getPitch(), user.getYaw(), 0.0f, def.power(), 0.0f);
            world.spawnEntity(bullet);
            world.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.ENTITY_SHULKER_SHOOT, SoundCategory.PLAYERS, 1.0f, 0.8f);
            return;
        }

        if (id.equals("slime_ball")) {
            // Center + 7 ring projectiles (spread 0.1)
            Vec3d look = user.getRotationVector();
            Vec3d right = new Vec3d(look.z, 0, -look.x);
            if (right.lengthSquared() < 1e-6) right = new Vec3d(1, 0, 0);
            else right = right.normalize();
            Vec3d up = right.crossProduct(look).normalize();

            BallProjectileEntity main = new BallProjectileEntity(user, world, stack, id);
            main.setVelocity(look.x * def.power(), look.y * def.power(), look.z * def.power(), def.power(), 0.0f);
            world.spawnEntity(main);

            int count = 7;
            double spread = 0.1;
            for (int i = 0; i < count; i++) {
                double angle = Math.PI * 2.0 * i / count;
                double ox = Math.cos(angle) * spread;
                double oy = Math.sin(angle) * spread;
                Vec3d dir = look.add(right.multiply(ox)).add(up.multiply(oy)).normalize();
                BallProjectileEntity sub = new BallProjectileEntity(user, world, stack, id);
                sub.setVelocity(dir.x * def.power(), dir.y * def.power(), dir.z * def.power(), def.power(), 0.0f);
                world.spawnEntity(sub);
            }
            world.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.ENTITY_SLIME_SQUISH_SMALL, SoundCategory.PLAYERS, 1.0f, 1.0f);
            return;
        }

        BallProjectileEntity proj = new BallProjectileEntity(user, world, stack, id);
        proj.setVelocity(user, user.getPitch(), user.getYaw(), 0.0f, def.power(), 0.0f);
        world.spawnEntity(proj);
        playThrowSound(world, user, id);
    }

    private void playThrowSound(ServerWorld world, PlayerEntity user, String id) {
        switch (id) {
            case "wind_charge_ball" -> world.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.ENTITY_BREEZE_SHOOT, SoundCategory.PLAYERS, 0.7f, 1.2f);
            case "fire_ball", "dragon_fireball" -> world.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.ENTITY_GHAST_SHOOT, SoundCategory.PLAYERS, 0.75f, 0.8f);
            case "small_fire_ball" -> world.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.ENTITY_BLAZE_SHOOT, SoundCategory.PLAYERS, 0.7f, 1.2f);
            case "wither_ball" -> world.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.ENTITY_WITHER_SHOOT, SoundCategory.PLAYERS, 1.0f, 0.8f);
            case "heavy_ball" -> world.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.BLOCK_HEAVY_CORE_STEP, SoundCategory.PLAYERS, 1.0f, 0.5f);
            case "magma_cream_ball" -> world.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.ENTITY_MAGMA_CUBE_SQUISH_SMALL, SoundCategory.PLAYERS, 1.0f, 1.0f);
            default -> world.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.ENTITY_SNOWBALL_THROW, SoundCategory.PLAYERS, 0.5f, 0.8f);
        }
    }
}
