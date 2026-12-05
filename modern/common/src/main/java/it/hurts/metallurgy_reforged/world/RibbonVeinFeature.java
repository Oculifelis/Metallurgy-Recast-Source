package it.hurts.metallurgy_reforged.world;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;

public final class RibbonVeinFeature extends Feature<RibbonVeinConfiguration> {
    public RibbonVeinFeature() {super(RibbonVeinConfiguration.CODEC);}
    @Override public boolean place(FeaturePlaceContext<RibbonVeinConfiguration> context) {
        return RibbonVeins.place(context.level(),context.origin(),context.config().spec());
    }
}
