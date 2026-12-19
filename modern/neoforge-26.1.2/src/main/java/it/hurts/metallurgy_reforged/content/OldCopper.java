package it.hurts.metallurgy_reforged.content;

import it.hurts.metallurgy_reforged.compat.spartan.SpartanIntegration;
import it.hurts.metallurgy_reforged.fluid.FluidContent;
import net.minecraft.resources.Identifier;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.*;

/** Minecraft has its own copper here, so ids saved by older versions load as the vanilla counterpart. */
public final class OldCopper {
    public static final Map<String,String> ITEMS=new LinkedHashMap<>(),BLOCKS=new LinkedHashMap<>(),FLUIDS=new LinkedHashMap<>(),SPARTAN=new LinkedHashMap<>();
    static {
        for(String form:List.of("ingot","nugget","sword","axe","pickaxe","shovel","hoe","helmet","chestplate","leggings","boots","ore","block"))
            ITEMS.put("copper_"+form,"minecraft:copper_"+form);
        ITEMS.put("copper_raw","minecraft:raw_copper");
        ITEMS.put("copper_raw_block","minecraft:raw_copper_block");
        // Lava is the only molten bucket vanilla has.
        ITEMS.put("copper_bucket","minecraft:lava_bucket");

        BLOCKS.put("copper_ore","minecraft:copper_ore");
        BLOCKS.put("copper_raw_block","minecraft:raw_copper_block");
        // Placed blocks take the waxed form, so old builds never change color.
        BLOCKS.put("copper_block","minecraft:waxed_copper_block");
        // A lake of old molten copper turns solid instead of setting fires.
        BLOCKS.put("molten_copper","minecraft:waxed_copper_block");
        decoration("copper_engraved_block","waxed_chiseled_copper");
        decoration("copper_large_bricks","waxed_cut_copper");
        decoration("copper_bricks","waxed_cut_copper");
        decoration("copper_crystals","waxed_copper_block");
        decoration("copper_hazard_block","waxed_copper_block");
        decoration("copper_reinforced_glass","waxed_copper_grate");

        FLUIDS.put("copper","minecraft:lava");
        FLUIDS.put("flowing_copper","minecraft:flowing_lava");

        for(String weapon:List.of("dagger","longsword","katana","saber","rapier","greatsword","warhammer","spear","halberd","pike","lance","battleaxe","glaive","parrying_dagger"))
            spartan(weapon,"copper_"+weapon);
        spartan("hammer","copper_battle_hammer");
        spartan("mace","copper_flanged_mace");
        spartan("staff","copper_quarterstaff");
        spartan("throwing_knife","throwing_knife_copper");
        spartan("throwing_axe","tomahawk_copper");
        spartan("javelin","javelin_copper");
        spartan("boomerang","boomerang_copper");
        spartan("longbow","longbow_copper_strengthened");
        spartan("crossbow","heavy_crossbow_copper_strengthened");
    }
    private static void decoration(String old,String vanilla) {ITEMS.put(old,"minecraft:"+vanilla);BLOCKS.put(old,"minecraft:"+vanilla);}
    private static void spartan(String old,String weapon) {SPARTAN.put(old+"_copper",SpartanIntegration.SPARTAN+":"+weapon);}

    static void register() {
        alias(Content.ITEMS,ITEMS);alias(Content.BLOCKS,BLOCKS);alias(FluidContent.FLUIDS,FLUIDS);
        if(ModList.get().isLoaded(SpartanIntegration.SPARTAN)) alias(Content.ITEMS,SPARTAN);
    }
    private static void alias(DeferredRegister<?> registry,Map<String,String> ids) {ids.forEach((old,current)->registry.addAlias(Content.id(old),Identifier.parse(current)));}
    private OldCopper() {}
}
