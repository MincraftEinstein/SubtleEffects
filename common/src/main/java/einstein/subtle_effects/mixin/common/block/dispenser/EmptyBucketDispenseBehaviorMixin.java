package einstein.subtle_effects.mixin.common.block.dispenser;

import einstein.subtle_effects.networking.PayloadSender;
import einstein.subtle_effects.networking.clientbound.ClientBoundDispenseBucketPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.EmptyBucketDispenseBehavior;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EmptyBucketDispenseBehavior.class)
public class EmptyBucketDispenseBehaviorMixin {

    @Inject(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/dispenser/DispenseBehavior;consumeWithRemainder(Lnet/minecraft/core/dispenser/BlockSource;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/core/dispenser/DispenseBehavior$DispenseResult;"))
    private void execute(BlockSource source, ItemStack dispensed, CallbackInfoReturnable<ItemStack> cir) {
        ItemStack pickupStack = new ItemStack(dispensed.getItem());
        if (!pickupStack.isEmpty()) {
            BlockPos pos = source.pos();
            PayloadSender.sendToClientsTracking(source.level(), pos, new ClientBoundDispenseBucketPayload(pickupStack, pos, false));
        }
    }

}