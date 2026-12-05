package it.hurts.metallurgy_reforged.mixin;
import it.hurts.metallurgy_reforged.compat.thaumaturge.GauntletTint;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
/** Caster's Gauntlet tints its gauntlet by a fixed table of cap metals; Metallurgy finger caps get their own metal's colour. */
@Pseudo
@Mixin(targets="com.bocha.castersgauntlet.client.ClientItemModelRegistration$GauntletColor")
public abstract class GauntletColorMixin {
    @Shadow @Final private int index;
    @Inject(method="calculate",at=@At("HEAD"),cancellable=true,require=0)
    private void metallurgy$fingerCaps(ItemStack stack,@Nullable ClientLevel level,@Nullable LivingEntity entity,CallbackInfoReturnable<Integer> callback) {
        if(index!=1 && index!=2) return;
        int color=GauntletTint.color(stack);
        if(color!=0) callback.setReturnValue(color);
    }
}
