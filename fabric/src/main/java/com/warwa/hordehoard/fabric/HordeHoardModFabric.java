package com.warwa.hordehoard.fabric;

import com.warwa.hordehoard.HordeHoardConstants;
import com.warwa.hordehoard.HordeHoardWorkQueue;
import com.warwa.hordehoard.command.HordeHoardCommands;
import com.warwa.hordehoard.init.HordeHoardModGameRules;
import com.warwa.hordehoard.init.HordeHoardModMobEffects;
import com.warwa.hordehoard.platform.Services;
import com.warwa.hordehoard.procedures.HordeSpawnerProcedure;
import com.warwa.hordehoard.procedures.HordeStopMultiplyingProcedure;
import com.warwa.hordehoard.procedures.IntelligentDashAwayProcedure;
import com.warwa.hordehoard.procedures.IntelligentSpawnsProcedure;
import com.warwa.hordehoard.procedures.IronGolemAttackedProcedure;
import com.warwa.hordehoard.procedures.IronGolemHealCooldownProcedure;
import com.warwa.hordehoard.procedures.IronGolemSwooshProcedure;
import com.warwa.hordehoard.procedures.TeamMakerProcedure;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.minecraft.world.entity.Entity;

public class HordeHoardModFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        HordeHoardConstants.LOGGER.info("Horde Hoard loaded! ({})", Services.PLATFORM.getPlatformName());

        // Force class init (registers static fields).
        HordeHoardModMobEffects.touch();
        // Game rule registration runs here (Fabric registries are still mutable at
        // ModInitializer time; on NeoForge it runs from RegisterEvent instead).
        HordeHoardModGameRules.register();

        // EntityJoinLevelEvent equivalent
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) ->
                IntelligentSpawnsProcedure.execute((Entity) entity));

        // LevelEvent.Load equivalent
        ServerLevelEvents.LOAD.register((server, world) ->
                TeamMakerProcedure.execute(world));

        // TickEvent.ServerTickEvent equivalent — drains the work queue and runs the
        // midnight horde-spawner check.
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            HordeHoardWorkQueue.onServerTickEnd();
            HordeSpawnerProcedure.onServerTick(server);
        });

        // /horde [count] | /horde at <player> [count] manual spawn command.
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                HordeHoardCommands.register(dispatcher));

        // LivingTickEvent and LivingAttackEvent are dispatched from LivingEntityMixin.
        // See: src/main/java/com/warwa/hordehoard/fabric/mixin/LivingEntityMixin.java
        // and  src/main/resources/horde_hoard.mixins.json
    }
}
