package com.xyby.moreballs.command;

import com.mojang.brigadier.CommandDispatcher;
import com.xyby.moreballs.entity.BallProjectileEntity;
import com.xyby.moreballs.registry.ModItems;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;

import java.util.*;

public class MtbCommands {
    private static final Map<UUID, OrbitAnimation> ANIMATIONS = new HashMap<>();

    private static class OrbitAnimation {
        final List<OrbitEntry> entries = new ArrayList<>();
        double angle = 0.0;
    }

    private record OrbitEntry(BallProjectileEntity entity, int circle, int index, int count) {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> registerCommands(dispatcher));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Iterator<Map.Entry<UUID, OrbitAnimation>> it = ANIMATIONS.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<UUID, OrbitAnimation> mapEntry = it.next();
                ServerPlayerEntity player = server.getPlayerManager().getPlayer(mapEntry.getKey());
                OrbitAnimation anim = mapEntry.getValue();
                if (player == null || !player.isAlive()) {
                    for (OrbitEntry oe : anim.entries) {
                        if (oe.entity().isAlive()) oe.entity().discard();
                    }
                    it.remove();
                    continue;
                }
                anim.angle += 0.01;
                if (anim.angle >= Math.PI * 2.0) anim.angle -= Math.PI * 2.0;
                double[] heights = {0.5, 1.5, 2.5};
                double radius = 2.8;
                for (OrbitEntry oe : anim.entries) {
                    if (!oe.entity().isAlive()) continue;
                    double offset = Math.PI * 2.0 * oe.index() / oe.count();
                    double rot = (oe.circle() == 1) ? -anim.angle : anim.angle;
                    double circleOffset = oe.circle() * (Math.PI / 3.0);
                    double a = rot + offset + circleOffset;
                    oe.entity().setPosition(
                            player.getX() + Math.cos(a) * radius,
                            player.getY() + heights[oe.circle()],
                            player.getZ() + Math.sin(a) * radius
                    );
                }
            }
        });
    }

    private static void registerCommands(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("xyby:mtb")
                .then(CommandManager.argument("target", EntityArgumentType.players())
                        .executes(ctx -> {
                            Collection<ServerPlayerEntity> targets = EntityArgumentType.getPlayers(ctx, "target");
                            for (ServerPlayerEntity p : targets) {
                                for (Map.Entry<String, Item> entry : ModItems.ITEMS.entrySet()) {
                                    if (entry.getKey().equals("xy_head")) continue;
                                    ItemStack stack = new ItemStack(entry.getValue(), 1);
                                    if (!p.getInventory().insertStack(stack)) {
                                        p.dropItem(stack, false);
                                    }
                                }
                            }
                            ctx.getSource().sendFeedback(() -> Text.translatable("command.xyby.mtb.success"), false);
                            return 1;
                        }))
                .executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    for (Map.Entry<String, Item> entry : ModItems.ITEMS.entrySet()) {
                        if (entry.getKey().equals("xy_head")) continue;
                        ItemStack stack = new ItemStack(entry.getValue(), 1);
                        if (!p.getInventory().insertStack(stack)) {
                            p.dropItem(stack, false);
                        }
                    }
                    ctx.getSource().sendFeedback(() -> Text.translatable("command.xyby.mtb.success"), false);
                    return 1;
                }));

        dispatcher.register(CommandManager.literal("xyby:mtb_animation")
                .executes(ctx -> {
                    ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                    ServerWorld world = player.getServerWorld();
                    OrbitAnimation prev = ANIMATIONS.remove(player.getUuid());
                    if (prev != null) {
                        for (OrbitEntry oe : prev.entries) {
                            if (oe.entity().isAlive()) oe.entity().discard();
                        }
                    }
                    List<String> ballIds = new ArrayList<>(ModItems.BALL_DEFS.keySet());
                    int total = ballIds.size();
                    int base = total / 3;
                    int rem = total % 3;
                    int[] counts = {base + (rem > 0 ? 1 : 0), base + (rem > 1 ? 1 : 0), base};
                    double[] heights = {0.5, 1.5, 2.5};
                    double radius = 2.8;
                    OrbitAnimation anim = new OrbitAnimation();
                    int idx = 0;
                    for (int c = 0; c < 3; c++) {
                        for (int i = 0; i < counts[c]; i++) {
                            String bid = ballIds.get(idx++);
                            double a = Math.PI * 2.0 * i / counts[c] + c * (Math.PI / 3.0);
                            BallProjectileEntity e = new BallProjectileEntity(
                                    player, world, new ItemStack(ModItems.get(bid)), bid
                            );
                            e.setNoGravity(true);
                            e.setVelocity(0, 0, 0);
                            e.setPosition(
                                    player.getX() + Math.cos(a) * radius,
                                    player.getY() + heights[c],
                                    player.getZ() + Math.sin(a) * radius
                            );
                            world.spawnEntity(e);
                            anim.entries.add(new OrbitEntry(e, c, i, counts[c]));
                        }
                    }
                    ANIMATIONS.put(player.getUuid(), anim);
                    ctx.getSource().sendFeedback(() -> Text.translatable("command.xyby.mtb_animation.success"), false);
                    return 1;
                }));
    }
}
