package it.hurts.metallurgy_reforged.compat.tconstruct;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import java.util.IdentityHashMap;
import java.util.Map;

/** The Metallurgy harvest tiers (metallurgy:level_0 to level_7) as Tinkers' sees them.
 * ToolMaterial is a record, so each level is one cached instance; HarvestTiersMixin routes the ids here. */
public final class LevelTier {
    public static final int MAX=7;
    private static final ToolMaterial[] ALL=new ToolMaterial[MAX+1];
    private static final Map<ToolMaterial,Integer> LEVELS=new IdentityHashMap<>();
    static {
        for(int i=0;i<=MAX;i++) {
            ALL[i]=new ToolMaterial(incorrect(i),0,1,0,0,TagKey.create(Registries.ITEM,Identifier.fromNamespaceAndPath("metallurgy","level_"+i+"_repair")));
            LEVELS.put(ALL[i],i);
        }
    }
    public static ToolMaterial of(int level) {return level>=0 && level<=MAX?ALL[level]:null;}
    public static TagKey<Block> incorrect(int level) {return TagKey.create(Registries.BLOCK,Identifier.fromNamespaceAndPath("metallurgy","incorrect_for_level_"+level));}
    /** metallurgy:level_N to its tier, or null when the id is not one of ours. */
    public static ToolMaterial byId(Identifier id) {
        if(!id.getNamespace().equals("metallurgy") || !id.getPath().startsWith("level_")) return null;
        try {return of(Integer.parseInt(id.getPath().substring(6)));} catch(NumberFormatException e) {return null;}
    }
    /** Our level for one of our materials, or -1. */
    public static int ours(ToolMaterial material) {var level=LEVELS.get(material);return level==null?-1:level;}
    public static Identifier id(ToolMaterial material) {int level=ours(material);return level<0?null:Identifier.fromNamespaceAndPath("metallurgy","level_"+level);}
    /** Harvest level of any tier on the Metallurgy scale (wood/gold 0 to netherite 4, then 5 to 7). */
    public static int levelOf(ToolMaterial material) {
        if(material==null) return 0;
        int level=ours(material);if(level>=0) return level;
        var tag=material.incorrectBlocksForDrops().location();
        if(tag.getNamespace().equals("metallurgy") && tag.getPath().startsWith("incorrect_for_level_")) {
            try {return Integer.parseInt(tag.getPath().substring(20));} catch(NumberFormatException ignored) {}
        }
        if(tag.getNamespace().equals("minecraft")) return switch(tag.getPath()) {
            case "incorrect_for_stone_tool","incorrect_for_copper_tool"->1;
            case "incorrect_for_iron_tool"->2;
            case "incorrect_for_diamond_tool"->3;
            case "incorrect_for_netherite_tool"->4;
            default->0;
        };
        return 0;
    }
    /** Lowest Metallurgy level that can harvest the block. */
    public static int required(BlockState state) {
        for(int i=0;i<=MAX;i++) if(!state.is(incorrect(i))) return i;
        return MAX+1;
    }
    private LevelTier() {}
}
