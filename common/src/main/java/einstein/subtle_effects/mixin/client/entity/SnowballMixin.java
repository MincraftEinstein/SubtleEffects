package einstein.subtle_effects.mixin.client.entity;

import einstein.subtle_effects.init.ModConfigs;
import einstein.subtle_effects.init.ModParticles;
import einstein.subtle_effects.init.ModSounds;
import einstein.subtle_effects.util.ParticleSpawnUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableBallProjectile;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ThrowableBallProjectile.class)
public class SnowballMixin {

    @Inject(method = "handleEntityEvent", at = @At("TAIL"))
    private void handleEntityEvent(byte event, CallbackInfo ci) {
        //noinspection ConstantValue
        if (event == EntityEvent.DEATH && (Object) this instanceof Snowball snowball) {
            Level level = snowball.level();
            RandomSource random = snowball.getRandom();

            if (ModConfigs.ITEMS.projectiles.snowballPoofsHaveSnowflakes) {
                for (int i = 0; i < 8; i++) {
                    level.addParticle(ModParticles.SNOW.get(),
                            snowball.getX(), snowball.getY(), snowball.getZ(),
                            0, 0, 0
                    );
                }
            }

            float volume = ModConfigs.ITEMS.projectiles.snowballPoofSoundVolume.get();
            if (volume > 0) {
                level.playSound(
                        Minecraft.getInstance().player,
                        snowball.getX(), snowball.getY(), snowball.getZ(),
                        ModSounds.SNOWBALL_POOF.get(),
                        snowball.getSoundSource(),
                        volume,
                        Mth.nextFloat(random, 0.7F, 1.2F)
                );
            }

            if (ModConfigs.ITEMS.projectiles.snowballSplatParticles) {
                ParticleSpawnUtil.spawnProjectileSplat(snowball, level, random, ModParticles.SNOWBALL_SPLAT.get());
            }
        }
    }
}
