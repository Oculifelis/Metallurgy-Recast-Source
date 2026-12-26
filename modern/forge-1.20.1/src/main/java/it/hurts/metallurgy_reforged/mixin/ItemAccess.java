package it.hurts.metallurgy_reforged.mixin;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(ItemEntity.class)
public interface ItemAccess {
    @Accessor("pickupDelay") int metallurgy$pickupDelay();
}
