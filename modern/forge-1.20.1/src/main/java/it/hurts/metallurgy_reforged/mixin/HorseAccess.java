package it.hurts.metallurgy_reforged.mixin;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(AbstractHorse.class)
public interface HorseAccess {
    @Accessor("inventory") net.minecraft.world.SimpleContainer metallurgy$inventory();
}
