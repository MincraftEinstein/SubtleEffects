package einstein.subtle_effects.particle;

import einstein.subtle_effects.data.color_providers.ColorProviderType;
import einstein.subtle_effects.init.ModConfigs;
import einstein.subtle_effects.particle.option.ColorProviderParticleOptions;
import einstein.subtle_effects.util.accesssors.ParticleAccessor;
import einstein.subtle_effects.util.SparkType;
import einstein.subtle_effects.util.Util;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Vector3f;

import java.util.List;

public class SparkParticle extends SingleQuadParticle {

    public static final List<Integer> DEFAULT_COLORS = List.of(0xFFD800, 0xFF6A00);
    public static final List<Integer> SOUL_COLORS = List.of(0x60F5FA, 0x01A7AC);
    public static final List<Integer> BLAZE_COLORS = List.of(0xFFF847, 0xFFD528, 0xD17800, 0x8B3401);
    public static final List<Integer> COPPER_COLORS = List.of(0x46824D, 0x99EB99);
    public static final List<Integer> SPAWNER_COLORS = List.of(0xD968E3, 0xAC35A1);

    protected SparkParticle(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, float lifeTimeModifier, TextureAtlasSprite sprite) {
        super(level, x, y, z, xSpeed, ySpeed, zSpeed, sprite);
        friction = 0.96F;
        gravity = -0.1F;
        xd = (xd * 0.1) + xSpeed;
        yd = (yd * 0.1) + ySpeed;
        zd = (zd * 0.1) + zSpeed;
        int i = random.nextInt(11);
        quadSize *= (0.75F * i / 10) * ModConfigs.GENERAL.sparksScale.get();
        lifetime = (int) (20 / (random.nextFloat() * 0.8 + 0.2) * i / lifeTimeModifier);
        lifetime = Math.max(lifetime, 1);
        hasPhysics = true;
        speedUpWhenYMotionIsBlocked = true;
    }

    public static ColorProviderParticleOptions create(SparkType sparkType, RandomSource random) {
        return create(sparkType, random, DEFAULT_COLORS);
    }

    public static ColorProviderParticleOptions create(SparkType sparkType, ColorProviderType.ColorProvider colorProvider) {
        return new ColorProviderParticleOptions(sparkType.getType().get(), colorProvider);
    }

    public static ColorProviderParticleOptions create(SparkType sparkType, RandomSource random, List<Integer> colors) {
        return new ColorProviderParticleOptions(sparkType.getType().get(), colors.get(random.nextInt(colors.size())));
    }

    public void setColor(ColorProviderParticleOptions options) {
        Vector3f color = options.provider().provideColor(level, x, y, z, random);
        setColor(color.x(), color.y(), color.z());
    }

    @Override
    protected Layer getLayer() {
        return Layer.OPAQUE;
    }

    @Override
    public float getQuadSize(float partialTicks) {
        return quadSize * Math.clamp((age + partialTicks) / lifetime * 32, 0, 1);
    }

    @Override
    public int getLightCoords(float partialTick) {
        return Util.PARTICLE_LIGHT_COLOR;
    }

    public record LongLifeProvider(SpriteSet sprites) implements ParticleProvider<ColorProviderParticleOptions> {

        @Override
        public Particle createParticle(ColorProviderParticleOptions options, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            SparkParticle particle = new SparkParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, 10, sprites.get(random));
            particle.setColor(options);
            return particle;
        }
    }

    public record ShortLifeProvider(SpriteSet sprites) implements ParticleProvider<ColorProviderParticleOptions> {

        @Override
        public Particle createParticle(ColorProviderParticleOptions options, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            SparkParticle particle = new SparkParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, 20, sprites.get(random));
            particle.setColor(options);
            return particle;
        }
    }

    public record FloatingProvider(SpriteSet sprites) implements ParticleProvider<ColorProviderParticleOptions> {

        @Override
        public Particle createParticle(ColorProviderParticleOptions options, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            SparkParticle particle = new SparkParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, 20, sprites.get(random));
            ((ParticleAccessor) particle).setGravity(0);
            particle.setColor(options);
            return particle;
        }
    }

    public record MetalProvider(SpriteSet sprites) implements ParticleProvider<ColorProviderParticleOptions> {

        @Override
        public Particle createParticle(ColorProviderParticleOptions options, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            SparkParticle particle = new SparkParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, 20, sprites.get(random));
            ((ParticleAccessor) particle).setGravity(1);
            particle.setColor(options);
            return particle;
        }
    }
}
