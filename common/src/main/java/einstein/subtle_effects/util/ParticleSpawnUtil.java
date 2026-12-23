package einstein.subtle_effects.util;

import einstein.subtle_effects.configs.ModBlockConfigs;
import einstein.subtle_effects.data.FluidDefinition;
import einstein.subtle_effects.data.color_providers.ConstantColorProvider;
import einstein.subtle_effects.init.ModConfigs;
import einstein.subtle_effects.init.ModParticles;
import einstein.subtle_effects.mixin.client.item.BucketItemAccessor;
import einstein.subtle_effects.networking.PayloadSender;
import einstein.subtle_effects.networking.clientbound.ClientBoundEntityFellPayload;
import einstein.subtle_effects.particle.EnderEyePlacedRingParticle;
import einstein.subtle_effects.particle.SparkParticle;
import einstein.subtle_effects.particle.emitter.SplashEmitter;
import einstein.subtle_effects.particle.option.*;
import einstein.subtle_effects.ticking.tickers.TickerManager;
import einstein.subtle_effects.util.accesssors.FluidDefinitionAccessor;
import einstein.subtle_effects.util.accesssors.FluidLogicAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.*;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

import static einstein.subtle_effects.init.ModConfigs.*;
import static einstein.subtle_effects.util.MathUtil.*;
import static einstein.subtle_effects.util.Util.template;
import static net.minecraft.util.Mth.nextFloat;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;

public class ParticleSpawnUtil {

    public static void sendParticles(Level level, ParticleOptions type, double x, double y, double z, int count, double xDist, double yDist, double zDist, double speed) {
        sendParticles(level, type, false, false, x, y, z, count, xDist, yDist, zDist, speed);
    }

    public static void sendParticles(Level level, ParticleOptions type, boolean overrideLimiter, boolean alwaysShow, double x, double y, double z, int count, double xDist, double yDist, double zDist, double speed) {
        RandomSource random = level.getRandom();
        if (count == 0) {
            level.addParticle(type, overrideLimiter, false, x, y, z, speed * xDist, speed * yDist, speed * zDist);
            return;
        }

        for (int i = 0; i < count; ++i) {
            level.addParticle(type, overrideLimiter, alwaysShow,
                    x + random.nextGaussian() * xDist,
                    y + random.nextGaussian() * yDist,
                    z + random.nextGaussian() * zDist,
                    random.nextGaussian() * speed,
                    random.nextGaussian() * speed,
                    random.nextGaussian() * speed
            );
        }
    }

    public static void spawnParticlesAroundBlock(ParticleOptions particle, Level level, BlockPos pos, RandomSource random, int perSideChance) {
        spawnParticlesAroundBlock(particle, level, pos, random, 0.0625F, perSideChance > 0 ? direction -> random.nextInt(perSideChance) != 0 : null);
    }

    public static void spawnParticlesAroundBlock(ParticleOptions particle, Level level, BlockPos pos, RandomSource random, float offset, @Nullable Predicate<Direction> predicate) {
        for (Direction direction : Direction.values()) {
            if (predicate != null && predicate.test(direction)) {
                return;
            }

            BlockPos relativePos = pos.relative(direction);
            if (!level.getBlockState(relativePos).isSolidRender()) {
                spawnParticlesOnSide(particle, offset, direction, level, pos, random, 0, 0, 0);
            }
        }
    }

    public static void spawnParticlesOnSide(ParticleOptions particle, float offset, Direction direction, Level level, BlockPos pos, RandomSource random, double xSpeed, double ySpeed, double zSpeed) {
        double offsetFromCenter = 0.5 + offset;
        Direction.Axis axis = direction.getAxis();
        double xOffset = axis == Direction.Axis.X ? 0.5 + offsetFromCenter * direction.getStepX() : random.nextFloat();
        double yOffset = axis == Direction.Axis.Y ? 0.5 + offsetFromCenter * direction.getStepY() : random.nextFloat();
        double zOffset = axis == Direction.Axis.Z ? 0.5 + offsetFromCenter * direction.getStepZ() : random.nextFloat();
        level.addParticle(particle, pos.getX() + xOffset, pos.getY() + yOffset, pos.getZ() + zOffset, xSpeed, ySpeed, zSpeed);
    }

