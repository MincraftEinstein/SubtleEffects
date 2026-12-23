package einstein.subtle_effects.init;

import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

import java.util.function.Function;


public class ModRenderTypes {

    public static final Function<Identifier, RenderType> ENTITY_PARTICLE_TRANSLUCENT_RENDER_TYPE = Util.memoize((texture) -> {
        var state = RenderSetup.builder(stage -> RenderPipelines.particle(new RenderPipelines.ParticleParameters(ModPipelines.CUSTOM_TRANSLUCENT, stage)))
                .withTexture("Sampler0", texture)
                .useLightmap()
                .useOverlay()
                .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE)
                .createRenderSetup();
        return RenderType.create("subtle_effects:entity_particle_translucent", state);
    });

    public static RenderType entityParticleTranslucent(Identifier texture) {
        return ENTITY_PARTICLE_TRANSLUCENT_RENDER_TYPE.apply(texture);
    }

    public static void init() {
    }
}
