package it.hurts.metallurgy_reforged.compat.thaumaturge;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.wands.WandCap;
import com.leclowndu93150.thaumaturge.api.wands.WandRod;
import com.leclowndu93150.thaumaturge.content.wands.ItemWandCap;
import com.leclowndu93150.thaumaturge.content.wands.ItemWandRod;
import com.leclowndu93150.thaumaturge.content.wands.WandRodPrimalOnUpdate;
import com.leclowndu93150.thaumaturge.registry.TTAttributes;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import it.hurts.metallurgy_reforged.config.GadgetsConfig;
import it.hurts.metallurgy_reforged.content.Content;
import it.hurts.metallurgy_reforged.gadget.GadgetItem;
import it.hurts.metallurgy_reforged.gadget.MetallurgyShieldItem;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Optional Thaumaturge content, registered only when Thaumaturge is installed: wand caps and rods, native clusters,
 * the thaumium and void gadgets, and the cap, goggle and armour effects. The items always register with Thaumaturge
 * so saves stay stable; their recipes and research are data, gated by the "Thaumaturge Integration" config.
 * Numbers live in {@link ThaumaturgeTuning}.
 */
public final class ThaumaturgeCompat {
    // Thaumaturge's cap and rod registries are static; it generates the wand assembly for every pairing from them.
    private static final DeferredRegister<WandCap> CAPS = DeferredRegister.create(WandCap.REGISTRY_KEY, "metallurgy");
    private static final DeferredRegister<WandRod> RODS = DeferredRegister.create(WandRod.REGISTRY_KEY, "metallurgy");
    /** Metal name to its cap. */
    private static final Map<String, Supplier<WandCap>> CAP_BY_METAL = new LinkedHashMap<>();
    /** Every cap's numbers, so Caster's Gauntlet finger caps can match them. */
    record CapSpec(float cost, ResourceKey<IAspect> special, int craftCost, boolean charged, Rarity rarity) {}
    static final Map<String, CapSpec> CAP_SPECS = new LinkedHashMap<>();
    public static final List<String> CLUSTERS = List.of("adamantine", "alduorite", "astral_silver", "atlarus", "carmot", "ceruclase",
            "deep_iron", "eximite", "ignatius", "infuscolium", "kalendrite", "lemurite", "lutetium", "manganese", "meutoite", "midasium",
            "mithril", "orichalcum", "osmium", "oureclase", "platinum", "prometheum", "rubracium", "sanguinite", "shadow_iron", "vulcanite",
            "vyroxeres", "zinc");
    private static final List<String> ARMOUR = List.of("helmet", "chestplate", "leggings", "boots");