    public static void spawnFallDustClouds(Entity entity, float distance, int fallDamage, ClientBoundEntityFellPayload.TypeConfig config) {
        Level level = entity.level();
        if (level.isClientSide() && entity.equals(Minecraft.getInstance().player)) {
            spawnEntityFellParticles((LivingEntity) entity, entity.getY(), distance, fallDamage, ENTITIES.dustClouds.playerFell);
        }
        else if (level instanceof ServerLevel serverLevel) {
            PayloadSender.sendToClientsTracking(
                    entity instanceof ServerPlayer player ? player : null,
                    serverLevel, entity.blockPosition(),
                    new ClientBoundEntityFellPayload(entity.getId(), entity.getY(), distance, fallDamage, config)
            );
        }
    }

    public static void spawnCreatureMovementDustClouds(LivingEntity entity, Level level, RandomSource random, int YSpeedModifier) {
        if (ModConfigs.ENTITIES.dustClouds.mobRunning) {
            spawnCreatureMovementDustCloudsNoConfig(entity, level, random, YSpeedModifier);
        }
    }

    public static void spawnCreatureMovementDustCloudsNoConfig(LivingEntity entity, Level level, RandomSource random, int YSpeedModifier) {
        if (ENTITIES.dustClouds.preventWhenRaining && level.isRainingAt(entity.blockPosition())) {
            return;
        }

        if (entity.isInvisible()) {
            return;
        }

        level.addParticle(ModParticles.LARGE_DUST_CLOUD.get(),
                entity.position().x + entity.getBbWidth() * random.nextDouble() - 1,
                entity.getY() + Math.max(Math.min(random.nextFloat(), 0.5), 0.2),
                entity.position().z + entity.getBbWidth() * random.nextDouble() - 1,
                0,
                random.nextDouble() * YSpeedModifier,
                0
        );
    }

    public static void spawnCmdBlockParticles(Level level, Vec3 pos, RandomSource random, BiPredicate<Direction, Vec3> directionValidator) {
        for (Direction direction : Direction.values()) {
            Vec3 endPos = pos.relative(direction, 1);
            Vec3 relativePos = endPos.relative(direction, -0.5);

            if (random.nextDouble() < BLOCKS.commandBlockParticlesDensity.get()) {
                if (directionValidator.test(direction, endPos)) {
                    Vec3 speed = pos.vectorTo(relativePos).offsetRandom(random, 1);
                    level.addParticle(new DirectionParticleOptions(ModParticles.COMMAND_BLOCK.get(), direction), endPos.x(), endPos.y(), endPos.z(), speed.x(), speed.y(), speed.z());
                }
            }
        }
    }

    public static void spawnHeatedWaterParticles(Level level, BlockPos pos, RandomSource random, boolean isFalling, double height, boolean steamConfig, boolean boilingConfig) {
        int brightness = level.getBrightness(LightLayer.BLOCK, pos);
        height -= 0.1;

        switch (BLOCKS.steam.spawnLogic) {
            case NEAR_LAVA -> {
                for (int x = -1; x < 2; x++) {
                    for (int y = -1; y < 2; y++) {
                        for (int z = -1; z < 2; z++) {
                            if (level.getFluidState(pos.offset(x, y, z)).is(FluidTags.LAVA)) {
                                spawnHeatedWaterParticles(level, pos, random, isFalling, height, steamConfig, boilingConfig, brightness);
                            }
                        }
                    }
                }
            }
            case BRIGHTNESS -> {
                if (brightness > BLOCKS.steam.steamingThreshold.get() || level.getBlockState(pos.below()).is(Blocks.MAGMA_BLOCK)) {
                    spawnHeatedWaterParticles(level, pos, random, isFalling, height, steamConfig, boilingConfig, brightness);
                }
            }
        }
    }

