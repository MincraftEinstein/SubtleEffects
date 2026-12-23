package einstein.subtle_effects.init;

import com.mojang.renderpearl.api.pipeline.*;
import net.minecraft.client.renderer.pipeline.variant.ParticleRenderPipelineVariant;


public class ModPipelines {

    private static final BlendFunction ALPHA_BLEND = new BlendFunction(BlendFactor.SRC_ALPHA, BlendFactor.ONE_MINUS_SRC_ALPHA);

    public static final ParticleRenderPipelineVariant CUSTOM_TRANSLUCENT = new ParticleRenderPipelineVariant(
            "subtle_effects_custom_translucent",
            new ColorTargetState(BlendFunction.TRANSLUCENT),
            DepthStencilState.DEFAULT,
            true, false
    );

    public static final ParticleRenderPipelineVariant BLENDED = new ParticleRenderPipelineVariant(
            "subtle_effects_blended",
            new ColorTargetState(ALPHA_BLEND),
            new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false),
            true, false
    );

    public static void init() {
    }

}