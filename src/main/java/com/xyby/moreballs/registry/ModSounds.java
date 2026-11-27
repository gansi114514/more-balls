package com.xyby.moreballs.registry;

import com.xyby.moreballs.MoreThrowingBallsMod;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public class ModSounds {
    public static final SoundEvent MOB_BALL_HURT = register("mob.ball.hurt");
    public static final SoundEvent HEAVY_BALL_1 = register("heavy.ball.1");
    public static final SoundEvent HEAVY_BALL_2 = register("heavy.ball.2");
    public static final SoundEvent HEAVY_BALL = register("heavy.ball");

    private static SoundEvent register(String name) {
        Identifier id = Identifier.of(MoreThrowingBallsMod.MOD_ID, name);
        return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }

    public static void register() {
        // Static initialization triggers registration
    }
}
