package it.hurts.metallurgy_reforged.world;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/** metallurgy:ribbon_vein. The spec fields sit beside "type" in 26.3 feature JSON. */
public record RibbonVeinFeature(RibbonVeinSpec spec) implements Feature {
    public static final MapCodec<RibbonVeinFeature> CODEC=RibbonVeinSpec.MAP_CODEC.xmap(RibbonVeinFeature::new,RibbonVeinFeature::spec);
    @Override public MapCodec<RibbonVeinFeature> codec() {return CODEC;}
    @Override public boolean place(WorldGenLevel level,ChunkGenerator generator,RandomSource random,BlockPos origin) {return RibbonVeins.place(level,origin,spec);}
}
