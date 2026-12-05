package it.hurts.metallurgy_reforged.world;
import com.mojang.serialization.MapCodec;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.registries.*;
public final class WorldRegistration {
    private static final DeferredRegister<MapCodec<? extends BiomeModifier>> SERIALIZERS=DeferredRegister.create(net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS,"metallurgy");
    static {SERIALIZERS.register("tar_dimensions",()->TarBiomeModifier.CODEC);}
    private static final DeferredRegister<MapCodec<? extends net.minecraft.world.level.levelgen.placement.PlacementModifier>> PLACEMENTS=DeferredRegister.create(net.minecraft.core.registries.Registries.PLACEMENT_MODIFIER_TYPE,"metallurgy");
    public static final DeferredHolder<MapCodec<? extends net.minecraft.world.level.levelgen.placement.PlacementModifier>,MapCodec<PlacementFilters.NearFortress>> NEAR_FORTRESS=PLACEMENTS.register("near_fortress",()->PlacementFilters.NearFortress.CODEC);
    public static final DeferredHolder<MapCodec<? extends net.minecraft.world.level.levelgen.placement.PlacementModifier>,MapCodec<PlacementFilters.NearLava>> NEAR_LAVA=PLACEMENTS.register("near_lava",()->PlacementFilters.NearLava.CODEC);
    public static final DeferredHolder<MapCodec<? extends net.minecraft.world.level.levelgen.placement.PlacementModifier>,MapCodec<PlacementFilters.OuterIslands>> OUTER_ISLANDS=PLACEMENTS.register("outer_islands",()->PlacementFilters.OuterIslands.CODEC);
    public static final DeferredHolder<MapCodec<? extends net.minecraft.world.level.levelgen.placement.PlacementModifier>,MapCodec<PlacementFilters.WarmBiome>> WARM_BIOME=PLACEMENTS.register("warm_biome",()->PlacementFilters.WarmBiome.CODEC);
    public static final DeferredHolder<MapCodec<? extends net.minecraft.world.level.levelgen.placement.PlacementModifier>,MapCodec<PlacementFilters.BiomeTag>> BIOME_TAG=PLACEMENTS.register("biome_tag",()->PlacementFilters.BiomeTag.CODEC);
    public static final DeferredHolder<MapCodec<? extends net.minecraft.world.level.levelgen.placement.PlacementModifier>,MapCodec<PlacementFilters.LegacyConfig>> LEGACY_CONFIG=PLACEMENTS.register("legacy_config",()->PlacementFilters.LegacyConfig.CODEC);
    public static void register(net.neoforged.bus.api.IEventBus bus) {SERIALIZERS.register(bus);PLACEMENTS.register(bus);RetrogenEvents.register(bus);}
    private WorldRegistration() {}
}