    public static void register(IEventBus bus) {
        // Tier caps: cost multiplier by tier, between Thaumaturge's gold (1.00) and void (0.80). The last three are
        // crafted inert and charged by infusion, like silver and thaumium.
        cap("bronze", 1.05F, null, 2, false, Rarity.COMMON);
        cap("steel", 1.00F, null, 3, false, Rarity.COMMON);
        cap("platinum", 0.95F, null, 4, false, Rarity.COMMON);
        cap("mithril", 0.92F, null, 5, true, Rarity.UNCOMMON);
        cap("orichalcum", 0.90F, null, 6, true, Rarity.UNCOMMON);
        cap("adamantine", 0.85F, null, 8, true, Rarity.RARE);
        // Themed caps: full price, but 20% off one primal. Caps can only discount vis, which is primal, so each
        // metal's theme maps onto the nearest primal.
        cap("ignatius", 1.00F, TTAspects.IGNIS, 4, false, Rarity.UNCOMMON);
        cap("ceruclase", 1.00F, TTAspects.AQUA, 4, false, Rarity.UNCOMMON);
        cap("shadow_steel", 1.00F, TTAspects.PERDITIO, 4, false, Rarity.UNCOMMON);
        cap("sanguinite", 1.00F, TTAspects.TERRA, 4, false, Rarity.UNCOMMON);
        cap("midasium", 1.00F, TTAspects.ORDO, 4, false, Rarity.UNCOMMON);
        cap("etherium", 1.00F, TTAspects.AER, 4, false, Rarity.UNCOMMON);
        // Quirky caps: full price; what they do lives in data/metallurgy/thaumaturge/cap_effects (CapEffects).
        for (String metal : List.of("quicksilver", "kalendrite", "astral_silver", "tartarite", "krik", "amordrine", "desichalkos", "prometheum"))
            cap(metal, 1.00F, null, 4, false, Rarity.UNCOMMON);
        cap("zinc", 1.00F, null, 2, false, Rarity.COMMON);
        cap("brass", 1.00F, null, 3, false, Rarity.COMMON);
        cap("manganese", 0.98F, null, 3, false, Rarity.COMMON);
        cap("hepatizon", 0.97F, null, 4, false, Rarity.COMMON);
        cap("electrum", 0.97F, null, 4, false, Rarity.COMMON);
        cap("black_steel", 0.95F, null, 4, false, Rarity.UNCOMMON);
        cap("damascus_steel", 0.95F, null, 5, false, Rarity.UNCOMMON);
        cap("rubracium", 0.92F, null, 6, false, Rarity.UNCOMMON);
        cap("celenegil", 0.92F, null, 6, false, Rarity.UNCOMMON);
        cap("carmot", 0.90F, null, 7, false, Rarity.RARE);
        cap("meutoite", 0.90F, null, 7, false, Rarity.RARE);
        cap("haderoth", 0.90F, null, 8, false, Rarity.RARE);
        // Playstyle caps: full price; what they do lives in data/metallurgy/thaumaturge/cap_effects (CapEffects).
        cap("tin", 1.00F, null, 2, false, Rarity.COMMON);
        cap("deep_iron", 1.00F, null, 3, false, Rarity.COMMON);
        cap("osmium", 1.00F, null, 3, false, Rarity.COMMON);
        cap("shadow_iron", 1.00F, null, 3, false, Rarity.COMMON);
        cap("angmallen", 1.00F, null, 3, false, Rarity.COMMON);
        cap("oureclase", 1.00F, null, 5, false, Rarity.UNCOMMON);
        cap("lutetium", 1.00F, null, 6, false, Rarity.UNCOMMON);
        cap("infuscolium", 1.00F, null, 6, false, Rarity.UNCOMMON);
        cap("alduorite", 1.00F, null, 6, false, Rarity.UNCOMMON);
        cap("inolashite", 1.00F, null, 6, false, Rarity.UNCOMMON);
        cap("lemurite", 1.00F, null, 6, false, Rarity.UNCOMMON);
        cap("vyroxeres", 1.00F, null, 7, false, Rarity.RARE);
        cap("atlarus", 1.00F, null, 7, false, Rarity.RARE);

        // Rods: Vulcanite burns like blaze (glows, refills Ignis); Eximite holds silverwood's wand capacity.
        rod("vulcanite", 75, 6, 175, 14, true, new WandRodPrimalOnUpdate(TTAspects.IGNIS), Rarity.UNCOMMON);
        rod("eximite", 100, 9, 200, 18, false, new EximiteCore(), Rarity.RARE);

        for (String metal : CLUSTERS) Content.item("cluster_" + metal, () -> new Item(Content.properties("cluster_" + metal)));

        // Thaumaturge versions of the Metallurgy gadgets; behaviour comes from GadgetLogic/ShieldLogic by id.
        Content.item("thaumium_knuckles", () -> new GadgetItem("thaumium_knuckles", Content.properties("thaumium_knuckles").durability(500).enchantable(15)));
        Content.item("void_gauntlet", () -> new GadgetItem("void_gauntlet", Content.properties("void_gauntlet")
                .durability(GadgetsConfig.Gauntlet.gauntletMaxDamage * 3 / 2).enchantable(10).rarity(Rarity.UNCOMMON)));
        Content.item("thaumium_buckler", () -> new MetallurgyShieldItem("thaumium_buckler", Content.properties("thaumium_buckler").durability(500).enchantable(20)));
        Content.item("void_buckler", () -> new MetallurgyShieldItem("void_buckler", Content.properties("void_buckler").durability(800).enchantable(22).rarity(Rarity.UNCOMMON)));

        // Finger caps and circuit inlays for Caster's Gauntlet, only when it is installed.
        if (net.neoforged.fml.ModList.get().isLoaded("casters_gauntlet") && it.hurts.metallurgy_reforged.config.IntegrationFlags.enabled("casters_gauntlet")) CastersGauntletCompat.register(bus);
        CAPS.register(bus);
        RODS.register(bus);
        bus.addListener(ThaumaturgeCompat::components);
        CapEffects.register();
        NeoForge.EVENT_BUS.addListener(ThaumaturgeCompat::attributes);
        NeoForge.EVENT_BUS.addListener(ThaumaturgeCompat::voidRepair);
        NeoForge.EVENT_BUS.addListener((AddServerReloadListenersEvent event) ->
                event.addListener(Content.id("thaumaturge_tuning"), new ThaumaturgeTuning()));
        NeoForge.EVENT_BUS.addListener((AddServerReloadListenersEvent event) ->
                event.addListener(Content.id("cap_effects"), CapEffects.listener()));
    }

