package it.hurts.metallurgy_reforged.mixin;
import net.minecraft.world.entity.animal.Pig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(Pig.class)
public interface PigAccess {
    @Accessor("steering") net.minecraft.world.entity.ItemBasedSteering metallurgy$steering();
}
