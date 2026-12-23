package einstein.subtle_effects.networking;

import einstein.subtle_effects.configs.ModBlockConfigs;
import einstein.subtle_effects.configs.ReplacedParticlesDisplayType;
import einstein.subtle_effects.init.*;
import einstein.subtle_effects.mixin.common.entity.EntityAccessor;
import einstein.subtle_effects.networking.clientbound.*;
import einstein.subtle_effects.particle.option.FloatParticleOptions;
import einstein.subtle_effects.particle.option.SheepFluffParticleOptions;
import einstein.subtle_effects.ticking.tickers.TickerManager;
import einstein.subtle_effects.ticking.tickers.entity.EntityCauldronTicker;
import einstein.subtle_effects.ticking.tickers.entity.EntityTickerManager;
import einstein.subtle_effects.util.ClientUtil;
import einstein.subtle_effects.util.MathUtil;
import einstein.subtle_effects.util.ParticleSpawnUtil;
import einstein.subtle_effects.util.Util;
import einstein.subtle_effects.util.accesssors.FluidLogicAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.*;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.cow.MushroomCow;
import net.minecraft.world.entity.animal.dolphin.Dolphin;
import net.minecraft.world.entity.animal.frog.Tadpole;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.SuspiciousStewEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import static einstein.subtle_effects.init.ModConfigs.*;
import static einstein.subtle_effects.util.MathUtil.*;
import static einstein.subtle_effects.util.Util.template;

public class ClientPayloadHandlers {

    private static final List<Block> MASON_STONECUTTER_USE_BLOCKS = List.of(Blocks.STONE, Blocks.CHISELED_STONE_BRICKS, Blocks.QUARTZ_BLOCK, Blocks.ANDESITE, Blocks.DIORITE, Blocks.GRANITE);
    private static final List<DyeColor> COMMON_SHEPHERD_WOOL_COLORS = List.of(DyeColor.WHITE, DyeColor.GRAY, DyeColor.BLACK, DyeColor.BROWN);

    public static void handle(Level level, ClientBoundEntityFellPayload payload) {
        if (level.getEntity(payload.entityId()) instanceof LivingEntity livingEntity) {
            ParticleSpawnUtil.spawnEntityFellParticles(livingEntity, payload.y(), payload.distance(), payload.fallDamage(), getEntityFellConfig(payload));
        }
    }

    public static void handle(Level level, ClientBoundEntitySpawnSprintingDustCloudsPayload payload) {
        if (level.getEntity(payload.entityId()) instanceof LivingEntity livingEntity) {
            int ySpeedModifier = 5;
            if (livingEntity instanceof Ravager) {
                ySpeedModifier = 20;
            }

            ParticleSpawnUtil.spawnCreatureMovementDustClouds(livingEntity, level, livingEntity.getRandom(), ySpeedModifier);
        }
    }

    public static void handle(Level level, ClientBoundSpawnSnoreParticlePayload payload) {
        if (ModConfigs.BLOCKS.beehivesHaveSleepingZs) {
            level.addParticle(ModParticles.SNORING.get(), payload.x(), payload.y(), payload.z(), 0, 0, 0);
        }
    }

    public static void handle(Level level, ClientBoundBlockDestroyEffectsPayload payload) {
        if (getBlockDestroyEffectConfig(payload)) {
            BlockPos pos = payload.pos();
            BlockState state = Block.stateById(payload.stateId());
            var soundSet = state.getSounds(level);

            level.addDestroyBlockEffect(pos, state);
            soundSet.breakSound().ifPresent((event) ->
                    level.playLocalSound(pos, event.value(), SoundSource.BLOCKS, (soundSet.volume() + 1F) / 2F, soundSet.pitch() * 0.8F, false)
            );
        }
    }

