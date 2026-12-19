package it.hurts.metallurgy_reforged.compat.disc;

import com.fundamentum.thrown.ThrownStats;
import com.fundamentum.thrown.ThrownWeaponItem;
import com.fundamentum.thrown.ThrownWeapons;
import it.hurts.metallurgy_reforged.content.Content;
import it.hurts.metallurgy_reforged.material.Materials;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.*;
import java.util.function.Supplier;

/**
 * A disc for every tool metal, beside the Throwing Disc mod. Fundamentum owns the flight, the return and the enchantments.
 * Stats and recipes are data in resourcepacks/throwing_disc; the code default is a plain boomerang.
 */
public final class DiscIntegration {
    public static final String THROWING_DISC="throwing_disc";
    public static final List<Supplier<Item>> DISCS=new ArrayList<>();
    private static final DeferredRegister<Item> ITEMS=DeferredRegister.create(Registries.ITEM,"metallurgy");
    public static void register(IEventBus bus) {
        for(var metal:Materials.ALL) if(metal.hasTools()) {
            String id=metal.name()+"_throwing_disc";
            DISCS.add(ITEMS.register(id,()->new Disc(metal)));
            ThrownWeapons.register(ResourceLocation.fromNamespaceAndPath("metallurgy",id),ThrownStats.BOOMERANG);
        }
        ITEMS.register(bus);
        Content.TABS.register(THROWING_DISC,()->CreativeModeTab.builder().title(Component.translatable("itemGroup.metallurgy.throwing_disc"))
            .icon(()->new ItemStack(DISCS.get(0).get())).displayItems((parameters,output)->DISCS.forEach(disc->output.accept(disc.get()))).build());
    }
    private static final class Disc extends ThrownWeaponItem {
        private final Materials.Definition metal;
        private Disc(Materials.Definition metal) {super(properties(metal));this.metal=metal;}
        private static Item.Properties properties(Materials.Definition metal) {
            var properties=new Item.Properties().durability(Math.max(60,Math.round(metal.tool("durability",1)*0.8F)));
            return metal.name().equals("ignatius") || metal.name().equals("vulcanite")?properties.fireResistant():properties;
        }
        @Override public int getEnchantmentValue() {return (int)metal.tool("enchantability",0);}
        @Override public boolean isValidRepairItem(ItemStack disc,ItemStack repair) {return repair.is(Content.stack(metal.name()+"_ingot").getItem());}
    }
    private DiscIntegration() {}
}
