package it.hurts.metallurgy_reforged.compat.tconstruct.mixin;

import it.hurts.metallurgy_reforged.compat.tconstruct.LevelTier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Tier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tinkers' HarvestTiers only knows the vanilla tiers; this teaches it metallurgy:level_5 to level_7. */
@Pseudo
@Mixin(targets="slimeknights.tconstruct.library.utils.HarvestTiers",remap=false)
public abstract class HarvestTiersMixin {
    @Inject(method="byName(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/world/item/Tier;",at=@At("HEAD"),cancellable=true,require=0)
    private static void metallurgy$byName(ResourceLocation id,CallbackInfoReturnable<Tier> callback) {
        var tier=LevelTier.byId(id);if(tier!=null) callback.setReturnValue(tier);
    }
    @Inject(method="tierId(Lnet/minecraft/world/item/Tier;)Lnet/minecraft/resources/ResourceLocation;",at=@At("HEAD"),cancellable=true,require=0)
    private static void metallurgy$tierId(Tier tier,CallbackInfoReturnable<ResourceLocation> callback) {
        if(tier instanceof LevelTier ours) callback.setReturnValue(ours.id());
    }
    @Inject(method="getId(Lnet/minecraft/world/item/Tier;)Lnet/minecraft/resources/ResourceLocation;",at=@At("HEAD"),cancellable=true,require=0)
    private static void metallurgy$getId(Tier tier,CallbackInfoReturnable<ResourceLocation> callback) {
        if(tier instanceof LevelTier ours) callback.setReturnValue(ours.id());
    }
    @Inject(method="sortKey(Lnet/minecraft/world/item/Tier;)I",at=@At("HEAD"),cancellable=true,require=0)
    private static void metallurgy$sortKey(Tier tier,CallbackInfoReturnable<Integer> callback) {
        if(tier instanceof LevelTier ours) callback.setReturnValue(100+ours.level());
    }
}