    public static void handle(Level level, ClientBoundXPBottleEffectsPayload payload) {
        BlockPos pos = payload.pos();
        Vec3 vec3 = Vec3.atBottomCenterOf(pos);
        RandomSource random = level.getRandom();
        ReplacedParticlesDisplayType type = ITEMS.projectiles.xpBottleParticlesDisplayType.get();
        if (type == ReplacedParticlesDisplayType.BOTH || type == ReplacedParticlesDisplayType.VANILLA) {
            level.levelEvent(
                    LevelEvent.PARTICLES_SPELL_POTION_SPLASH,
                    pos,
                    PotionContents.BASE_POTION_COLOR
            );
        }

        if (type == ReplacedParticlesDisplayType.BOTH || type == ReplacedParticlesDisplayType.DEFAULT) {
            for (int i = 0; i < ITEMS.projectiles.xpBottleParticlesDensity.get(); ++i) {
                double d = random.nextDouble() * 4;
                double d1 = random.nextDouble() * Math.PI * 2;
                double xPower = Math.cos(d1) * d;
                double zPower = Math.sin(d1) * d;

                level.addParticle(
                        new FloatParticleOptions(ModParticles.EXPERIENCE.get(), (float) d),
                        vec3.x + xPower * 0.1,
                        vec3.y + 0.3,
                        vec3.z + zPower * 0.1,
                        xPower,
                        0.01 + random.nextDouble() * 0.5,
                        zPower
                );
            }
        }

        if (type == ReplacedParticlesDisplayType.DEFAULT) {
            for (int i = 0; i < 8; ++i) {
                level.addParticle(
                        new ItemParticleOption(ParticleTypes.ITEM, Items.SPLASH_POTION),
                        vec3.x, vec3.y, vec3.z,
                        random.nextGaussian() * 0.15,
                        random.nextDouble() * 0.2,
                        random.nextGaussian() * 0.15
                );
            }

            level.playLocalSound(pos,
                    SoundEvents.SPLASH_POTION_BREAK,
                    SoundSource.NEUTRAL,
                    1,
                    random.nextFloat() * 0.1F + 0.9F,
                    false
            );
        }
    }

    public static void handle(Level level, ClientBoundFallingBlockLandPayload payload) {
        BlockPos pos = payload.pos();
        BlockState state = Block.stateById(payload.stateId());
        Block block = state.getBlock();

        if (BLOCKS.fallingBlocks.onLandSound && !(block instanceof AnvilBlock)) {
            var soundSet = state.getSounds(level);

            soundSet.placeSound().ifPresent((event) ->
                    ClientUtil.playClientSound(pos, event.value(), SoundSource.BLOCKS,
                            (soundSet.volume() + 1.0F) / 2F,
                            soundSet.pitch() * 0.8F
                    )
            );
        }

        if (BLOCKS.fallingBlocks.onLandDust) {
            if (BLOCKS.fallingBlocks.dustyBlocks.contains(block)) {
                boolean isInWater = payload.isInWater() && BLOCKS.fallingBlocks.replaceDustWithBubblesUnderwater;
                RandomSource random = level.getRandom();
                ParticleOptions options = isInWater ? ParticleTypes.BUBBLE : getParticleForFallingBlock(level, pos, state);

                for (int i = 0; i < 25; i++) {
                    boolean bool = random.nextBoolean();
                    int xSign = nextSign(random);
                    int zSign = nextSign(random);

                    level.addParticle(options,
                            pos.getX() + 0.5 + (bool ? 0.55 * xSign : nextNonAbsDouble(random, 0.55)),
                            pos.getY() + nextDouble(random, 0.3),
                            pos.getZ() + 0.5 + (!bool ? 0.55 * zSign : nextNonAbsDouble(random, 0.55)),
                            bool ? (isInWater ? nextDouble(random, 0.5) : 50) * xSign : 0, // 50 because dust velocity gets multiplied by 0.1
                            0.3,
                            !bool ? (isInWater ? nextDouble(random, 0.5) : 50) * zSign : 0
                    );
                }
            }
        }
    }

    public static void handle(Level level, ClientBoundFallingBlockTickPayload payload) {
        Entity entity = level.getEntity(payload.entityId());
        if (entity instanceof FallingBlockEntity) {
            entity.fallDistance = payload.fallDistance();
        }
    }

    public static void handle(Level level, ClientBoundCompostItemPayload payload) {
        if (BLOCKS.compostingItemParticles && (!payload.wasFarmer() || ENTITIES.villagerWorkAtWorkstationParticles)) {
            RandomSource random = level.getRandom();
            ParticleSpawnUtil.spawnCompostParticles(level, payload.pos(),
                    new ItemParticleOption(ParticleTypes.ITEM, template(payload.stack())),
                    nextNonAbsDouble(random, 0.15),
                    nextNonAbsDouble(random, 0.15),
                    nextNonAbsDouble(random, 0.15)
            );
        }
    }