    private static void spawnHeatedWaterParticles(Level level, BlockPos pos, RandomSource random, boolean isFalling, double height, boolean steamConfig, boolean boilingConfig, int brightness) {
        if (steamConfig) {
            if (!isFalling && !Util.isSolidOrNotEmpty(level, pos.above())) {
                level.addParticle(ModParticles.STEAM.get(),
                        pos.getX() + random.nextDouble(),
                        pos.getY() + 0.875 + nextDouble(random, 0.5),
                        pos.getZ() + random.nextDouble(),
                        0, 0, 0
                );
            }
        }

        if (boilingConfig && brightness >= BLOCKS.steam.boilingThreshold.get()) {
            level.addParticle(ParticleTypes.BUBBLE,
                    pos.getX() + random.nextDouble(),
                    Math.clamp(random.nextDouble(), pos.getY(), pos.getY() + height),
                    pos.getZ() + random.nextDouble(),
                    0, 0, 0
            );
        }
    }

    public static void spawnEntityFellParticles(LivingEntity entity, double y, float distance, int fallDamage, boolean config) {
        if (!config || entity.is(EntityTypeTags.FALL_DAMAGE_IMMUNE)) {
            return;
        }

        if (entity.isInvisible()) {
            return;
        }

        if (fallDamage <= 0 && !((entity instanceof AbstractHorse) && distance > (entity instanceof Camel ? 0.5 : 1))) {
            return;
        }

        if (entity.isInWater() || entity.isInLava() || entity.isInPowderSnow) {
            return;
        }

        Level level = entity.level();
        RandomSource random = entity.getRandom();

        if (ENTITIES.dustClouds.preventWhenRaining && level.isRainingAt(entity.blockPosition())) {
            return;
        }

        if (!level.getFluidState(entity.getOnPos().atY(Mth.floor(y))).isEmpty()) {
            return;
        }

        if (fallDamage < 4) {
            for (int i = 0; i < 5; i++) {
                level.addParticle(ModParticles.SMALL_DUST_CLOUD.get(),
                        entity.getRandomX(1),
                        y + Math.max(Math.min(random.nextFloat(), 0.5), 0.2),
                        entity.getRandomZ(1),
                        0.3 * nextSign(random),
                        random.nextDouble(),
                        0.3 * nextSign(random)
                );
            }
            return;
        }

        for (int i = 0; i < 10; i++) {
            level.addParticle(ModParticles.LARGE_DUST_CLOUD.get(),
                    entity.getRandomX(1),
                    y + Math.max(Math.min(random.nextFloat(), 0.5), 0.2),
                    entity.getRandomZ(1),
                    0.5 * nextSign(random),
                    random.nextDouble() * 3,
                    0.5 * nextSign(random)
            );
        }
    }

    // Should be roughly the same as LivingEntity.spawnItemParticles()
    public static void spawnEntityFaceParticle(ParticleOptions options, LivingEntity entity, Level level, RandomSource random, Vec3 offset, float partialTick) {
        spawnEntityFaceParticle(options, entity, level, random,
                new Vec3((random.nextFloat() - 0.5) * 0.3, -random.nextFloat() * 0.6 - 0.3, 0.6).add(offset),
                new Vec3((random.nextFloat() - 0.5) * 0.1, (Math.random() * 0.1 + 0.1) + 0.05, 0), partialTick
        );
    }

    public static void spawnEntityFaceParticle(ParticleOptions options, LivingEntity entity, Level level, RandomSource random, Vec3 offset, Vec3 speed, float partialTick) {
        speed = speed.xRot(toRadians(-entity.getViewXRot(partialTick)));
        speed = speed.yRot(toRadians(-entity.getViewYRot(partialTick)));
        spawnEntityFaceParticle(options, entity, level, offset, speed, partialTick);
    }

    public static void spawnEntityFaceParticle(ParticleOptions options, LivingEntity entity, Level level, Vec3 offset, Vec3 speed, float partialTick) {
        spawnEntityHeadParticle(options, entity, level, offset.add(0, 0, 0.6), speed, partialTick);
    }

    public static void spawnEntityHeadParticle(ParticleOptions options, LivingEntity entity, Level level, Vec3 pos, Vec3 speed, float partialTick) {
        pos = pos.xRot(toRadians(-entity.getViewXRot(partialTick)));
        pos = pos.yRot(toRadians(-entity.getViewYRot(partialTick)));
        pos = pos.add(entity.getX(), entity.getEyeY(), entity.getZ());
        level.addParticle(options, pos.x(), pos.y(), pos.z(), speed.x(), speed.y(), speed.z());
    }

