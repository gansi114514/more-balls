package com.xyby.moreballs;

import com.xyby.moreballs.registry.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.render.entity.EmptyEntityRenderer;
import net.minecraft.client.render.entity.FlyingItemEntityRenderer;

public class MoreThrowingBallsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(ModEntities.BALL_PROJECTILE, FlyingItemEntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.SHULKER_BULLET, FlyingItemEntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.SULFUR_BALL, FlyingItemEntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.BEACON_ZONE, EmptyEntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.CACTUS_STICK, EmptyEntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.ENDER_GRAVITY, EmptyEntityRenderer::new);
    }
}
