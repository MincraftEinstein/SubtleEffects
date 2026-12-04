package einstein.subtle_effects.mixin.client.compat;

import com.moulberry.mixinconstraints.annotations.IfModLoaded;
import einstein.subtle_effects.util.accesssors.ChestAccessor;
import net.minecraft.world.level.block.entity.ChestLidController;
import noobanidus.mods.lootr.block.entities.LootrChestBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@IfModLoaded("lootr")
@Mixin(value = LootrChestBlockEntity.class, remap = false)
public abstract class ForgeLootrChestBlockEntityMixin implements ChestAccessor {

    @Override
    @Accessor("chestLidController")
    public abstract ChestLidController subtleEffects$getLidController();
}
