# Horde Hoard 1.20.1 → 26.1.2 Migration Cheat-Sheet

Reference for porting the procedure bodies (and any future code from the 1.20.1 source)
into the 26.1.2 stubs in `common/src/main/java/com/warwa/hordehoard/procedures/`.

These are mechanical substitutions — the procedure logic itself does not change.

## Identifiers / ResourceLocation

| 1.20.1 (Forge) | 26.1.2 |
|---|---|
| `import net.minecraft.resources.ResourceLocation;` | `import net.minecraft.resources.Identifier;` |
| `new ResourceLocation("foo:bar")` | `Identifier.of("foo", "bar")` or `Identifier.parse("foo:bar")` |
| `new ResourceLocation(MODID, "thinking")` | `Identifier.fromNamespaceAndPath(MODID, "thinking")` |
| `new ResourceLocation("forge:hordes")` | `Identifier.of("horde_hoard", "hordes")` (note: namespace changes too) |

**Tag namespace:** every `forge:hordes` / `forge:intelligent_teams` / `forge:hidden_zombie_blocks` / etc in the source becomes `horde_hoard:...` — the tag JSONs are already moved to that namespace under `common/src/main/resources/data/horde_hoard/tags/`.

## MobEffect — Holder migration (the big one)

In 1.21+, vanilla MobEffects are `Holder<MobEffect>` rather than raw `MobEffect`.

| 1.20.1 | 26.1.2 |
|---|---|
| `MobEffects.MOVEMENT_SPEED` (type `MobEffect`) | `MobEffects.MOVEMENT_SPEED` (type `Holder<MobEffect>`) |
| `HordeHoardModMobEffects.THINKING.get()` (RegistryObject<MobEffect>) | `HordeHoardModMobEffects.THINKING` (already `Holder<MobEffect>`) |
| `_entity.hasEffect(MobEffects.WITHER)` | unchanged signature, but param type is now Holder |
| `_entity.removeEffect(MobEffects.X)` | unchanged signature, param type Holder |
| `_entity.getEffect(MobEffects.X)` | unchanged signature, param type Holder |
| `new MobEffectInstance(MobEffects.X, 200, 1, false, false)` | `new MobEffectInstance(MobEffects.X, 200, 1, false, false)` (constructor takes Holder) |
| `new MobEffectInstance(HordeHoardModMobEffects.THINKING.get(), ...)` | `new MobEffectInstance(HordeHoardModMobEffects.THINKING, ...)` (no `.get()`) |

In short: drop every `.get()` after `HordeHoardModMobEffects.THINKING`. The platform helper now hands you the Holder directly.

## Sound events

| 1.20.1 | 26.1.2 |
|---|---|
| `ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("entity.zombie.destroy_egg"))` | `BuiltInRegistries.SOUND_EVENT.getValue(Identifier.of("minecraft", "entity.zombie.destroy_egg"))` or use `SoundEvents.ZOMBIE_DESTROY_EGG` directly |

Prefer the `SoundEvents.X` constants where they exist — they're stable and avoid the registry lookup.

## DamageSource

The `new DamageSource(holder, ...)` constructor is gone — use the level's factory.

| 1.20.1 | 26.1.2 |
|---|---|
| `new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.GENERIC))` | `world.damageSources().generic()` (only works on `Level`, not `LevelAccessor` — cast first) |

For the `IronGolemSwooshProcedure`: cast `LevelAccessor world` to `Level _level` first, then call `_level.damageSources().generic()`.

## Spawn reasons / fire ticks / spawn helper

| 1.20.1 | 26.1.2 |
|---|---|
| `MobSpawnType.MOB_SUMMONED` | `EntitySpawnReason.MOB_SUMMONED` |
| `entity.setSecondsOnFire(5)` | `entity.igniteForSeconds(5.0F)` (note: float now) |
| `entity.getRemainingFireTicks()` | unchanged |
| `EntityType.ZOMBIE.spawn(serverLevel, pos, MobSpawnType.MOB_SUMMONED)` | `EntityType.ZOMBIE.spawn(serverLevel, pos, EntitySpawnReason.MOB_SUMMONED)` |

## Tag lookups

The `TagKey.create(...)` form still works, but the registry key constant moved.

