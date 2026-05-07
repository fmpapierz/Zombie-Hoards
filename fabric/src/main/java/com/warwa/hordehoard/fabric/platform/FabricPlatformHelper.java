package com.warwa.hordehoard.fabric.platform;

import com.warwa.hordehoard.HordeHoardConstants;
import com.warwa.hordehoard.platform.services.IPlatformHelper;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;

import java.util.function.Supplier;

public class FabricPlatformHelper implements IPlatformHelper {
    @Override
    public String getPlatformName() {
        return "Fabric";
    }

    @Override
    public boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    public Holder<MobEffect> registerMobEffect(String effectId, Supplier<MobEffect> effect) {
        Identifier id = Identifier.fromNamespaceAndPath(HordeHoardConstants.MOD_ID, effectId);
        return Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, id, effect.get());
    }

    @Override
    public GameRule<Boolean> registerBooleanGameRule(String name, GameRuleCategory category, boolean defaultValue) {
        return GameRuleBuilder.forBoolean(defaultValue)
                .category(category)
                .buildAndRegister(Identifier.fromNamespaceAndPath(HordeHoardConstants.MOD_ID, name));
    }

    @Override
    public GameRule<Integer> registerIntegerGameRule(String name, GameRuleCategory category, int defaultValue, int min) {
        return GameRuleBuilder.forInteger(defaultValue)
                .category(category)
                .minValue(min)
                .buildAndRegister(Identifier.fromNamespaceAndPath(HordeHoardConstants.MOD_ID, name));
    }
}
