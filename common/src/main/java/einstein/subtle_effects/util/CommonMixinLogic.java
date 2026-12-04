package einstein.subtle_effects.util;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import einstein.subtle_effects.init.ModConfigs;
import einstein.subtle_effects.init.ModParticles;
import einstein.subtle_effects.util.accesssors.FrustumGetter;
import einstein.subtle_effects.util.accesssors.ParticleAccessor;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.particles.SimpleParticleType;

import static einstein.subtle_effects.init.ModConfigs.GENERAL;

public class CommonMixinLogic {

    public static SimpleParticleType replaceBucketEvaporationSmoke(Operation<SimpleParticleType> original) {
        if (ModConfigs.ITEMS.waterEvaporateFromBucketSteam) {
            return ModParticles.STEAM.get();
        }
        return original.call();
    }

    public static boolean shouldRenderParticle(Particle particle, Camera camera) {
        if (!GENERAL.enableParticleCulling.get()) {
            return true;
        }

        if (particle.getRenderType() == ParticleRenderType.CUSTOM) {
            return true;
        }

        ParticleAccessor accessor = ((ParticleAccessor) particle);
        if (accessor.subtleEffects$shouldIgnoreCulling()) {
            return true;
        }

        Minecraft minecraft = Minecraft.getInstance();
        Frustum frustum = ((FrustumGetter) minecraft.levelRenderer).subtleEffects$getCullingFrustum();
        if (frustum != null && frustum.isVisible(particle.getBoundingBox())) {
            // noinspection ConstantConditions
            if (GENERAL.cullParticlesInUnloadedChunks.get() && !Util.isChunkLoaded(minecraft.level, accessor.getX(), accessor.getZ())) {
                return false;
            }

            int distance = GENERAL.particleRenderDistance.get() * 16;
            return accessor.subtleEffects$wasForced() || camera.getPosition().distanceToSqr(accessor.getX(), accessor.getY(), accessor.getZ()) < distance * distance;
        }
        return false;
    }
}
