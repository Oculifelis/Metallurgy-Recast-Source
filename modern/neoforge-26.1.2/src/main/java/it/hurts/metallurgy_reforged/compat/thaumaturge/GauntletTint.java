package it.hurts.metallurgy_reforged.compat.thaumaturge;

import com.leclowndu93150.thaumaturge.api.wands.WandCap;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import com.leclowndu93150.thaumaturge.registry.TTWandParts;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** The gauntlet colour for a Caster's Gauntlet fitted with Metallurgy finger caps: the middle tone of the metal's ingot. */
public final class GauntletTint {
    /** The ARGB colour, or 0 when the gauntlet's cap is not one of ours. */
    public static int color(ItemStack stack) {
        WandCap cap = WandVisHelper.partsOf(stack).cap();
        Identifier id = cap == null ? null : TTWandParts.caps().getKey(cap);
        if (id == null || !id.getNamespace().equals("metallurgy") || !id.getPath().startsWith(CastersGauntletCompat.CAP_PREFIX)) return 0;
        return CapArtPack.tint(id.getPath().substring(CastersGauntletCompat.CAP_PREFIX.length()));
    }

    private GauntletTint() {}
}
