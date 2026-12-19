package it.hurts.metallurgy_reforged.compat.thaumaturge;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.AbstractPackResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackCompatibility;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.world.flag.FeatureFlagSet;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.jarcontents.JarContents;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * A hidden built-in resource pack holding the wand cap and rod textures {@link CapRecolour} makes from the installed
 * Thaumaturge jar, plus the
 * cap and rod item models, and the Caster's Gauntlet finger caps and circuit inlays when that mod is installed. Nothing is made until the game first asks for one of them; then all 52 files are made once (a few
 * milliseconds) and kept for the session. It sits at the bottom so resource packs can still replace them.
 */
@EventBusSubscriber(modid = "metallurgy", value = Dist.CLIENT)
public final class CapArtPack extends AbstractPackResources {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String TEXTURES = "textures/";
    private static @Nullable Map<String, byte[]> files;
    /** Caster's Gauntlet part item definitions and models, kept out of the main assets so they load only with that mod. */
    private static final String GAUNTLET_ASSETS = "resourcepacks/casters_gauntlet/assets/metallurgy/";
    private static @Nullable Map<String, byte[]> gauntletAssets;
    /** Cap and rod item definitions and models, kept out of the main assets so packs without Thaumaturge never load them. */
    private static final String THAUM_ASSETS = "resourcepacks/thaumaturge/assets/metallurgy/";
    private static @Nullable Map<String, byte[]> thaumAssets;
    private static final Map<String, Integer> TINTS = new java.util.HashMap<>();

    private CapArtPack(PackLocationInfo location) {
        super(location);
    }