| 1.20.1 | 26.1.2 |
|---|---|
| `TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("forge:hordes"))` | `TagKey.create(Registries.ENTITY_TYPE, Identifier.of("horde_hoard", "hordes"))` |
| `BlockTags.create(new ResourceLocation("forge:horde_breakable"))` | `BlockTags.create(Identifier.of("horde_hoard", "horde_breakable"))` |

Consider hoisting these to `private static final TagKey<...>` constants at the top of each procedure class — the source allocates them on every tick which the new API does too, but it's wasteful.

## Event API replacements

These don't appear in the procedure bodies (we strip the `@SubscribeEvent` wrappers, since per-loader entry points dispatch into the static `execute` methods now). For reference:

| 1.20.1 Forge | 26.1.2 NeoForge | 26.1.2 Fabric |
|---|---|---|
| `LivingEvent.LivingTickEvent` | `EntityTickEvent.Post` (filter to LivingEntity) | `LivingEntityMixin#tick` @Inject HEAD |
| `LivingAttackEvent` (cancelable) | `LivingIncomingDamageEvent` (cancelable, `event.setCanceled(true)`) | `LivingEntityMixin#hurtServer` @Inject HEAD cancellable, `cir.setReturnValue(false)` |
| `EntityJoinLevelEvent` | `EntityJoinLevelEvent` (unchanged) | `ServerEntityEvents.ENTITY_LOAD` |
| `LevelEvent.Load` | `LevelEvent.Load` (unchanged) | `ServerWorldEvents.LOAD` |
| `TickEvent.ServerTickEvent` (Phase.END) | `ServerTickEvent.Post` | `ServerTickEvents.END_SERVER_TICK` |

The two cancelable procedures (`IntelligentDashAwayProcedure`, `IronGolemAttackedProcedure`) already have their stubs returning `boolean` — return `true` from the body when the source did `event.setCanceled(true)`. The `event.hasResult() / Event.Result.DENY` branch in the source is dead code on modern API and can be dropped.

## Player inventory mutation

| 1.20.1 | 26.1.2 |
|---|---|
| `_player.getInventory().setChanged()` | `_player.getInventory().setChanged()` likely unchanged; if the method is gone, drop the line — `setItemInHand` already marks dirty in the new API. |

## Misc

- `entity.fallDistance` field still exists.
- `BlockPos.containing(double, double, double)` unchanged.
- `world.levelEvent(int, BlockPos, int)` unchanged.
- `world.playSound(...)` / `world.playLocalSound(...)` signatures unchanged.
- `serverLevel.sendParticles(...)` unchanged.
- `entity.swing(InteractionHand.MAIN_HAND, true)` unchanged.
- `entity.makeStuckInBlock(BlockState, Vec3)` unchanged.
- `entity.setItemInHand(InteractionHand, ItemStack)` unchanged.
- `entity.distanceToSqr(Vec3)` unchanged.
- `world.getEntitiesOfClass(...)` unchanged.
- `world.getLevelData().getGameRules()` unchanged.
- `Mth.nextInt(RandomSource, int, int)` and `Mth.nextDouble(RandomSource, double, double)` unchanged.
- `Block.dropResources(state, world, pos, null)` unchanged.
- `LevelAccessor.destroyBlock(BlockPos, boolean)` unchanged.
- `Component.literal("")` unchanged.
- `CommandSourceStack` constructor signature unchanged in 26.1.2.
- `Vec2.ZERO` / `Vec3` unchanged.

## Java version

Source compiles against Java 17. Target is Java 25 (`java_version=25` in `gradle.properties`). Modern preview features like enhanced pattern matching with bindings (the `instanceof Mob _mobEnt ? _mobEnt.getTarget() : null` form) all still work — Java 25 is a strict superset.

## Build

```
./gradlew :fabric:build
./gradlew :neoforge:build
```

Outputs:
- `fabric/build/libs/horde_hoard-fabric-1.1.0.jar`
- `neoforge/build/libs/horde_hoard-neoforge-1.1.0.jar`

If the Fabric build complains about `LivingEntity#hurtServer` not being remappable, double-check the method signature in the deobfuscated source at `~/.gradle/caches/.../net/minecraft/world/entity/LivingEntity.java` — it should be `public boolean hurtServer(ServerLevel level, DamageSource source, float amount)`.