    public static void handle(Level level, ClientBoundStonecutterUsedPayload payload) {
        BlockPos pos = payload.pos();
        ParticleSpawnUtil.spawnStonecutterParticles(level, payload.stack(), pos, level.getBlockState(pos));
    }

    public static void handle(Level level, ClientBoundVillagerWorkPayload payload) {
        if (!ENTITIES.villagerWorkAtWorkstationParticles) {
            return;
        }

        Entity entity = level.getEntity(payload.villagerId());
        if (entity instanceof Villager villager) {
            VillagerData villagerData = villager.getVillagerData();
            Holder<VillagerProfession> profession = villagerData.profession();
            int professionLevel = villagerData.level();
            RandomSource random = level.getRandom();
            BlockPos pos = payload.pos();
            BlockState state = level.getBlockState(pos);

            if (profession.is(VillagerProfession.LEATHERWORKER)) {
                if (!BLOCKS.cauldronUseParticles) {
                    return;
                }

                double fluidHeight = Util.getCauldronFillHeight(state);
                ParticleOptions particle = Util.getCauldronParticle(state);

                if (fluidHeight > 0 && particle != null) {
                    for (int i = 0; i < 16; i++) {
                        level.addParticle(
                                particle,
                                pos.getX() + random.nextDouble(),
                                pos.getY() + fluidHeight,
                                pos.getZ() + random.nextDouble(),
                                0, 0, 0
                        );
                    }
                }
            }
            else if (profession.is(VillagerProfession.WEAPONSMITH)) {
                ParticleSpawnUtil.spawnGrindstoneUsedParticles(level, pos, state, random);
            }
            else if (profession.is(VillagerProfession.TOOLSMITH)) {
                if (BLOCKS.smithingTableUseParticles) {
                    ParticleSpawnUtil.spawnHammeringWorkstationParticles(pos, random, level);
                }
            }
            else if (profession.is(VillagerProfession.MASON)) {
                ParticleSpawnUtil.spawnStonecutterParticles(level, new ItemStack(MASON_STONECUTTER_USE_BLOCKS.get(random.nextInt(MASON_STONECUTTER_USE_BLOCKS.size()))), pos, state);
            }
            else if (profession.is(VillagerProfession.SHEPHERD)) {
                SheepFluffParticleOptions particle = new SheepFluffParticleOptions(
                        getColorForShepherdWoolFluff(professionLevel, random), -1, false
                );

                for (int i = 0; i < 10; i++) {
                    level.addParticle(particle,
                            pos.getX() + random.nextDouble(),
                            pos.getY() + 1,
                            pos.getZ() + random.nextDouble(),
                            MathUtil.nextNonAbsDouble(random),
                            random.nextDouble(),
                            MathUtil.nextNonAbsDouble(random)
                    );
                }
            }
            else if (profession.is(VillagerProfession.FLETCHER)) {
                for (int i = 0; i < 8; i++) {
                    level.addParticle(ModParticles.CHICKEN_FEATHER.get(),
                            pos.getX() + random.nextDouble(),
                            pos.getY() + 1,
                            pos.getZ() + random.nextDouble(),
                            nextNonAbsDouble(random, 0.1),
                            nextDouble(random, 0.1),
                            nextNonAbsDouble(random, 0.1)
                    );

                    level.addParticle(new ItemParticleOption(ParticleTypes.ITEM, Items.FLINT),
                            pos.getX() + random.nextDouble(),
                            pos.getY() + 1,
                            pos.getZ() + random.nextDouble(),
                            nextNonAbsDouble(random, 0.25),
                            nextDouble(random, 0.25),
                            nextNonAbsDouble(random, 0.25)
                    );
                }
            }
            else if (profession.is(VillagerProfession.BUTCHER) || profession.is(VillagerProfession.ARMORER)) {
                if (state.hasProperty(BlockStateProperties.LIT) && !state.getValue(BlockStateProperties.LIT)) {
                    Block block = state.getBlock();
                    BlockState litState = state.setValue(BlockStateProperties.LIT, true);
                    TickerManager.schedule(10, () -> block.animateTick(litState, level, pos, random));

                    for (int i = 0; i < 2; i++) {
                        block.animateTick(litState, level, pos, random);
                    }
                }
            }
        }
    }