    public static void spawnEnderEyePlacementParticles(BlockPos pos, RandomSource random, Level level, int color) {
        if (BLOCKS.enderEyePlacedRings.get()) {
            level.addParticle(new ColorProviderParticleOptions(ModParticles.ENDER_EYE_PLACED_RING.get(), color),
                    pos.getX() + 0.5, pos.getY() + 0.8125 + EnderEyePlacedRingParticle.SIZE, pos.getZ() + 0.5,
                    0, 0, 0
            );
        }

        if (BLOCKS.enderEyePlacedParticlesDisplayType.get() != ModBlockConfigs.EnderEyePlacedParticlesDisplayType.VANILLA) {
            spawnEndPortalParticles(level, pos, random, new ColorProviderParticleOptions(ModParticles.SHORT_SPARK.get(), color), 16);
        }
    }

    public static void spawnEndPortalParticles(Level level, BlockPos pos, RandomSource random, ParticleOptions particle, int count) {
        for (int i = 0; i < count; ++i) {
            if (random.nextDouble() < BLOCKS.endPortalFrameParticlesDensity.get()) {
                level.addParticle(particle,
                        pos.getX() + 0.5 + nextNonAbsDouble(random, 0.25),
                        pos.getY() + 0.9375,
                        pos.getZ() + 0.5 + nextNonAbsDouble(random, 0.25),
                        0, 0, 0
                );
            }
        }
    }

    public static void spawnParticlesAroundShape(ParticleOptions particle, Level level, BlockPos pos, BlockState state, int count, Supplier<Vec3> particleSpeed, float offset) {
        if (state.hasProperty(DOUBLE_BLOCK_HALF)) {
            DoubleBlockHalf half = state.getValue(DOUBLE_BLOCK_HALF);
            BlockPos oppositePos = pos.relative(half.getDirectionToOther());
            BlockState oppositeState = level.getBlockState(oppositePos);

            if (oppositeState.is(state.getBlock()) && oppositeState.hasProperty(DOUBLE_BLOCK_HALF)) {
                if (half.getOtherHalf().equals(oppositeState.getValue(DOUBLE_BLOCK_HALF))) {
                    spawnParticlesAroundShape(particle, level, oppositePos, state,
                            direction ->
                                    (half == DoubleBlockHalf.LOWER && direction == Direction.UP)
                                            || (half == DoubleBlockHalf.UPPER && direction == Direction.DOWN),
                            count, particleSpeed, offset
                    );
                }
            }
        }
        else if (state.hasProperty(CHEST_TYPE) && state.hasProperty(HORIZONTAL_FACING)) {
            ChestType type = state.getValue(CHEST_TYPE);
            if (type != ChestType.SINGLE) {
                BlockPos oppositePos = ChestBlock.getConnectedBlockPos(pos, state);
                BlockState oppositeState = level.getBlockState(oppositePos);

                if (oppositeState.is(state.getBlock()) && oppositeState.hasProperty(CHEST_TYPE) && oppositeState.hasProperty(HORIZONTAL_FACING)) {
                    if (type.getOpposite().equals(oppositeState.getValue(CHEST_TYPE)) && oppositeState.getValue(HORIZONTAL_FACING) == state.getValue(HORIZONTAL_FACING)) {
                        spawnParticlesAroundShape(particle, level, oppositePos, state,
                                direction -> direction == ChestBlock.getConnectedDirection(state),
                                count, particleSpeed, offset
                        );
                    }
                }
            }
        }

        spawnParticlesAroundShape(particle, level, pos, state, null, count, particleSpeed, offset);
    }