    @SubscribeEvent
    public static void addPack(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES || !ModList.get().isLoaded("thaumaturge") || !it.hurts.metallurgy_reforged.config.GeneralConfig.thaumaturgeIntegration) return;
        PackLocationInfo location = new PackLocationInfo("metallurgy:thaumaturge_caps", Component.literal("Metallurgy wand caps"),
                PackSource.BUILT_IN, Optional.empty());
        Pack.ResourcesSupplier resources = new Pack.ResourcesSupplier() {
            @Override public PackResources openPrimary(PackLocationInfo info) { return new CapArtPack(info); }
            @Override public PackResources openFull(PackLocationInfo info, Pack.Metadata metadata) { return new CapArtPack(info); }
        };
        Pack.Metadata metadata = new Pack.Metadata(Component.literal("Wand caps recoloured from Thaumaturge's"), PackCompatibility.COMPATIBLE,
                FeatureFlagSet.of(), List.of(), true);
        Pack pack = new Pack(location, resources, metadata, new PackSelectionConfig(true, Pack.Position.BOTTOM, false));
        event.addRepositorySource(consumer -> consumer.accept(pack));
    }

    private static synchronized Map<String, byte[]> files() {
        if (files == null) {
            long start = System.nanoTime();
            try {
                JarContents thaumaturge = ModList.get().getModFileById("thaumaturge").getFile().getContents();
                JarContents metallurgy = ModList.get().getModFileById("metallurgy").getFile().getContents();
                Map<String, byte[]> made = CapRecolour.build(path -> read(thaumaturge, path), path -> read(metallurgy, path),
                        thaumaturge.containsFile(CapRecolour.THAUM + "item/wand_cap_thaumium.png.mcmeta")
                                ? thaumaturge.readFile(CapRecolour.THAUM + "item/wand_cap_thaumium.png.mcmeta") : null);
                if (ModList.get().isLoaded("casters_gauntlet") && it.hurts.metallurgy_reforged.config.IntegrationFlags.enabled("casters_gauntlet")) {
                    JarContents gauntlet = ModList.get().getModFileById("casters_gauntlet").getFile().getContents();
                    CapRecolour.buildGauntlet(path -> read(gauntlet, path), path -> read(metallurgy, path), made);
                }
                files = made;
                LOGGER.info("Made {} Thaumaturge wand cap textures in {} ms", files.size(), (System.nanoTime() - start) / 1_000_000);
                String dump = System.getProperty("metallurgy.capArtDump"); // test runs: write them out for comparison
                if (dump != null) for (Map.Entry<String, byte[]> file : files.entrySet()) {
                    java.nio.file.Path out = java.nio.file.Path.of(dump, file.getKey());
                    java.nio.file.Files.createDirectories(out.getParent());
                    java.nio.file.Files.write(out, file.getValue());
                }
            } catch (IOException | RuntimeException e) {
                LOGGER.warn("Could not make the Thaumaturge wand cap textures", e);
                files = Map.of();
            }
        }
        return files;
    }

    /** The finger cap and inlay item definitions and models (paths like "items/x.json"), or none without Caster's Gauntlet. */
    private static synchronized Map<String, byte[]> gauntletAssets() {
        if (gauntletAssets == null) {
            Map<String, byte[]> found = new java.util.LinkedHashMap<>();
            if (ModList.get().isLoaded("casters_gauntlet") && it.hurts.metallurgy_reforged.config.IntegrationFlags.enabled("casters_gauntlet")) {
                JarContents metallurgy = ModList.get().getModFileById("metallurgy").getFile().getContents();
                List<String> ids = new java.util.ArrayList<>();
                for (Map.Entry<String, ThaumaturgeCompat.CapSpec> entry : ThaumaturgeCompat.CAP_SPECS.entrySet()) {
                    ids.add(CastersGauntletCompat.CAP_PREFIX + entry.getKey());
                    if (entry.getValue().charged()) ids.add(CastersGauntletCompat.CAP_PREFIX + entry.getKey() + "_inert");
                }
                for (String rod : List.of("vulcanite", "eximite")) ids.add(CastersGauntletCompat.INLAY_PREFIX + rod);
                readModels(metallurgy, GAUNTLET_ASSETS, ids, found);
            }
            gauntletAssets = found;
        }
        return gauntletAssets;
    }

    /** The wand cap and rod item definitions and models (paths like "items/x.json"). */
    private static synchronized Map<String, byte[]> thaumAssets() {
        if (thaumAssets == null) {
            Map<String, byte[]> found = new java.util.LinkedHashMap<>();
            List<String> ids = new java.util.ArrayList<>();
            for (Map.Entry<String, ThaumaturgeCompat.CapSpec> entry : ThaumaturgeCompat.CAP_SPECS.entrySet()) {
                ids.add("wand_cap_" + entry.getKey());
                if (entry.getValue().charged()) ids.add("wand_cap_" + entry.getKey() + "_inert");
            }
            for (String rod : List.of("vulcanite", "eximite")) {
                ids.add("wand_rod_" + rod);
                ids.add("staff_rod_" + rod);
            }
            readModels(ModList.get().getModFileById("metallurgy").getFile().getContents(), THAUM_ASSETS, ids, found);
            thaumAssets = found;
        }
        return thaumAssets;
    }

    private static void readModels(JarContents jar, String base, List<String> ids, Map<String, byte[]> found) {
        for (String id : ids) for (String path : List.of("items/" + id + ".json", "models/item/" + id + ".json")) {
            try {
                if (jar.containsFile(base + path)) found.put(path, jar.readFile(base + path));
            } catch (IOException e) {
                LOGGER.warn("Could not read {}", path, e);
            }
        }
    }

    private static byte @Nullable [] asset(String path) {
        byte[] bytes = thaumAssets().get(path);
        return bytes != null ? bytes : gauntletAssets().get(path);
    }

    /** A metal's Caster's Gauntlet tint (see {@link CapRecolour#tint}), or 0 when its ingot texture is missing. */
    static synchronized int tint(String metal) {
        return TINTS.computeIfAbsent(metal, m -> {
            try {
                CapRecolour.Image ingot = read(ModList.get().getModFileById("metallurgy").getFile().getContents(), CapRecolour.OURS + "items/" + m + "_ingot.png");
                return ingot == null ? 0 : CapRecolour.tint(ingot);
            } catch (RuntimeException e) {
                return 0;
            }
        });
    }

    private static CapRecolour.@Nullable Image read(JarContents jar, String path) {
        if (!jar.containsFile(path)) return null;
        try (InputStream in = jar.openFile(path); NativeImage image = NativeImage.read(NativeImage.Format.RGBA, in)) {
            int[] argb = new int[image.getWidth() * image.getHeight()];
            for (int y = 0; y < image.getHeight(); y++)
                for (int x = 0; x < image.getWidth(); x++) argb[y * image.getWidth() + x] = image.getPixel(x, y);
            return new CapRecolour.Image(image.getWidth(), image.getHeight(), argb);
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private static @Nullable String texture(Identifier id) {
        return id.getNamespace().equals("metallurgy") && id.getPath().startsWith(TEXTURES) ? id.getPath().substring(TEXTURES.length()) : null;
    }

    @Override
    public @Nullable IoSupplier<InputStream> getRootResource(String... path) {
        return null;
    }

    @Override
    public @Nullable IoSupplier<InputStream> getResource(PackType type, Identifier id) {
        if (type != PackType.CLIENT_RESOURCES || !id.getNamespace().equals("metallurgy")) return null;
        String path = texture(id);
        byte[] bytes = path != null ? files().get(path) : asset(id.getPath());
        return bytes != null ? () -> new ByteArrayInputStream(bytes) : null;
    }

    @Override
    public void listResources(PackType type, String namespace, String directory, PackResources.ResourceOutput output) {
        if (type != PackType.CLIENT_RESOURCES || !namespace.equals("metallurgy")) return;
        if (!(directory + "/").startsWith(TEXTURES)) {
            for (Map<String, byte[]> assets : List.of(thaumAssets(), gauntletAssets())) assets.forEach((path, bytes) -> {
                if (path.startsWith(directory + "/")) output.accept(Identifier.fromNamespaceAndPath("metallurgy", path), () -> new ByteArrayInputStream(bytes));
            });
            return;
        }
        String prefix = directory.length() > TEXTURES.length() ? directory.substring(TEXTURES.length()) + "/" : "";
        files().forEach((path, bytes) -> {
            if (path.startsWith(prefix)) output.accept(Identifier.fromNamespaceAndPath("metallurgy", TEXTURES + path), () -> new ByteArrayInputStream(bytes));
        });
    }

    @Override
    public Set<String> getNamespaces(PackType type) {
        return type == PackType.CLIENT_RESOURCES ? Set.of("metallurgy") : Set.of();
    }

    @Override
    public void close() {}
}
