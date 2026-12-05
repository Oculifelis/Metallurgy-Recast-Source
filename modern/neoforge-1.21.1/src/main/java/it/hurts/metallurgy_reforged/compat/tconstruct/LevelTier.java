package it.hurts.metallurgy_reforged.compat.tconstruct;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** The Metallurgy harvest tiers above netherite (metallurgy:level_5 to level_7) as Tinkers' sees them.
 * Tinkers' only knows the vanilla tiers; HarvestTiersMixin routes these ids here. */
public record LevelTier(int level) implements Tier {
    public static final int MAX=7;
    private static final LevelTier[] ALL=new LevelTier[MAX+1];
    static {for(int i=0;i<=MAX;i++) ALL[i]=new LevelTier(i);}
    public static LevelTier of(int level) {return level>=0 && level<=MAX?ALL[level]:null;}
    public static TagKey<Block> incorrect(int level) {return TagKey.create(Registries.BLOCK,ResourceLocation.fromNamespaceAndPath("metallurgy","incorrect_for_level_"+level));}
    /** metallurgy:level_N to its tier, or null when the id is not one of ours. */
    public static LevelTier byId(ResourceLocation id) {
        if(!id.getNamespace().equals("metallurgy") || !id.getPath().startsWith("level_")) return null;
        try {return of(Integer.parseInt(id.getPath().substring(6)));} catch(NumberFormatException e) {return null;}
    }
    public ResourceLocation id() {return ResourceLocation.fromNamespaceAndPath("metallurgy","level_"+level);}
    /** Harvest level of any tier on the Metallurgy scale (wood/gold 0 to netherite 4, then 5 to 7). */
    public static int levelOf(Tier tier) {
        if(tier instanceof LevelTier ours) return ours.level;
        if(tier instanceof Tiers vanilla) return switch(vanilla) {case WOOD,GOLD->0;case STONE->1;case IRON->2;case DIAMOND->3;case NETHERITE->4;};
        var tag=tier.getIncorrectBlocksForDrops().location();
        if(tag.getNamespace().equals("metallurgy") && tag.getPath().startsWith("incorrect_for_level_")) {
            try {return Integer.parseInt(tag.getPath().substring(20));} catch(NumberFormatException ignored) {}
        }
        return 0;
    }
    /** Lowest Metallurgy level that can harvest the block. */
    public static int required(BlockState state) {
        for(int i=0;i<=MAX;i++) if(!state.is(incorrect(i))) return i;
        return MAX+1;
    }
    @Override public int getUses() {return 0;}
    @Override public float getSpeed() {return 1;}
    @Override public float getAttackDamageBonus() {return 0;}
    @Override public TagKey<Block> getIncorrectBlocksForDrops() {return incorrect(level);}
    @Override public int getEnchantmentValue() {return 0;}
    @Override public Ingredient getRepairIngredient() {return Ingredient.EMPTY;}
}