    public static void handle(Level level, ClientBoundMooshroomShearedPayload payload) {
        Entity entity = level.getEntity(payload.entityId());
        if (entity instanceof MushroomCow mooshroom) {
            if (!ENTITIES.improvedMooshroomShearingEffects) {
                level.addParticle(ParticleTypes.EXPLOSION, mooshroom.getX(), mooshroom.getY(0.5F), mooshroom.getZ(), 0, 0, 0);
                return;
            }

            RandomSource random = mooshroom.getRandom();
            ItemParticleOption particle = new ItemParticleOption(ParticleTypes.ITEM,
                    (mooshroom.getVariant() == MushroomCow.Variant.BROWN ? Blocks.BROWN_MUSHROOM_BLOCK : Blocks.RED_MUSHROOM_BLOCK).asItem()
            );

            for (int i = 0; i < 20; i++) {
                level.addParticle(
                        particle,
                        mooshroom.getRandomX(1),
                        mooshroom.getRandomY(),
                        mooshroom.getRandomZ(1),
                        nextNonAbsDouble(random, 0.15),
                        nextDouble(random, 0.15),
                        nextNonAbsDouble(random, 0.15)
                );
            }

            mooshroom.spawnAnim();
        }
    }

    public static void handle(Level level, ClientBoundAnimalFedPayload payload) {
        Entity entity = level.getEntity(payload.animalId());
        ItemStack stack = payload.stack();

        if (entity instanceof Animal || entity instanceof Dolphin || entity instanceof Tadpole) {
            LivingEntity livingEntity = (LivingEntity) entity;
            RandomSource random = entity.getRandom();
            ModAnimalFedEffectSettings.Settings settings = ModAnimalFedEffectSettings.getSetting(entity.getType());

            if (ENTITIES.animalFeedingParticles) {
                for (int i = 0; i < 16; i++) {
                    ParticleSpawnUtil.spawnEntityFaceParticle(
                            new ItemParticleOption(ParticleTypes.ITEM, template(settings.stackReplacer().apply(stack))),
                            livingEntity, level, random, settings.offset(), ClientUtil.getPartialTicks()
                    );
                }
            }

            float volume = ENTITIES.animalFeedingSoundVolume.get();
            if (volume > 0 && !entity.isSilent()) {
                ClientUtil.playClientSound(entity, getEatSound(livingEntity, stack, settings), entity.getSoundSource(), volume, livingEntity.getVoicePitch());
            }
        }
    }

    public static void handle(Level level, ClientBoundDrankPotionPayload payload) {
        Entity entity = level.getEntity(payload.entityId());

        if (entity instanceof LivingEntity livingEntity && livingEntity.isAlive()) {
            ParticleSpawnUtil.spawnPotionRings(livingEntity);
        }
    }

    public static void handle(Level level, ClientBoundDispenseBucketPayload payload) {
        BlockPos pos = payload.pos();
        if (!ITEMS.fluidBucketUseParticles) {
            if (payload.hasVanillaFallback()) {
                RandomSource random = level.getRandom();
                for (int i = 0; i < 5; i++) {
                    ParticleSpawnUtil.sendParticles(level, ParticleTypes.SPLASH, pos.getX() + random.nextDouble(), pos.getY() + 1, pos.getZ() + random.nextDouble(), 1, 0, 0, 0, 1);
                }
            }
            return;
        }

        BlockState state = level.getBlockState(pos);

        if (state.hasProperty(BlockStateProperties.FACING)) {
            Direction direction = state.getValue(BlockStateProperties.FACING);
            pos = pos.relative(direction);
        }

        ParticleSpawnUtil.spawnBucketParticles(level, pos, payload.stack());
    }

    public static void handle(Level level, ClientBoundSheepShearPayload payload) {
        Entity entity = level.getEntity(payload.entityId());
        if (entity instanceof Sheep sheep && ENTITIES.sheepShearFluff) {
            ParticleSpawnUtil.spawnSheepFluff(sheep, 7);
        }
    }

