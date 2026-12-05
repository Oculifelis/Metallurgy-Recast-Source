package it.hurts.metallurgy_reforged.compat.tconstruct.mixin;

import it.hurts.metallurgy_reforged.compat.tconstruct.LevelTier;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ToolMaterial;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tinkers' HarvestTiers only knows the vanilla tiers; this teaches it metallurgy:level_5 to level_7.
 * Neo Tinkers' names its methods tierId/getId/sortKey, the 26.2/26.3 fork getName/rank; each injector is optional. */
@Pseudo
@Mixin(targets="slimeknights.tconstruct.library.utils.HarvestTiers",remap=false)
public abstract class HarvestTiersMixin {
    @Inject(method="byName(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/world/item/ToolMaterial;",at=@At("HEAD"),cancellable=true,require=0)
    private static void metallurgy$byName(Identifier id,CallbackInfoReturnable<ToolMaterial> callback) {
        var tier=LevelTier.byId(id);if(tier!=null) callback.setReturnValue(tier);
    }
    @Inject(method={"tierId(Lnet/minecraft/world/item/ToolMaterial;)Lnet/minecraft/resources/Identifier;",
        "getId(Lnet/minecraft/world/item/ToolMaterial;)Lnet/minecraft/resources/Identifier;",
        "getName(Lnet/minecraft/world/item/ToolMaterial;)Lnet/minecraft/resources/Identifier;"},at=@At("HEAD"),cancellable=true,require=0)
    private static void metallurgy$id(ToolMaterial tier,CallbackInfoReturnable<Identifier> callback) {
        var id=LevelTier.id(tier);if(id!=null) callback.setReturnValue(id);
    }
    @Inject(method={"sortKey(Lnet/minecraft/world/item/ToolMaterial;)I","rank(Lnet/minecraft/world/item/ToolMaterial;)I"},at=@At("HEAD"),cancellable=true,require=0)
    private static void metallurgy$rank(ToolMaterial tier,CallbackInfoReturnable<Integer> callback) {
        int level=LevelTier.ours(tier);if(level>=0) callback.setReturnValue(100+level);
    }
}
