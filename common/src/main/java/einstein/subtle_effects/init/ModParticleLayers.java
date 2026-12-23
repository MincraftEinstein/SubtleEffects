package einstein.subtle_effects.init;

import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlas;

public class ModParticleLayers {

    @SuppressWarnings("deprecation")
    public static final SingleQuadParticle.Layer BLENDED = new SingleQuadParticle.Layer(
            true,
            TextureAtlas.LOCATION_PARTICLES,
            stage -> RenderPipelines.particle(new RenderPipelines.ParticleParameters(ModPipelines.BLENDED, stage))
    );

    public static void init() {
    }

    public static SingleQuadParticle.Layer getBlendedOrTransparent() {
        if (ModConfigs.GENERAL.allowUsingBlendedRenderType.get()) {
            return BLENDED;
        }
        return SingleQuadParticle.Layer.TRANSLUCENT;
    }
}
