package it.hurts.metallurgy_reforged.world;
import com.mojang.serialization.MapCodec;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.registries.*;
public final class WorldRegistration {
    private static final DeferredRegister<MapCodec<? extends BiomeModifier>> SERIALIZERS=DeferredRegister.create(net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS,"metallurgy");
    static {SERIALIZERS.register("tar_dimensions",()->TarBiomeModifier.CODEC);}
    private static final DeferredRegister<net.minecraft.world.level.levelgen.placement.PlacementModifierType<?>> PLACEMENTS=DeferredRegister.create(net.minecraft.core.registries.Registries.PLACEMENT_MODIFIER_TYPE,"metallurgy");
    public static final java.util.function.Supplier<net.minecraft.world.level.levelgen.placement.PlacementModifierType<PlacementFilters.NearFortress>> NEAR_FORTRESS=PLACEMENTS.register("near_fortress",()->type(PlacementFilters.NearFortress.CODEC));
    public static final java.util.function.Supplier<net.minecraft.world.level.levelgen.placement.PlacementModifierType<PlacementFilters.NearLava>> NEAR_LAVA=PLACEMENTS.register("near_lava",()->type(PlacementFilters.NearLava.CODEC));
    public static final java.util.function.Supplier<net.minecraft.world.level.levelgen.placement.PlacementModifierType<PlacementFilters.OuterIslands>> OUTER_ISLANDS=PLACEMENTS.register("outer_islands",()->type(PlacementFilters.OuterIslands.CODEC));
    public static final java.util.function.Supplier<net.minecraft.world.level.levelgen.placement.PlacementModifierType<PlacementFilters.WarmBiome>> WARM_BIOME=PLACEMENTS.register("warm_biome",()->type(PlacementFilters.WarmBiome.CODEC));
    public static final java.util.function.Supplier<net.minecraft.world.level.levelgen.placement.PlacementModifierType<PlacementFilters.BiomeTag>> BIOME_TAG=PLACEMENTS.register("biome_tag",()->type(PlacementFilters.BiomeTag.CODEC));
    public static final java.util.function.Supplier<net.minecraft.world.level.levelgen.placement.PlacementModifierType<PlacementFilters.LegacyConfig>> LEGACY_CONFIG=PLACEMENTS.register("legacy_config",()->type(PlacementFilters.LegacyConfig.CODEC));
    private static <P extends net.minecraft.world.level.levelgen.placement.PlacementModifier> net.minecraft.world.level.levelgen.placement.PlacementModifierType<P> type(MapCodec<P> codec) {return ()->codec;}
    public static void register(net.neoforged.bus.api.IEventBus bus) {SERIALIZERS.register(bus);PLACEMENTS.register(bus);RetrogenEvents.register(bus);}
    private WorldRegistration() {}
}