    public static void handle(Level level, ClientBoundEntityLandInFluidPayload payload) {
        Entity entity = level.getEntity(payload.entityId());
        if (entity != null) {
            double y = payload.y();
            double yVelocity = payload.yVelocity();
            BlockPos pos = payload.pos();

            if (payload.isCauldron()) {
                EntityCauldronTicker ticker = EntityTickerManager.getTicker(entity, EntityCauldronTicker.class);
                if (ticker != null) {
                    // Using a min velocity because the synced velocity is, with default configs, too low
                    // to spawn splashes for jumping in a cauldron, which is inconsistent with the local player
                    ticker.interact(pos, Math.min(-0.3739040364667221, yVelocity), true, level.getBlockState(pos));
                }
                return;
            }

            FluidLogicAccessor accessor = (FluidLogicAccessor) entity;
            accessor.subtleEffects$getFluidDefinitionHeight().clear();
            FluidLogicAccessor.subtleEffects$updateFluidDefinitionHeight(entity, entity.getDimensions(entity.getPose()).makeBoundingBox(entity.getX(), y, entity.getZ()));
            accessor.subtleEffects$setLastTouchedFluid(ParticleSpawnUtil.preformSplash(false, true, entity, ((EntityAccessor) entity).subtleEffects$isFirstTick(), isWater -> {
                if (isWater) {
                    accessor.subtleEffects$cancelNextWaterSplash();
                }
            }, yVelocity, y, pos));
        }
    }

    public static void handle(Level level, ClientBoundCopperGolemPayload payload) {
        Entity entity = level.getEntity(payload.entityId());
        if (entity instanceof CopperGolem copperGolem) {
            RandomSource random = copperGolem.getRandom();
            ClientBoundCopperGolemPayload.Action action = payload.action();
            BlockPos pos = copperGolem.blockPosition();

            if (action == ClientBoundCopperGolemPayload.Action.WAX_ON) {
                for (int i = 0; i < random.nextIntBetweenInclusive(3, 5) * 6; i++) {
                    level.addParticle(ParticleTypes.WAX_ON,
                            copperGolem.getRandomX(1.5),
                            copperGolem.getRandomY(),
                            copperGolem.getRandomZ(1.5),
                            nextNonAbsDouble(random, 0.5F),
                            nextNonAbsDouble(random, 0.5F),
                            nextNonAbsDouble(random, 0.5F)
                    );
                }

                level.playLocalSound(copperGolem.getX(), copperGolem.getY(), copperGolem.getZ(),
                        SoundEvents.HONEYCOMB_WAX_ON, SoundSource.BLOCKS, 1, 1, false
                );
                return;
            }

            WeatheringCopper.WeatherState weatherState = copperGolem.getWeatherState();
            if (tryDoVanillaEffects(level, copperGolem, action, pos, weatherState)) {
                return;
            }

            ParticleOptions options = new BlockParticleOption(ModParticles.BLOCK_NO_MOMENTUM.get(),
                    getStateForAction(action, weatherState)
            );

            for (int i = 0; i < 20; i++) {
                level.addParticle(options,
                        copperGolem.getRandomX(1.5),
                        copperGolem.getRandomY() + nextDouble(random, 0.5),
                        copperGolem.getRandomZ(1.5),
                        0, 0, 0
                );
            }
        }
    }

    public static void handle(Level level, ClientBoundMobSpawnerSpawnPayload payload) {
        float volume = BLOCKS.monsterSpawnerSpawnMobSoundVolume.get();
        if (volume > 0) {
            RandomSource random = level.getRandom();
            level.playLocalSound(payload.pos(), ModSounds.MONSTER_SPAWNER_SPAWN_MOB.get(), SoundSource.BLOCKS, volume, (random.nextFloat() - random.nextFloat()) * 0.2F + 1, true);
        }
    }

    public static void handle(Level level, ClientBoundEntityDamagedPayload payload) {
        Entity entity = level.getEntity(payload.entityId());
        if (entity instanceof LivingEntity livingEntity && livingEntity.isAlive()) {
            Optional<Identifier> damageType = payload.damageType();
            if (damageType.isPresent() && ENTITIES.damageTaken.damageTypes.contains(damageType.get())) {
                ModDamageListeners.spawnParticles(entity, level, entity.getRandom());
            }
        }
    }