    public static void spawnParticlesAroundShape(ParticleOptions particle, Level level, BlockPos pos, BlockState state, @Nullable Predicate<Direction> predicate, int count, Supplier<Vec3> particleSpeed, float offset) {
        RandomSource random = level.getRandom();

        state.getShape(level, pos).forAllBoxes((minX, minY, minZ, maxX, maxY, maxZ) -> {
            for (Direction direction : Direction.values()) {
                if (predicate != null && predicate.test(direction)) {
                    continue;
                }

                BlockPos relativePos = pos.relative(direction);
                if (level.getBlockState(relativePos).isSolidRender()) {
                    continue;
                }

                Direction.Axis axis = direction.getAxis();
                Direction.AxisDirection axisDirection = direction.getAxisDirection();
                boolean isPositive = axisDirection == Direction.AxisDirection.POSITIVE;

                for (int i = 0; i < count; i++) {
                    double xOffset = axis == Direction.Axis.X ? (isPositive ? maxX : minX) : Mth.nextDouble(random, minX, maxX);
                    double yOffset = axis == Direction.Axis.Y ? (isPositive ? maxY : minY) : Mth.nextDouble(random, minY, maxY);
                    double zOffset = axis == Direction.Axis.Z ? (isPositive ? maxZ : minZ) : Mth.nextDouble(random, minZ, maxZ);
                    Vec3 speed = particleSpeed.get();

                    level.addParticle(particle,
                            pos.getX() + xOffset + (offset * axisDirection.getStep()),
                            pos.getY() + yOffset + (offset * axisDirection.getStep()),
                            pos.getZ() + zOffset + (offset * axisDirection.getStep()),
                            speed.x(), speed.y(), speed.z()
                    );
                }
            }
        });
    }

    public static void spawnHammeringWorkstationParticles(BlockPos pos, RandomSource random, Level level) {
        float pointX = random.nextFloat();
        float pointZ = random.nextFloat();

        for (int i2 = 0; i2 < 20; i2++) {
            int xSign = nextSign(random);
            int zSign = nextSign(random);

            level.addParticle(SparkParticle.create(SparkType.METAL, random),
                    pos.getX() + pointX,
                    pos.getY() + 1,
                    pos.getZ() + pointZ,
                    nextFloat(random, 0.1F, 0.2F) * xSign,
                    nextFloat(random, 0.1F, 0.2F),
                    nextFloat(random, 0.1F, 0.2F) * zSign
            );
        }
    }

    public static void spawnCompostParticles(Level level, BlockPos pos, ParticleOptions particle, double xSpeed, double ySpeed, double zSpeed) {
        RandomSource random = level.getRandom();
        BlockState state = level.getBlockState(pos);

        if (state.getBlock() instanceof ComposterBlock) {
            for (int i = 0; i < 10; i++) {
                level.addParticle(particle,
                        pos.getX() + 0.5 + MathUtil.nextNonAbsDouble(random, 0.3),
                        pos.getY() + 0.1875 + (0.125 * state.getValue(ComposterBlock.LEVEL)),
                        pos.getZ() + 0.5 + MathUtil.nextNonAbsDouble(random, 0.3),
                        xSpeed, ySpeed, zSpeed);
            }
        }
    }

    public static void spawnBucketParticles(Level level, BlockPos pos, ItemStack stack) {
        if (level.isClientSide()) {
            RandomSource random = level.getRandom();
            if (stack.getItem() instanceof BucketItemAccessor bucket) {
                if (!ITEMS.fluidBucketUseParticles) {
                    return;
                }

                Fluid content = bucket.getContent();
                FluidDefinition fluidDefinition = ((FluidDefinitionAccessor) content).subtleEffects$getFluidDefinition();

                if (fluidDefinition != null) {
                    if (fluidDefinition.is(Fluids.WATER) && level.environmentAttributes().getValue(EnvironmentAttributes.WATER_EVAPORATES, pos)) {
                        return;
                    }

                    if (level.getFluidState(pos.above()).getAmount() >= 5) {
                        return;
                    }

                    float fluidHeight = level.getFluidState(pos).getHeight(level, pos);
                    spawnBucketParticles(level, random, pos, Util.getParticleForFluid(content), fluidHeight == 0 ? 1 : fluidHeight);
                }
            }
            else if (stack.is(Items.POWDER_SNOW_BUCKET) && ModConfigs.ITEMS.powderSnowBucketUseParticles) {
                spawnBucketParticles(level, random, pos, ModParticles.SNOW.get(), random.nextDouble());
            }
        }
    }

