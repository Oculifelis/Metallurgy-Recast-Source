package it.hurts.metallurgy_reforged.mixin;
import net.minecraft.world.entity.monster.Strider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(Strider.class)
public interface StriderAccess {
    @Accessor("steering") net.minecraft.world.entity.ItemBasedSteering metallurgy$steering();
}