    public static void handle(Level level, ClientBoundChargedCreeperExplosionPayload payload) {
        if (!ENTITIES.chargedCreeperExplosionParticles) {
            return;
        }

        RandomSource random = level.getRandom();
        Vec3 center = payload.center();
        double x = center.x();
        double y = center.y();
        double z = center.z();

        for (int i = 0; i < 20; i++) {
            double xOffset = x + (random.nextDouble() - random.nextDouble()) * 4;
            double yOffset = y + (random.nextDouble() - random.nextDouble()) * 4;
            double zOffset = z + (random.nextDouble() - random.nextDouble()) * 4;

            level.addParticle(ModParticles.CHARGED_ELECTRICITY.get(),
                    xOffset, yOffset, zOffset,
                    nextNonAbsDouble(random, 0.5),
                    nextNonAbsDouble(random, 0.5),
                    nextNonAbsDouble(random, 0.5)
            );
        }
    }

    public static void handle(Level level, ClientBoundItemEnchantedPayload payload) {
        ModBlockConfigs.ItemEnchantedParticlesDisplayType type = BLOCKS.itemEnchantedParticlesDisplayType;
        if (type == ModBlockConfigs.ItemEnchantedParticlesDisplayType.OFF) {
            return;
        }

        BlockPos pos = payload.pos();
        RandomSource random = level.getRandom();

        for (int i = 0; i < 10; i++) {
            level.addParticle(type.particle.get(),
                    pos.getX() + 0.5 + nextNonAbsDouble(random, 0.3),
                    pos.getY() + 1 + nextNonAbsDouble(random, 0.2),
                    pos.getZ() + 0.5 + nextNonAbsDouble(random, 0.3),
                    0, 0, 0
            );
        }
    }

    public static void handle(Level level, ClientBoundFeedMooshroomPayload payload) {
        Entity entity = level.getEntity(payload.entityId());
        if (!(entity instanceof MushroomCow)) {
            return;
        }

        RandomSource random = entity.getRandom();
        List<SuspiciousStewEffects.Entry> effects = payload.effects();
        if (effects.isEmpty()) {
            if (ENTITIES.improvedBrownMooshroomFeedingEffects) {
                for (int i = 0; i < 5; i++) {
                    level.addParticle(ParticleTypes.SMOKE,
                            entity.getRandomX(1),
                            entity.getRandomY(),
                            entity.getRandomZ(1),
                            0, 0, 0
                    );
                }
                return;
            }

            mooshroomSendParticles(level, entity, random, ParticleTypes.SMOKE, 2);
            return;
        }

        int color = effects.get(random.nextInt(effects.size())).effect().value().getColor();
        ColorParticleOption colorOptions = ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, color);

        if (ENTITIES.improvedBrownMooshroomFeedingEffects) {
            for (int i = 0; i < 8; i++) {
                level.addParticle(colorOptions,
                        entity.getRandomX(1),
                        entity.getRandomY(),
                        entity.getRandomZ(1),
                        0, 0, 0
                );
            }
            return;
        }

