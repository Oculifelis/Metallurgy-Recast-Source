package it.hurts.metallurgy_reforged.world;
import it.hurts.metallurgy_reforged.config.ConfigFiles;
import it.hurts.metallurgy_reforged.effect.VersionBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Shared logic behind the Metallurgy placement filters and retrogen. */
public final class OreFilters {
    private static final Set<String> WARNED=ConcurrentHashMap.newKeySet();
    public static boolean nearLava(WorldGenLevel level,BlockPos pos,int radius,float fallback,RandomSource random) {
        BlockPos.MutableBlockPos cursor=new BlockPos.MutableBlockPos();
        for(int x=-radius;x<=radius;x++) for(int y=-radius;y<=radius;y++) for(int z=-radius;z<=radius;z++)
            if(level.getBlockState(cursor.setWithOffset(pos,x,y,z)).is(Blocks.LAVA)) return true;
        return fallback>0 && random.nextFloat()<fallback;
    }
    public static boolean outerIslands(BlockPos pos,int minDistance) {
        long x=pos.getX(),z=pos.getZ();return x*x+z*z>=(long)minDistance*minDistance;
    }
    public static boolean warm(WorldGenLevel level,BlockPos pos,float minTemperature) {
        return level.getBiome(new BlockPos(pos.getX(),64,pos.getZ())).value().getBaseTemperature()>=minTemperature;
    }
    public static boolean biome(WorldGenLevel level,BlockPos pos,TagKey<Biome> tag) {return level.getBiome(pos).is(tag);}
    public static boolean nearFortress(WorldGenLevel level,BlockPos pos) {return VersionBridge.nearFortress(level,pos.getX()>>4,pos.getZ()>>4);}
    /** Old config: veinSize 0 still turns an ore off for one more release. */
    public static boolean legacyEnabled(String metal) {
        int size;
        try {size=ConfigFiles.oreInt(metal,"veinSize",1);} catch(RuntimeException missing) {return true;}
        if(size!=0) return true;
        if(WARNED.add(metal)) org.slf4j.LoggerFactory.getLogger("metallurgy").warn("The old config setting veinSize=0 still turns off {} ore, but it will be removed in the next release. Empty the biome tag #metallurgy:has_ore/{} with a datapack instead.",metal,metal);
        return false;
    }
    /** Every Metallurgy ore and vein placed feature the generator's biomes can use, in step order. */
    public static List<Holder<PlacedFeature>> ownFeatures(ChunkGenerator generator) {
        LinkedHashSet<Holder<PlacedFeature>> found=new LinkedHashSet<>();
        for(Holder<Biome> biome:generator.getBiomeSource().possibleBiomes())
            for(var step:generator.getBiomeGenerationSettings(biome).features())
                for(Holder<PlacedFeature> feature:step) if(!featureId(feature).isEmpty()) found.add(feature);
        return List.copyOf(found);
    }
    /** "metallurgy:ore_x" or "metallurgy:vein_x", else empty. */
    public static String featureId(Holder<PlacedFeature> feature) {
        String key=feature.unwrapKey().map(String::valueOf).orElse("");
        int split=key.lastIndexOf(" / ");
        if(split<0) return "";
        String id=key.substring(split+3).replace("]","");
        return id.startsWith("metallurgy:ore_") || id.startsWith("metallurgy:vein_")?id:"";
    }
    /** Same seed for a chunk and feature every time, so retrogen output is repeatable. */
    public static RandomSource retrogenRandom(long worldSeed,int chunkX,int chunkZ,Holder<PlacedFeature> feature) {
        return RandomSource.create(worldSeed^(chunkX*341873128712L+chunkZ*132897987541L)^featureId(feature).hashCode());
    }
    private OreFilters() {}
}
