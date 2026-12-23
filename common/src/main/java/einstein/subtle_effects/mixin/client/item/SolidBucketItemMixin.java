package einstein.subtle_effects.mixin.client.item;

import einstein.subtle_effects.init.ModConfigs;
import einstein.subtle_effects.init.ModParticles;
import einstein.subtle_effects.util.ParticleSpawnUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SolidBucketItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SolidBucketItem.class)
public class SolidBucketItemMixin {

    @Inject(method = "useOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;setItemInHand(Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/ItemStack;)V"))
    private void spawnPlaceEffects(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        Level level = context.getLevel();
        if (level.isClientSide()) {
            BlockPlaceContext blockContext = new BlockPlaceContext(context);
            BlockPos pos = blockContext.getClickedPos();
            ItemStack stack = blockContext.getItemInHand();

            if (stack.is(Items.POWDER_SNOW_BUCKET)) {
                if (ModConfigs.ITEMS.powderSnowBucketUseParticles) {
                    RandomSource random = level.getRandom();
                    ParticleSpawnUtil.spawnBucketParticles(level, random, pos, ModParticles.SNOW.get(), random.nextDouble());
                }

                if (ModConfigs.ITEMS.powderSnowBucketBlockPlaceSound) {
                    var soundSet = Blocks.POWDER_SNOW.defaultBlockState().getSounds(level);
                    soundSet.placeSound().ifPresent((event) ->
                            level.playSound(context.getPlayer(), pos, event, SoundSource.BLOCKS, (soundSet.volume() + 1) / 2, soundSet.pitch() * 0.8F)
                    );
                }
            }
        }
    }
}
