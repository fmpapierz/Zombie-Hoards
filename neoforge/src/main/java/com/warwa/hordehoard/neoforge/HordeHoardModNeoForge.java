package com.warwa.hordehoard.neoforge;

import com.warwa.hordehoard.HordeHoardConstants;
import com.warwa.hordehoard.init.HordeHoardModGameRules;
import com.warwa.hordehoard.init.HordeHoardModMobEffects;
import com.warwa.hordehoard.neoforge.platform.NeoForgePlatformHelper;
import com.warwa.hordehoard.platform.Services;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(HordeHoardConstants.MOD_ID)
public class HordeHoardModNeoForge {

    public HordeHoardModNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        HordeHoardConstants.LOGGER.info("Horde Hoard loaded! ({})", Services.PLATFORM.getPlatformName());

        // DeferredRegister for mob effects — registers when the mod event bus dispatches.
        NeoForgePlatformHelper.MOB_EFFECTS.register(modEventBus);

        // Game rules can't be registered at static init / mod constructor time on NeoForge —
        // BuiltInRegistries.GAME_RULE is already frozen. RegisterEvent fires for each
        // registry during the registration phase, before freezing — that's the right hook.
        modEventBus.addListener(this::onRegister);

        // Static init for the mob effect Holder field (DeferredRegister handles the actual
        // registry write).
        HordeHoardModMobEffects.touch();

        // Game-bus event subscriptions are in HordeHoardNeoForgeEvents (statically subscribed
        // via @EventBusSubscriber).
    }

    private void onRegister(RegisterEvent event) {
        if (event.getRegistryKey().equals(Registries.GAME_RULE)) {
            HordeHoardModGameRules.register();
        }
    }
}