    public static void spawnBucketParticles(Level level, RandomSource random, BlockPos pos, ParticleOptions particle, double height) {
        if (particle != null) {
            for (int i = 0; i < 16; i++) {
                int xSign = nextSign(random);
                int zSign = nextSign(random);

                level.addParticle(particle,
                        pos.getX() + 0.5 + (nextDouble(random, 0.5) * xSign),
                        pos.getY() + height,
                        pos.getZ() + 0.5 + (nextDouble(random, 0.5) * zSign),
                        nextDouble(random, 0.15F) * xSign,
                        nextDouble(random, 0.35F),
                        nextDouble(random, 0.15F) * zSign
                );
            }
        }
    }

    public static void spawnGrindstoneUsedParticles(Level level, BlockPos pos, BlockState state, RandomSource random) {
        if (BLOCKS.grindstoneUseParticles) {
            if (state.hasProperty(GrindstoneBlock.FACING) && state.hasProperty(GrindstoneBlock.FACE)) {
                Direction direction = state.getValue(GrindstoneBlock.FACING);
                AttachFace face = state.getValue(GrindstoneBlock.FACE);
                Direction side = face == AttachFace.CEILING ? Direction.DOWN : Direction.UP;

                for (int i = 0; i < 20; i++) {
                    spawnParticlesOnSide(SparkParticle.create(SparkType.METAL, random), 0, side, level, pos, random,
                            nextFloat(random, 0.1F, 0.2F) * (direction.getStepX() * 1.5),
                            face == AttachFace.CEILING ? 0 : nextFloat(random, 0.1F, 0.2F),
                            nextFloat(random, 0.1F, 0.2F) * (direction.getStepZ() * 1.5)
                    );
                }
            }
        }
    }

    public static void spawnStonecutterParticles(Level level, ItemStack stack, BlockPos pos, BlockState state) {
        if (!BLOCKS.stonecutterUseParticles) {
            return;
        }

        RandomSource random = level.getRandom();

        if (state.hasProperty(StonecutterBlock.FACING)) {
            Direction direction = state.getValue(StonecutterBlock.FACING).getClockWise();

            for (int i = 0; i < 16; i++) {
                spawnParticlesOnSide(new ItemParticleOption(ParticleTypes.ITEM, template(stack)),
                        -0.125F, Direction.UP, level, pos, random,
                        nextFloat(random, 0.1F, 0.2F) * (direction.getStepX() * 1.5),
                        nextFloat(random, 0.1F, 0.2F),
                        nextFloat(random, 0.1F, 0.2F) * (direction.getStepZ() * 1.5)
                );
            }
        }
    }

    public static FluidDefinition preformSplash(boolean waterOnly, boolean allFluids, Entity entity, boolean firstTick, Consumer<Boolean> successConsumer, double yVelocity, double entityY, BlockPos pos) {
        Level level = entity.level();
        if (!level.isClientSide() || firstTick) {
            return null;
        }

        FluidState fluidState = level.getFluidState(pos);
        if (fluidState.isEmpty()) {
            return null;
        }

        FluidDefinition fluidDefinition = ((FluidDefinitionAccessor) fluidState.getType()).subtleEffects$getFluidDefinition();
        if (fluidDefinition != null) {
            if (ENTITIES.splashes.ignoreWaterloggedBlocks.get()) {
                BlockState state = level.getBlockState(pos);
                if (state.hasProperty(BlockStateProperties.WATERLOGGED) && state.getValue(BlockStateProperties.WATERLOGGED)) {
                    return null;
                }
            }

            FluidLogicAccessor accessor = (FluidLogicAccessor) entity;
            double fluidDefinitionHeight = accessor.subtleEffects$getFluidDefinitionHeight().getDouble(fluidDefinition);

            BlockPos abovePos = pos.above();
            if (fluidDefinitionHeight > 0 && level.getBlockState(abovePos).isAir() && level.getFluidState(abovePos).isEmpty()) {
                boolean isWater = fluidDefinition.is(FluidTags.WATER);

                if (waterOnly == isWater || allFluids) {
                    if (!fluidDefinition.is(accessor.subtleEffects$getLastTouchedFluid())) {
                        fluidDefinition.splashType().ifPresent(splashType -> {
                            if (spawnSplashEffects(entity, level, fluidDefinition.id(), entityY + fluidDefinitionHeight, yVelocity)) {
                                successConsumer.accept(isWater);
                            }
                        });
                    }
                }

                return fluidDefinition;
            }
        }

        return null;
    }