        mooshroomSendParticles(level, entity, random, SpellParticleOption.create(ParticleTypes.EFFECT, -1, 1), 4);
    }

    private static void mooshroomSendParticles(Level level, Entity entity, RandomSource random, ParticleOptions particle, int count) {
        for (int i = 0; i < count; i++) {
            level.addParticle(particle,
                    entity.getX() + (random.nextDouble() * 0.5),
                    entity.getY(0.5),
                    entity.getZ() + (random.nextDouble() * 0.5),
                    0, random.nextDouble() * 0.2, 0
            );
        }
    }

    public static void handle(Level level, ClientBoundDecoratedPotInteractionPayload payload) {
        if (BLOCKS.decoratedPotsInteractionBubbles) {
            BlockPos pos = payload.pos();
            ParticleSpawnUtil.sendParticles(level, BubbleColumnUpParticleOptions.HALF_POP, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 7, 0, 0, 0, 0.1);
        }
    }

    private static boolean tryDoVanillaEffects(Level level, CopperGolem copperGolem, ClientBoundCopperGolemPayload.Action action, BlockPos pos, WeatheringCopper.WeatherState weatherState) {
        int stateId = Block.getId(Blocks.COPPER_BLOCK.weathering().pick(weatherState).defaultBlockState());

        if (action == ClientBoundCopperGolemPayload.Action.SCRAPE && ITEMS.axeScrapeParticlesDisplayType.get() != ReplacedParticlesDisplayType.DEFAULT) {
            level.levelEvent(copperGolem, LevelEvent.PARTICLES_SCRAPE, pos, stateId);
            return ITEMS.axeScrapeParticlesDisplayType.get() == ReplacedParticlesDisplayType.VANILLA;
        }
        else if (action == ClientBoundCopperGolemPayload.Action.WAX_OFF && ITEMS.axeWaxOffParticlesDisplayType.get() != ReplacedParticlesDisplayType.DEFAULT) {
            level.levelEvent(copperGolem, LevelEvent.PARTICLES_WAX_OFF, pos, stateId);
            return ITEMS.axeWaxOffParticlesDisplayType.get() == ReplacedParticlesDisplayType.VANILLA;
        }
        return false;
    }

    private static BlockState getStateForAction(ClientBoundCopperGolemPayload.Action action, WeatheringCopper.WeatherState weatherState) {
        if (action == ClientBoundCopperGolemPayload.Action.SCRAPE) {
            return Blocks.COPPER_GOLEM_STATUE.weathering().pick(weatherState).defaultBlockState();
        }
        return Blocks.HONEY_BLOCK.defaultBlockState();
    }

    private static SoundEvent getEatSound(LivingEntity entity, ItemStack stack, ModAnimalFedEffectSettings.Settings settings) {
        Supplier<SoundEvent> overrideSound = settings.sound();
        if (overrideSound != null) {
            return overrideSound.get();
        }
        return Util.getEntityEatSound(entity, stack);
    }

    private static DyeColor getColorForShepherdWoolFluff(int professionLevel, RandomSource random) {
        if (professionLevel >= 2 && random.nextDouble() < 0.5) {
            return DyeColor.values()[random.nextInt(DyeColor.values().length)];
        }
        return COMMON_SHEPHERD_WOOL_COLORS.get(random.nextInt(COMMON_SHEPHERD_WOOL_COLORS.size()));
    }

    private static ParticleOptions getParticleForFallingBlock(Level level, BlockPos pos, BlockState state) {
        if (Block.canSupportRigidBlock(level, pos.below())) {
            int color = getFallingBlockDustColor(level, state.getBlock(), state, pos);
            return new DustParticleOptions(color, 1);
        }
        return new BlockParticleOption(ParticleTypes.FALLING_DUST, state);
    }

    private static int getFallingBlockDustColor(Level level, Block block, BlockState state, BlockPos pos) {
        if (block instanceof FallingBlock fallingBlock) {
            return fallingBlock.getDustColor(state, level, pos);
        }

        if (block instanceof BrushableBlock brushableBlock) {
            Block turnsIntoBlock = brushableBlock.getTurnsInto();

            if (turnsIntoBlock != block) {
                return getFallingBlockDustColor(level, turnsIntoBlock, state, pos);
            }
        }

        BlockTintSource tintSource = Minecraft.getInstance().getBlockColors().getTintSource(state, 0);
        if (tintSource != null) {
            return tintSource.colorAsTerrainParticle(state, (BlockAndTintGetter) level, pos);
        }
        return -1;
    }

    // Don't convert to enum parameters, because the server will crash trying to access the client configs
    private static boolean getBlockDestroyEffectConfig(ClientBoundBlockDestroyEffectsPayload payload) {
        return switch (payload.config()) {
            case LEAVES_DECAY -> ModConfigs.BLOCKS.leavesDecayEffects;
            case FARMLAND_DESTROY -> ModConfigs.BLOCKS.farmlandDestroyEffects;
        };
    }

    private static boolean getEntityFellConfig(ClientBoundEntityFellPayload payload) {
        return switch (payload.config()) {
            case ENTITY -> ENTITIES.dustClouds.mobFell;
            case PLAYER -> ENTITIES.dustClouds.playerFell;
            case MACE -> ENTITIES.dustClouds.landMaceAttack;
            case ELYTRA -> ENTITIES.dustClouds.flyIntoWall;
        };
    }
}
