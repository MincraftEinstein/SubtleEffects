package einstein.subtle_effects.particle;

import einstein.subtle_effects.particle.option.DirectionParticleOptions;
import einstein.subtle_effects.util.Util;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

public class CommandBlockParticle extends SingleQuadParticle {

    private final double xStart;
    private final double yStart;
    private final double zStart;
    private final Direction direction;

    public CommandBlockParticle(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, Direction direction, TextureAtlasSprite sprite) {
        super(level, x, y, z, xSpeed, ySpeed, zSpeed, sprite);
        xd = xSpeed;
        yd = ySpeed;
        zd = zSpeed;
        xStart = x;
        yStart = y;
        zStart = z;
        xo = x + xSpeed;
        yo = y + ySpeed;
        zo = z + zSpeed;
        this.x = xo;
        this.y = yo;
        this.z = zo;
        this.direction = direction;
        quadSize = 0.1F;
        hasPhysics = false;
        lifetime = 50;
        float shade = Math.clamp(level.getRandom().nextFloat(), 0.6F, 1);
        setColor(shade, shade, shade);
    }

    @Override
    public void tick() {
        if (age++ >= lifetime) {
            remove();
        }

        float $$0 = (float) age / lifetime;
        $$0 = 1 - $$0;
        float $$1 = 1 - $$0;
        $$1 *= $$1;
        $$1 *= $$1;
        xo = x;
        yo = y;
        zo = z;
        x = xStart + xd * $$0 + (($$1 * 1.2) * -direction.getStepX());
        y = yStart + yd * $$0 + (($$1 * 1.2) * -direction.getStepY());
        z = zStart + zd * $$0 + (($$1 * 1.2) * -direction.getStepZ());
    }

    @Override
    public void move(double x, double y, double z) {
        setBoundingBox(getBoundingBox().move(x, y, z));
        setLocationFromBoundingbox();
    }

    @Override
    protected Layer getLayer() {
        return Layer.OPAQUE;
    }

    @Override
    public int getLightCoords(float partialTick) {
        return Util.PARTICLE_LIGHT_COLOR;
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<DirectionParticleOptions> {

        @Override
        public Particle createParticle(DirectionParticleOptions type, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            return new CommandBlockParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, type.direction(), sprites.get(random));
        }
    }
}