    public static boolean spawnSplashEffects(Entity entity, Level level, Identifier fluidDefinitionId, double y, double yVelocity) {
        if (!ENTITIES.splashes.splashEffects.get()) {
            return false;
        }

        if (ENTITIES.splashes.entityBlocklist.get().contains(entity.getType())) {
            return false;
        }

        if (entity.isSpectator()) {
            return false;
        }

        if (yVelocity <= -ENTITIES.splashes.splashVelocityThreshold.get()) {
            double offset = y + 0.01;
            if (offset <= y + entity.getBbHeight()) {
                level.addAlwaysVisibleParticle(SplashEmitter.createForEntity(entity, fluidDefinitionId, yVelocity), true,
                        entity.getX(),
                        offset,
                        entity.getZ(),
                        0, 0, 0
                );
                return true;
            }
        }
        return false;
    }

    public static void spawnUnderwaterBlockBreakBubbles(Level level, BlockPos pos, BlockState state, boolean success) {
        if (success && BLOCKS.underwaterBlockBreakBubbles) {
            boolean nearWater = false;
            for (Direction direction : Direction.values()) {
                BlockPos relativePos = pos.relative(direction);
                FluidState relativeFluidState = level.getFluidState(relativePos);
                BlockState relativeState = level.getBlockState(pos);
                if (direction == Direction.UP && level.getBlockState(relativePos).isAir()) {
                    break;
                }

                if (relativeFluidState.is(FluidTags.WATER) && relativeFluidState.getAmount() >= 7 && !Block.isFaceFull(relativeState.getCollisionShape(level, pos), direction.getOpposite())) {
                    nearWater = true;
                    break;
                }
            }

            if (nearWater) {
                TickerManager.schedule(7, () -> {
                    FluidState newFluidState = level.getFluidState(pos);
                    if (newFluidState.is(FluidTags.WATER) && newFluidState.getAmount() >= 7) {
                        spawnParticlesAroundShape(ParticleTypes.BUBBLE, level, pos, state,
                                direction -> {
                                    BlockPos relativePos = pos.relative(direction);
                                    return Block.isFaceFull(level.getBlockState(relativePos).getCollisionShape(level, relativePos), direction.getOpposite());
                                },
                                3, () -> new Vec3(0, 0, 0), 0
                        );
                    }
                });
            }
        }
    }

    public static void spawnPotionRings(LivingEntity entity) {
        Minecraft minecraft = Minecraft.getInstance();
        if (entity instanceof Player player) {
            if (player.equals(minecraft.player) && !ENTITIES.humanoids.potionRingsDisplayType.get().test(minecraft)) {
                return;
            }
        }

        ItemStack useItem = entity.getUseItem();
        if (useItem.has(DataComponents.POTION_CONTENTS)) {
            Level level = entity.level();
            PotionContents contents = useItem.get(DataComponents.POTION_CONTENTS);

            // noinspection all
            if (contents.hasEffects()) {
                level.addParticle(new PotionRingParticleOptions(ModParticles.POTION_EMITTER.get(),
                                new ConstantColorProvider(contents.getColor()), Util.isHarmful(contents), entity.getId()),
                        entity.getX(),
                        entity.getY(),
                        entity.getZ(),
                        0, 0, 0
                );
            }
        }
    }

    public static void spawnSheepFluff(Sheep sheep, int count) {
        RandomSource random = sheep.getRandom();
        SheepFluffParticleOptions particle = new SheepFluffParticleOptions(sheep.getColor(), sheep.getId(), sheep.hasCustomName() && sheep.getName().getString().equals("jeb_"));

        for (int i = 0; i < count; i++) {
            sheep.level().addParticle(particle,
                    sheep.getRandomX(0.5),
                    sheep.getY(0.5),
                    sheep.getRandomZ(0.5),
                    nextNonAbsDouble(random),
                    random.nextDouble(),
                    nextNonAbsDouble(random)
            );
        }
    }

