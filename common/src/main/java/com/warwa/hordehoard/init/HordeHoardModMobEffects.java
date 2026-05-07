package com.warwa.hordehoard.init;

import com.warwa.hordehoard.platform.Services;
import com.warwa.hordehoard.potion.ThinkingMobEffect;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;

public class HordeHoardModMobEffects {

    public static final Holder<MobEffect> THINKING =
            Services.PLATFORM.registerMobEffect("thinking", ThinkingMobEffect::new);

    /**
     * Force class init from the per-loader entry point so the static field above runs.
     */
    public static void touch() {
    }
}
