package it.hurts.metallurgy_reforged.world;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/** metallurgy:near_fortress, near_lava, outer_islands, warm_biome, biome_tag and legacy_config. */
public final class PlacementFilters {
    public static final class NearFortress extends PlacementFilter {
        public static final NearFortress INSTANCE=new NearFortress();
        public static final MapCodec<NearFortress> CODEC=MapCodec.unit(INSTANCE);
        @Override protected boolean shouldPlace(PlacementContext context,RandomSource random,BlockPos pos) {return OreFilters.nearFortress(context.getLevel(),pos);}
        @Override public PlacementModifierType<?> type() {return WorldRegistration.NEAR_FORTRESS.get();}
    }
    public static final class NearLava extends PlacementFilter {
        public static final MapCodec<NearLava> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
            Codec.intRange(1,8).optionalFieldOf("radius",4).forGetter(f->f.radius),
            Codec.floatRange(0,1).optionalFieldOf("fallback_chance",0F).forGetter(f->f.fallback)).apply(i,NearLava::new));
        private final int radius;private final float fallback;
        public NearLava(int radius,float fallback) {this.radius=radius;this.fallback=fallback;}
        @Override protected boolean shouldPlace(PlacementContext context,RandomSource random,BlockPos pos) {return OreFilters.nearLava(context.getLevel(),pos,radius,fallback,random);}
        @Override public PlacementModifierType<?> type() {return WorldRegistration.NEAR_LAVA.get();}
    }
    public static final class OuterIslands extends PlacementFilter {
        public static final MapCodec<OuterIslands> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
            Codec.intRange(0,Integer.MAX_VALUE).optionalFieldOf("min_distance",1000).forGetter(f->f.minDistance)).apply(i,OuterIslands::new));
        private final int minDistance;
        public OuterIslands(int minDistance) {this.minDistance=minDistance;}
        @Override protected boolean shouldPlace(PlacementContext context,RandomSource random,BlockPos pos) {return OreFilters.outerIslands(pos,minDistance);}
        @Override public PlacementModifierType<?> type() {return WorldRegistration.OUTER_ISLANDS.get();}
    }
    public static final class WarmBiome extends PlacementFilter {
        public static final MapCodec<WarmBiome> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
            Codec.FLOAT.optionalFieldOf("min_temperature",0.95F).forGetter(f->f.minTemperature)).apply(i,WarmBiome::new));
        private final float minTemperature;
        public WarmBiome(float minTemperature) {this.minTemperature=minTemperature;}
        @Override protected boolean shouldPlace(PlacementContext context,RandomSource random,BlockPos pos) {return OreFilters.warm(context.getLevel(),pos,minTemperature);}
        @Override public PlacementModifierType<?> type() {return WorldRegistration.WARM_BIOME.get();}
    }
    public static final class BiomeTag extends PlacementFilter {
        public static final MapCodec<BiomeTag> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
            TagKey.codec(Registries.BIOME).fieldOf("tag").forGetter(f->f.tag)).apply(i,BiomeTag::new));
        private final TagKey<Biome> tag;
        public BiomeTag(TagKey<Biome> tag) {this.tag=tag;}
        @Override protected boolean shouldPlace(PlacementContext context,RandomSource random,BlockPos pos) {return OreFilters.biome(context.getLevel(),pos,tag);}
        @Override public PlacementModifierType<?> type() {return WorldRegistration.BIOME_TAG.get();}
    }
    public static final class LegacyConfig extends PlacementFilter {
        public static final MapCodec<LegacyConfig> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
            Codec.STRING.fieldOf("metal").forGetter(f->f.metal)).apply(i,LegacyConfig::new));
        private final String metal;
        public LegacyConfig(String metal) {this.metal=metal;}
        @Override protected boolean shouldPlace(PlacementContext context,RandomSource random,BlockPos pos) {return OreFilters.legacyEnabled(metal);}
        @Override public PlacementModifierType<?> type() {return WorldRegistration.LEGACY_CONFIG.get();}
    }
    private PlacementFilters() {}
}