    public static void spawnProjectileSplat(Projectile projectile, Level level, RandomSource random, ParticleType<ProjectileSplatParticleOptions> particle) {
        Vec3 delta = projectile.getDeltaMovement();
        Vec3 position = projectile.position();
        BlockHitResult result = level.clip(new ClipContext(position,
                position.add(delta),
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                projectile
        ));

        if (result.getType() != HitResult.Type.MISS) {
            Direction direction = result.getDirection();
            BlockPos pos = result.getBlockPos();
            BlockState state = level.getBlockState(pos);
            Vec3 location = result.getLocation();

            if (!state.getCollisionShape(level, pos).isEmpty()) {
                Direction opposite = direction.getOpposite();
                Direction.Axis axis = opposite.getAxis();
                double offset = direction.getAxisDirection().getStep() * Mth.nextDouble(random, 0.001, 0.002);

                level.addParticle(new ProjectileSplatParticleOptions(particle, opposite, pos),
                        axis == Direction.Axis.X ? location.x() + offset : location.x(),
                        axis == Direction.Axis.Y ? location.y() + offset : location.y(),
                        axis == Direction.Axis.Z ? location.z() + offset : location.z(),
                        0, 0, 0
                );
            }
        }
    }

    public static void torchFlowerParticles(BlockState state, Level level, BlockPos pos, RandomSource random, double yOffset, double xzOffset) {
        Vec3 offsetPos = getFlowerPos(state, pos, random, 0.2, yOffset, xzOffset);

        if (BLOCKS.torchflowerSmoke.isEnabled() && random.nextInt(3) == 0) {
            // noinspection all
            level.addParticle(BLOCKS.torchflowerSmoke.getParticle().get(),
                    offsetPos.x(),
                    offsetPos.y(),
                    offsetPos.z(),
                    0, 0, 0
            );
        }

        if (BLOCKS.torchflowerFlames && random.nextInt(5) == 0) {
            level.addParticle(ParticleTypes.FLAME,
                    offsetPos.x(),
                    offsetPos.y(),
                    offsetPos.z(),
                    0, 0, 0
            );
        }
    }

    public static void witherRoseParticles(BlockState state, Level level, BlockPos pos, RandomSource random, double yOffsetMin) {
        Vec3 offsetPos = getFlowerPos(state, pos, random, yOffsetMin, 0.2, 0.125);

        for (int i = 0; i < 3; i++) {
            if (random.nextBoolean()) {
                level.addParticle(ParticleTypes.SMOKE,
                        offsetPos.x(),
                        offsetPos.y(),
                        offsetPos.z(),
                        0, 0, 0
                );
            }
        }
    }

    public static void eyeBlossomParticles(BlockState state, Level level, BlockPos pos, RandomSource random, double yOffsetMin) {
        if (random.nextInt(20) == 0) {
            double scale = 0.5 + random.nextDouble();
            Vec3 offsetPos = getFlowerPos(state, pos, random, yOffsetMin, 0.2, 0.125);
            level.addParticle(
                    new TrailParticleOption(
                            offsetPos.add(new Vec3(
                                    nextNonAbsDouble(random, 0.5),
                                    random.nextDouble() + (0.5 - yOffsetMin),
                                    nextNonAbsDouble(random, 0.5)
                            ).scale(scale)), 0xFC7812, (int) (20 * scale)),
                    offsetPos.x(),
                    offsetPos.y(),
                    offsetPos.z(),
                    0, 0, 0
            );
        }
    }

    public static Vec3 getFlowerPos(BlockState state, BlockPos pos, RandomSource random, double yOffsetMin, double yOffset, double xzOffset) {
        return Vec3.atCenterOf(pos).add(state.getOffset(pos)).add(
                nextNonAbsDouble(random, xzOffset),
                Mth.nextDouble(random, yOffsetMin, yOffset),
                nextNonAbsDouble(random, xzOffset)
        );
    }
}