    private static void cap(String metal, float cost, ResourceKey<IAspect> special, int craftCost, boolean charged, Rarity rarity) {
        Identifier texture = Content.id("textures/models/wand_cap_" + metal + ".png");
        Supplier<WandCap> cap = CAPS.register(metal, () -> special == null
                ? new WandCap(cost, List.of(), 1.0F, craftCost, texture)
                : new WandCap(cost, List.of(special), 0.8F, craftCost, texture));
        CAP_BY_METAL.put(metal, cap);
        CAP_SPECS.put(metal, new CapSpec(cost, special, craftCost, charged, rarity));
        String id = "wand_cap_" + metal;
        Content.item(id, () -> new ItemWandCap(Content.properties(id).rarity(rarity), cap));
        if (charged) Content.item(id + "_inert", () -> new Item(Content.properties(id + "_inert")));
    }

    private static void rod(String metal, int capacity, int craftCost, int staffCapacity, int staffCraftCost, boolean glow,
                            com.leclowndu93150.thaumaturge.api.wands.IWandRodOnUpdate core, Rarity rarity) {
        Identifier texture = Content.id("textures/models/wand_rod_" + metal + ".png");
        Identifier research = Content.id("rod_" + metal);
        Supplier<WandRod> wand = RODS.register(metal, () -> new WandRod(capacity, craftCost, texture, core, glow, false, false, research));
        Supplier<WandRod> staff = RODS.register(metal + "_staff", () -> new WandRod(staffCapacity, staffCraftCost, texture, core, glow, true, true, research));
        Content.item("wand_rod_" + metal, () -> new ItemWandRod(Content.properties("wand_rod_" + metal).rarity(rarity), wand));
        Content.item("staff_rod_" + metal, () -> new ItemWandRod(Content.properties("staff_rod_" + metal).rarity(rarity), staff));
    }

    /** Etherium Goggles count as Goggles of Revealing; their 5% discount comes from attributes below. */
    private static void components(ModifyDefaultComponentsEvent event) {
        if (Content.ITEM_MAP.containsKey("etherium_goggles")) event.modify(Content.ITEM_MAP.get("etherium_goggles").get(), builder -> builder.set(TTDataComponents.GOGGLES_UPGRADE.get(), Unit.INSTANCE));
    }

    private static void attributes(ItemAttributeModifierEvent event) {
        Identifier id = BuiltInRegistries.ITEM.getKey(event.getItemStack().getItem());
        if (!id.getNamespace().equals("metallurgy")) return;
        String path = id.getPath();
        if (path.equals("etherium_goggles")) {
            discount(event, ThaumaturgeTuning.get("etherium_goggles.discount"), "helmet", EquipmentSlotGroup.HEAD);
            return;
        }
        for (Map.Entry<String, Double> metal : ThaumaturgeTuning.armourDiscounts().entrySet()) {
            for (int i = 0; i < ARMOUR.size(); i++) {
                if (path.equals(metal.getKey() + "_" + ARMOUR.get(i)))
                    discount(event, metal.getValue(), ARMOUR.get(i), List.of(EquipmentSlotGroup.HEAD, EquipmentSlotGroup.CHEST, EquipmentSlotGroup.LEGS, EquipmentSlotGroup.FEET).get(i));
            }
        }
    }

    private static void discount(ItemAttributeModifierEvent event, double percent, String piece, EquipmentSlotGroup slot) {
        if (percent > 0) event.addModifier(TTAttributes.VIS_DISCOUNT,
                new AttributeModifier(Content.id("thaumaturge_vis_discount_" + piece), percent / 100.0, AttributeModifier.Operation.ADD_VALUE), slot);
    }

    /** Void metal mends itself; so do the void gadgets. */
    private static void voidRepair(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || player.tickCount % Math.max(1, (int) ThaumaturgeTuning.get("void_repair.interval_ticks")) != 0) return;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isDamaged() && (it.hurts.metallurgy_reforged.gadget.GadgetLogic.is(stack,"void_gauntlet") || it.hurts.metallurgy_reforged.gadget.GadgetLogic.is(stack,"void_buckler")))
                stack.setDamageValue(stack.getDamageValue() - 1);
        }
    }

    private ThaumaturgeCompat() {
    }
}
