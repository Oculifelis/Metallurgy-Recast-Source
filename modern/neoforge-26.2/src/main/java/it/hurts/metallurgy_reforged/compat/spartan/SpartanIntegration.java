package it.hurts.metallurgy_reforged.compat.spartan;

import it.hurts.metallurgy_reforged.material.Materials;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.xiyu.spartanweaponryunofficial.api.SpartanWeaponryAPI;
import org.xiyu.spartanweaponryunofficial.api.WeaponMaterial;
import org.xiyu.spartanweaponryunofficial.api.WeaponTraits;
import org.xiyu.spartanweaponryunofficial.util.WeaponFactory;

/**
 * Spartan Weaponry (unofficial 26.x port, API 12) weapons for every Metallurgy tool metal.
 * Ids match 1.20.1 and 1.21.1: form_metal. Stats come from each metal's tool block in the material data,
 * traits from data/metallurgy/tags/spartan_weaponry_unofficial/weapon_traits/materials/<metal>.json.
 */
public final class SpartanIntegration {
    public static final String SPARTAN = "spartan_weaponry_unofficial";
    /** Metallurgy form name to Spartan weapon factory, same 23 forms as 1.20.1 and 1.21.1. */
    public static final Map<String, WeaponFactory.WeaponFunction<?>> FORMS = new LinkedHashMap<>();
    public static final List<DeferredItem<Item>> WEAPONS = new ArrayList<>();
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("metallurgy");
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "metallurgy");

    static {
        FORMS.put("dagger", WeaponFactory.DAGGER);
        FORMS.put("longsword", WeaponFactory.LONGSWORD);
        FORMS.put("katana", WeaponFactory.KATANA);
        FORMS.put("saber", WeaponFactory.SABER);
        FORMS.put("rapier", WeaponFactory.RAPIER);
        FORMS.put("greatsword", WeaponFactory.GREATSWORD);
        FORMS.put("hammer", WeaponFactory.BATTLE_HAMMER);
        FORMS.put("warhammer", WeaponFactory.WARHAMMER);
        FORMS.put("spear", WeaponFactory.SPEAR);
        FORMS.put("halberd", WeaponFactory.HALBERD);
        FORMS.put("pike", WeaponFactory.PIKE);
        FORMS.put("lance", WeaponFactory.LANCE);
        FORMS.put("throwing_knife", WeaponFactory.THROWING_KNIFE);
        FORMS.put("throwing_axe", WeaponFactory.TOMAHAWK);
        FORMS.put("javelin", WeaponFactory.JAVELIN);
        FORMS.put("boomerang", WeaponFactory.BOOMERANG);
        FORMS.put("battleaxe", WeaponFactory.BATTLEAXE);
        FORMS.put("mace", WeaponFactory.FLANGED_MACE);
        FORMS.put("glaive", WeaponFactory.GLAIVE);
        FORMS.put("staff", WeaponFactory.QUARTERSTAFF);
        FORMS.put("parrying_dagger", WeaponFactory.PARRYING_DAGGER);
        FORMS.put("longbow", WeaponFactory.LONGBOW);
        FORMS.put("crossbow", WeaponFactory.HEAVY_CROSSBOW);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("metallurgy", path);
    }

    private static final class MetallurgyMaterial extends WeaponMaterial {
        private final TagKey<Block> incorrect;

        MetallurgyMaterial(Materials.Definition m) {
            super(
                m.name(),
                "metallurgy",
                m.color(),
                m.color(),
                (int) m.tool("durability", 1),
                (float) m.tool("efficiency", 0),
                (float) m.tool("damage", 0),
                (int) m.tool("enchantability", 0),
                TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "ingots/" + m.name())),
                TagKey.create(WeaponTraits.REGISTRY_KEY, id("materials/" + m.name()))
            );
            this.incorrect = TagKey.create(Registries.BLOCK, id("incorrect_for_level_" + (int) m.tool("harvest_level", 2)));
            setUseCustomDisplayName();
        }

        @Override
        public TagKey<Block> getIncorrectBlocksForDrops() {
            return incorrect;
        }
    }

    public static void register(IEventBus bus) {
        SpartanWeaponryAPI.assertAPIVersion("metallurgy", 12);
        for (Materials.Definition metal : Materials.ALL) {
            if (!metal.hasTools()) continue;
            WeaponMaterial material = new MetallurgyMaterial(metal);
            for (Map.Entry<String, WeaponFactory.WeaponFunction<?>> form : FORMS.entrySet()) {
                WeaponFactory.WeaponFunction<?> fn = form.getValue();
                WEAPONS.add(ITEMS.registerItem(form.getKey() + "_" + metal.name(), props -> (Item) fn.create(material, props)));
            }
        }
        ITEMS.register(bus);
        TABS.register("spartanweaponry", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.metallurgy.spartanweaponry"))
            .icon(() -> new ItemStack(WEAPONS.get(0).get()))
            .displayItems((parameters, output) -> WEAPONS.forEach(item -> output.accept(item.get())))
            .build());
        TABS.register(bus);
    }

    private SpartanIntegration() {}
}
