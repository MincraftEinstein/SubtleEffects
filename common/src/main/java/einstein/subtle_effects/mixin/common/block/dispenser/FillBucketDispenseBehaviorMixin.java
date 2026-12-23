package einstein.subtle_effects.mixin.common.block.dispenser;

import com.llamalad7.mixinextras.sugar.Local;
import einstein.subtle_effects.networking.PayloadSender;
import einstein.subtle_effects.networking.clientbound.ClientBoundDispenseBucketPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.FillBucketDispenseBehavior;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FillBucketDispenseBehavior.class)
public class FillBucketDispenseBehaviorMixin {

    @Inject(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/dispenser/DispenseBehavior;consumeWithRemainder(Lnet/minecraft/core/dispenser/BlockSource;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/core/dispenser/DispenseBehavior$DispenseResult;"))
    private void execute(BlockSource source, ItemStack dispensed, CallbackInfoReturnable<ItemStack> cir, @Local(name = "pickup") ItemStack pickup) {
        ItemStack stackCopy = pickup.copy();
        if (!stackCopy.isEmpty()) {
            BlockPos pos = source.pos();
            PayloadSender.sendToClientsTracking(source.level(), pos, new ClientBoundDispenseBucketPayload(stackCopy, pos, false));
        }
    }

}