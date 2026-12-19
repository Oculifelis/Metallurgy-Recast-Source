package it.hurts.metallurgy_reforged.compat.miapi;

import net.minecraft.world.item.ItemStack;
import smartin.miapi.item.modular.ModularItem;
import smartin.miapi.modules.properties.mining.MiningLevelProperty;

/** Truly Modular keeps a tool's mining level in its parts, not in its tier. Loaded only beside that mod. */
public final class MiapiLevels {
    public static boolean modular(ItemStack held) {return held.getItem() instanceof ModularItem;}
    /** Parts that are no pickaxe report level 0. */
    public static boolean canMine(ItemStack held,int level) {return MiningLevelProperty.getMiningLevel("pickaxe",held)>=Math.max(1,level);}
    private MiapiLevels() {}
}
