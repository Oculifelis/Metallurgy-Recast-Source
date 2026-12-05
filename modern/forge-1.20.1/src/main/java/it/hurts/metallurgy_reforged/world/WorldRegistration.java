package it.hurts.metallurgy_reforged.world;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraftforge.common.world.BiomeModifier;
import net.minecraftforge.registries.*;
public final class WorldRegistration {
    private static final DeferredRegister<Codec<? extends BiomeModifier>> SERIALIZERS=DeferredRegister.create(ForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS,"metallurgy");
    static {SERIALIZERS.register("tar_dimensions",()->TarBiomeModifier.CODEC);}
    private static final DeferredRegister<net.minecraft.world.level.levelgen.placement.PlacementModifierType<?>> PLACEMENTS=DeferredRegister.create(net.minecraft.core.registries.Registries.PLACEMENT_MODIFIER_TYPE,"metallurgy");
    public static final java.util.function.Supplier<net.minecraft.world.level.levelgen.placement.PlacementModifierType<PlacementFilters.NearFortress>> NEAR_FORTRESS=PLACEMENTS.register("near_fortress",()->type(PlacementFilters.NearFortress.CODEC.codec()));
    public static final java.util.function.Supplier<net.minecraft.world.level.levelgen.placement.PlacementModifierType<PlacementFilters.NearLava>> NEAR_LAVA=PLACEMENTS.register("near_lava",()->type(PlacementFilters.NearLava.CODEC.codec()));
    public static final java.util.function.Supplier<net.minecraft.world.level.levelgen.placement.PlacementModifierType<PlacementFilters.OuterIslands>> OUTER_ISLANDS=PLACEMENTS.register("outer_islands",()->type(PlacementFilters.OuterIslands.CODEC.codec()));
    public static final java.util.function.Supplier<net.minecraft.world.level.levelgen.placement.PlacementModifierType<PlacementFilters.WarmBiome>> WARM_BIOME=PLACEMENTS.register("warm_biome",()->type(PlacementFilters.WarmBiome.CODEC.codec()));
    public static final java.util.function.Supplier<net.minecraft.world.level.levelgen.placement.PlacementModifierType<PlacementFilters.BiomeTag>> BIOME_TAG=PLACEMENTS.register("biome_tag",()->type(PlacementFilters.BiomeTag.CODEC.codec()));
    public static final java.util.function.Supplier<net.minecraft.world.level.levelgen.placement.PlacementModifierType<PlacementFilters.LegacyConfig>> LEGACY_CONFIG=PLACEMENTS.register("legacy_config",()->type(PlacementFilters.LegacyConfig.CODEC.codec()));
    private static <P extends net.minecraft.world.level.levelgen.placement.PlacementModifier> net.minecraft.world.level.levelgen.placement.PlacementModifierType<P> type(com.mojang.serialization.Codec<P> codec) {return ()->codec;}
    public static void register(net.minecraftforge.eventbus.api.IEventBus bus) {SERIALIZERS.register(bus);PLACEMENTS.register(bus);RetrogenEvents.register(bus);}
    private WorldRegistration() {}
}
