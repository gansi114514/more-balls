package com.xyby.moreballs.item;

import com.xyby.moreballs.entity.BallProjectileEntity;
import com.xyby.moreballs.registry.ModItems;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

public class XpFullBallItem extends Item {
    public XpFullBallItem(Settings settings) {
        super(settings);
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return true;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!world.isClient && world instanceof ServerWorld serverWorld) {
            BallProjectileEntity proj = new BallProjectileEntity(user, serverWorld, stack, "xp_ball_full");
            proj.setVelocity(user, user.getPitch(), user.getYaw(), 0.0f, 1.5f, 0.0f);
            serverWorld.spawnEntity(proj);
            serverWorld.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.ENTITY_ARROW_SHOOT, SoundCategory.PLAYERS, 1.0f, 0.5f);
        }
        if (!user.getAbilities().creativeMode) {
            user.setStackInHand(hand, new ItemStack(ModItems.get("xp_ball_empty")));
        }
        return ActionResult.SUCCESS;
    }
}
