package it.hurts.metallurgy_reforged.world;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Ribbon veins shaped like vanilla copper and iron veins. Writes only inside the origin chunk. */
public final class RibbonVeins {
    public static final double TOGGLE_SCALE=80,RIDGE_SCALE=24,SELECT_SCALE=16,RIDGE_WIDTH=0.08,DENSITY=0.7;
    private record Noises(VeinNoise toggle,VeinNoise ridgeA,VeinNoise ridgeB,VeinNoise select) {}
    private static final Map<Long,Noises> CACHE=new ConcurrentHashMap<>();

    public static double threshold(String rarity) {
        return switch(rarity) {case "common"->0.32;case "rare"->0.44;case "very_rare"->0.50;default->0.38;};
    }
    public static boolean place(WorldGenLevel level,BlockPos origin,RibbonVeinSpec spec) {
        if(spec.ores().isEmpty() || spec.filler().isEmpty()) return false;
        if(spec.dimension().isPresent() && !level.getLevel().dimension().equals(spec.dimension().get())) return false;
        long seed=level.getSeed()^salt(spec);
        if(CACHE.size()>64) CACHE.clear();
        Noises noise=CACHE.computeIfAbsent(seed,RibbonVeins::noises);
        double threshold=threshold(spec.rarity());
        int x0=(origin.getX()>>4)<<4,z0=(origin.getZ()>>4)<<4;
        int weights=0;for(var f:spec.filler()) weights+=f.weight();
        BlockState oreA=spec.ores().get(0).defaultBlockState(),oreB=spec.ores().get(spec.ores().size()-1).defaultBlockState();
        boolean allowA = oreEnabled(level, oreA);
        boolean allowB = oreEnabled(level, oreB);
        // Deepslate variants go where the vein replaces deepslate, or everywhere when its filler is all deepslate-like stone.
        boolean deep=!spec.deepslateOres().isEmpty();
        BlockState deepA=deep?spec.deepslateOres().get(0).defaultBlockState():oreA,deepB=deep?spec.deepslateOres().get(spec.deepslateOres().size()-1).defaultBlockState():oreB;
        boolean deepFiller=deep;
        for(var f:spec.filler()) if(!f.block().defaultBlockState().is(BlockTags.DEEPSLATE_ORE_REPLACEABLES)) deepFiller=false;
        BlockPos.MutableBlockPos cursor=new BlockPos.MutableBlockPos();
        boolean placed=false;
        for(int cy=Math.floorDiv(spec.minY(),4)*4;cy<=spec.maxY();cy+=4) for(int cx=0;cx<16;cx+=4) for(int cz=0;cz<16;cz+=4) {
            int mx=x0+cx+2,my=cy+2,mz=z0+cz+2;
            double strength=strength(noise.toggle(),mx,my,mz,spec.minY(),spec.maxY())-threshold;
            if(strength<=0) continue;
            if(spec.biomes().isPresent() && !level.getBiome(cursor.set(mx,my,mz)).is(spec.biomes().get())) continue;
            double oreChance=Math.min(0.3,0.1+strength*1.5);
            for(int dx=0;dx<4;dx++) for(int dy=0;dy<4;dy++) for(int dz=0;dz<4;dz++) {
                int x=x0+cx+dx,y=cy+dy,z=z0+cz+dz;
                if(y<spec.minY() || y>spec.maxY()) continue;
                if(!inRibbon(noise.ridgeA(),noise.ridgeB(),x,y,z)) continue;
                long hash=hash(seed,x,y,z);
                if(unit(hash)>=DENSITY) continue;
                cursor.set(x,y,z);
                BlockState old=level.getBlockState(cursor);
                if(!old.is(spec.replace())) continue;
                BlockState state;
                if(unit(hash*0x9E3779B97F4A7C15L+7)<oreChance) {
                    boolean a=noise.select().sample(x/SELECT_SCALE,y/SELECT_SCALE,z/SELECT_SCALE)>0;
                    if (a ? !allowA : !allowB) continue;
                    state=deep && (deepFiller || old.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES))?(a?deepA:deepB):(a?oreA:oreB);
                }
                else state=filler(spec,weights,unit(hash*0xC2B2AE3D27D4EB4FL+11));
                level.setBlock(cursor,state,2);placed=true;
            }
        }
        return placed;
    }
    // Ribbon homes can span dimensions. An empty per-metal tag disables that metal
    // everywhere, while a populated tag leaves the ribbon's own biome rule in charge.
    private static boolean oreEnabled(WorldGenLevel level, BlockState ore) {
        var id = BuiltInRegistries.BLOCK.getKey(ore.getBlock());
        String metal = it.hurts.metallurgy_reforged.material.Materials.oreMetal(id.toString());
        if (metal == null) return true;
        if (!OreFilters.legacyEnabled(metal)) return false;
        var tag = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BIOME, id.withPath("has_ore/" + metal));
        return level.registryAccess().lookup(net.minecraft.core.registries.Registries.BIOME).orElseThrow()
                .get(tag).map(biomes -> biomes.size() > 0).orElse(true);
    }

    private static Noises noises(long seed) {return new Noises(new VeinNoise(seed),new VeinNoise(seed*31+1),new VeinNoise(seed*31+2),new VeinNoise(seed*31+3));}
    /** Toggle noise less a taper near the top and bottom of the range. */
    public static double strength(VeinNoise toggle,double x,double y,double z,int minY,int maxY) {
        double edge=Math.min(y-minY,maxY-y);
        double taper=edge<16?0.3*(1-Math.max(edge,0)/16):0;
        return toggle.sample(x/TOGGLE_SCALE,y/(TOGGLE_SCALE*0.75),z/TOGGLE_SCALE)-taper;
    }
    public static boolean inRibbon(VeinNoise a,VeinNoise b,int x,int y,int z) {
        return Math.max(Math.abs(a.sample(x/RIDGE_SCALE,y/RIDGE_SCALE,z/RIDGE_SCALE)),Math.abs(b.sample(x/RIDGE_SCALE,y/RIDGE_SCALE,z/RIDGE_SCALE)))<RIDGE_WIDTH;
    }
    private static BlockState filler(RibbonVeinSpec spec,int weights,double roll) {
        int pick=(int)(roll*weights);
        for(var f:spec.filler()) {pick-=f.weight();if(pick<0) return f.block().defaultBlockState();}
        return spec.filler().get(0).block().defaultBlockState();
    }
    private static long salt(RibbonVeinSpec spec) {
        StringBuilder key=new StringBuilder();
        for(var ore:spec.ores()) key.append(String.valueOf(BuiltInRegistries.BLOCK.getKey(ore))).append('|');
        key.append(spec.minY()).append('|').append(spec.maxY());
        return key.toString().hashCode()*0x5DEECE66DL;
    }
    public static long hash(long seed,int x,int y,int z) {
        long h=seed^(x*0x9E3779B97F4A7C15L)^(y*0xC2B2AE3D27D4EB4FL)^(z*0x165667B19E3779F9L);
        h=(h^(h>>>33))*0xFF51AFD7ED558CCDL;h=(h^(h>>>33))*0xC4CEB9FE1A85EC53L;return h^(h>>>33);
    }
    public static double unit(long hash) {
        hash=(hash^(hash>>>29))*0xBF58476D1CE4E5B9L;hash^=hash>>>32;
        return (hash>>>11)*0x1.0p-53;
    }
    private RibbonVeins() {}
}
