package it.hurts.metallurgy_reforged.compat.thaumaturge;

import com.bocha.castersgauntlet.item.GauntletCapItem;
import com.bocha.castersgauntlet.item.GauntletRodItem;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.wands.IWandRodOnUpdate;
import com.leclowndu93150.thaumaturge.api.wands.WandCap;
import com.leclowndu93150.thaumaturge.api.wands.WandRod;
import com.leclowndu93150.thaumaturge.content.wands.WandRodPrimalOnUpdate;
import it.hurts.metallurgy_reforged.content.Content;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Optional Caster's Gauntlet parts, registered only when Caster's Gauntlet and Thaumaturge are both installed: finger
 * caps for every Metallurgy cap metal and a circuit inlay for each Metallurgy rod (vulcanite, eximite). A finger cap is a cap entry of its own with the same
 * numbers as the wand cap of its metal, and {@link CapEffects} gives it that cap's effect. Each inlay is a gauntlet rod
 * with 0.8x its wand rod's capacity, as Caster's Gauntlet's inlays have, and that rod's core. Recipes, research and tags are the
 * bundled "casters_gauntlet" data pack; textures are recoloured at load time by {@link CapArtPack}.
 */
public final class CastersGauntletCompat {
    /** Cap registry path prefix; the rest is the metal, as in the wand cap's id. */
    public static final String CAP_PREFIX = "finger_caps_";
    public static final String INLAY_PREFIX = "magic_circuit_inlay_";
    private static final DeferredRegister<WandCap> CAPS = DeferredRegister.create(WandCap.REGISTRY_KEY, "metallurgy");
    private static final DeferredRegister<WandRod> RODS = DeferredRegister.create(WandRod.REGISTRY_KEY, "metallurgy");

    static void register(IEventBus bus) {
        for (Map.Entry<String, ThaumaturgeCompat.CapSpec> entry : ThaumaturgeCompat.CAP_SPECS.entrySet()) {
            String metal = entry.getKey(), id = CAP_PREFIX + metal;
            ThaumaturgeCompat.CapSpec spec = entry.getValue();
            Identifier texture = Content.id("textures/models/wand_cap_" + metal + ".png");
            Supplier<WandCap> cap = CAPS.register(id, () -> spec.special() == null
                    ? new WandCap(spec.cost(), List.of(), 1.0F, spec.craftCost(), texture)
                    : new WandCap(spec.cost(), List.of(spec.special()), 0.8F, spec.craftCost(), texture));
            Item.Properties properties = Content.properties(id).rarity(spec.rarity());
            // Charged caps are crafted inert and charged by infusion, like Caster's Gauntlet's thaumium caps.
            if (spec.charged()) {
                properties.component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
                Content.item(id + "_inert", () -> new Item(Content.properties(id + "_inert")));
            }
            Content.item(id, () -> new GauntletCapItem(properties, cap));
        }
        // Caster's Gauntlet inlays hold 0.8x their wand rod: vulcanite 75 -> 60 like blaze, eximite 100 -> 80 like silverwood.
        inlay("vulcanite", 60, 6, true, new WandRodPrimalOnUpdate(TTAspects.IGNIS), Rarity.UNCOMMON);
        inlay("eximite", 80, 9, false, new EximiteCore(), Rarity.RARE);
        CAPS.register(bus);
        RODS.register(bus);
    }

    private static void inlay(String metal, int capacity, int craftCost, boolean glow, IWandRodOnUpdate core, Rarity rarity) {
        String id = INLAY_PREFIX + metal;
        Identifier texture = Content.id("textures/models/wand_rod_" + metal + ".png");
        Supplier<WandRod> rod = RODS.register(id, () -> new WandRod(capacity, craftCost, texture, core, glow, false, false));
        Content.item(id, () -> new GauntletRodItem(Content.properties(id).rarity(rarity), rod));
    }

    private CastersGauntletCompat() {}
}
