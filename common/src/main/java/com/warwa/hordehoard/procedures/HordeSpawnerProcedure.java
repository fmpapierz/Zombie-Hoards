package com.warwa.hordehoard.procedures;

import com.warwa.hordehoard.HordeHoardConstants;
import com.warwa.hordehoard.init.HordeHoardModGameRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.List;

/**
 * Midnight horde-spawner mechanic. Not in the 1.20.1 source — added per user request.
 *
 * Behavior:
 *   - Runs every server tick from the per-loader ServerTick event subscriber.
 *   - When the overworld day-time hits midnight (18000), rolls a 1-in-N chance
 *     (N from the {@code horde_spawner_chance} gamerule).
 *   - On hit, picks a random online overworld player and spawns 25–40 mobs in a ring
 *     30–60 blocks away. Mix is 70% zombies, 10% husks, 10% drowned, 10% zombie
 *     villagers; ~20% of zombie variants are babies.
 *   - Tracks the last spawn day to avoid multiple rolls within the same midnight tick
 *     window (overworld day-time can dwell at exact-18000 for one tick but the
 *     guard is still cheap insurance).
 *
 * Gamerule semantics:
 *   - 0  → disabled
 *   - 1  → every night
 *   - N  → 1-in-N nights
 *   default 20 (≈ once every Minecraft "month").
 */
public class HordeSpawnerProcedure {

    /**
     * Last day-index on which a spawn attempt was made for a given level. Keyed by
     * level dimension hash to avoid cross-level interference. Single-server scope is
     * fine because horde-spawn is a global single-decision-per-night mechanic.
     */
    private static long lastAttemptDay = -1L;

    public static void onServerTick(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            tickLevel(level);
        }
    }

    private static void tickLevel(ServerLevel level) {
        // Overworld only — nether/end have no day-night cycle that would honor a
        // "midnight" trigger meaningfully.
        if (level.dimension() != Level.OVERWORLD) {
            return;
        }

        long dayTime = level.getOverworldClockTime();
        long timeOfDay = ((dayTime % 24000L) + 24000L) % 24000L;
        long currentDay = Math.floorDiv(dayTime, 24000L);

        if (timeOfDay != 18000L) {
            return;
        }
        if (currentDay == lastAttemptDay) {
            return;
        }
        lastAttemptDay = currentDay;

        int chance = level.getGameRules().get(HordeHoardModGameRules.HORDE_SPAWNER_CHANCE);
        if (chance <= 0) {
            return;
        }
        RandomSource random = level.getRandom();
        if (chance > 1 && random.nextInt(chance) != 0) {
            return;
        }

        List<ServerPlayer> players = level.players();
        if (players.isEmpty()) {
            return;
        }
        ServerPlayer target = players.get(random.nextInt(players.size()));

        spawnHorde(level, target, random);
    }

    private static void spawnHorde(ServerLevel level, ServerPlayer player, RandomSource random) {
        int count = 25 + random.nextInt(16); // 25–40
        double baseRadius = 30.0 + random.nextDouble() * 30.0; // 30–60

        HordeHoardConstants.LOGGER.info(
                "[horde_spawner] Spawning horde of {} mobs around player {} at midnight (day {}, radius {})",
                count, player.getName().getString(), Math.floorDiv(level.getOverworldClockTime(), 24000L),
                String.format("%.1f", baseRadius)
        );
        player.sendSystemMessage(
                Component.literal("§cYou hear something stirring in the dark..."), true
        );
        // Distant ominous sfx; doesn't reveal the spawn location.
        level.playSound(null, player.blockPosition(), SoundEvents.AMBIENT_CAVE.value(),
                SoundSource.HOSTILE, 1.0F, 0.5F);

        int spawned = 0;
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * 2.0 * Math.PI;
            double r = baseRadius + (random.nextDouble() * 10.0 - 5.0);
            double x = player.getX() + r * Math.cos(angle);
            double z = player.getZ() + r * Math.sin(angle);

            BlockPos surface = level.getHeightmapPos(
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    BlockPos.containing(x, 0, z)
            );
            // Skip if the surface is far above or below the player's level (would put
            // the mob in the sky or buried in a cave).
            if (Math.abs(surface.getY() - player.blockPosition().getY()) > 32) {
                continue;
            }

            EntityType<?> type = pickMobType(random);
            Entity entity = type.spawn(level, surface, EntitySpawnReason.MOB_SUMMONED);
            if (entity == null) {
                continue;
            }
            spawned++;

            if (entity instanceof Zombie zombie && random.nextDouble() < 0.20) {
                zombie.setBaby(true);
            }
            // A small spawn puff so attentive players see arrivals at their edge of
            // perception.
            level.sendParticles(ParticleTypes.LARGE_SMOKE,
                    entity.getX(), entity.getY() + 0.5, entity.getZ(),
                    6, 0.3, 0.3, 0.3, 0.02);
        }

        HordeHoardConstants.LOGGER.info(
                "[horde_spawner] Successfully placed {}/{} mobs (some skipped due to height/load)",
                spawned, count
        );
    }

    private static EntityType<?> pickMobType(RandomSource random) {
        int roll = random.nextInt(100);
        if (roll < 70) {
            return EntityType.ZOMBIE;
        } else if (roll < 80) {
            return EntityType.HUSK;
        } else if (roll < 90) {
            return EntityType.DROWNED;
        } else {
            return EntityType.ZOMBIE_VILLAGER;
        }
    }
}
