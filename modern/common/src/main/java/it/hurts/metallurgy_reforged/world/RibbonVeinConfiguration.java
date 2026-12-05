package it.hurts.metallurgy_reforged.world;
import com.mojang.serialization.Codec;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

public record RibbonVeinConfiguration(RibbonVeinSpec spec) implements FeatureConfiguration {
    public static final Codec<RibbonVeinConfiguration> CODEC=RibbonVeinSpec.MAP_CODEC.xmap(RibbonVeinConfiguration::new,RibbonVeinConfiguration::spec).codec();
}
