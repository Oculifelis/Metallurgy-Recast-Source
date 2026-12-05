package it.hurts.metallurgy_reforged.world;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import java.util.List;
import java.util.Optional;

/** Data for metallurgy:ribbon_vein: two ores in a long winding ribbon of filler stone. deepslate_ores, when given, replace the ores in deepslate. */
public record RibbonVeinSpec(List<Block> ores,List<Filler> filler,int minY,int maxY,String rarity,TagKey<Block> replace,Optional<TagKey<Biome>> biomes,Optional<ResourceKey<Level>> dimension,List<Block> deepslateOres) {
    public record Filler(Block block,int weight) {
        public static final Codec<Filler> CODEC=RecordCodecBuilder.create(i->i.group(
            BuiltInRegistries.BLOCK.byNameCodec().fieldOf("block").forGetter(Filler::block),
            Codec.intRange(1,1000).optionalFieldOf("weight",1).forGetter(Filler::weight)).apply(i,Filler::new));
    }
    public static final MapCodec<RibbonVeinSpec> MAP_CODEC=RecordCodecBuilder.mapCodec(i->i.group(
        BuiltInRegistries.BLOCK.byNameCodec().listOf().fieldOf("ores").forGetter(RibbonVeinSpec::ores),
        Filler.CODEC.listOf().fieldOf("filler").forGetter(RibbonVeinSpec::filler),
        Codec.INT.fieldOf("min_y").forGetter(RibbonVeinSpec::minY),
        Codec.INT.fieldOf("max_y").forGetter(RibbonVeinSpec::maxY),
        Codec.STRING.optionalFieldOf("rarity","uncommon").forGetter(RibbonVeinSpec::rarity),
        TagKey.codec(Registries.BLOCK).fieldOf("replace").forGetter(RibbonVeinSpec::replace),
        TagKey.codec(Registries.BIOME).optionalFieldOf("biomes").forGetter(RibbonVeinSpec::biomes),
        ResourceKey.codec(Registries.DIMENSION).optionalFieldOf("dimension").forGetter(RibbonVeinSpec::dimension),
        BuiltInRegistries.BLOCK.byNameCodec().listOf().optionalFieldOf("deepslate_ores",List.of()).forGetter(RibbonVeinSpec::deepslateOres)).apply(i,RibbonVeinSpec::new));
}
