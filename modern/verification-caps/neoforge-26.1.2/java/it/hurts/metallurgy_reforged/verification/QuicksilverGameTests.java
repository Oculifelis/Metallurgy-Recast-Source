package it.hurts.metallurgy_reforged.verification;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import it.hurts.metallurgy_reforged.config.GeneralConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.List;

/** With Thaumaturge loaded and unified, quicksilver always comes back as Thaumaturge's own quicksilver. */
@EventBusSubscriber(modid = "metallurgy")
public final class QuicksilverGameTests {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, helper -> {
            helper.register(Identifier.fromNamespaceAndPath("metallurgy", "quicksilverthaumaturgeroundtrip"), QuicksilverGameTests::quicksilverThaumaturgeRoundTrip);
            helper.register(Identifier.fromNamespaceAndPath("metallurgy", "brassthaumaturgeroundtrip"), QuicksilverGameTests::brassThaumaturgeRoundTrip);
        });
    }

    public static void quicksilverThaumaturgeRoundTrip(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Item drop = item("thaumaturge:nugget_quicksilver"), quicksilver = item("thaumaturge:quicksilver");
        Item ingot = item("metallurgy:quicksilver_ingot"), nugget = item("metallurgy:quicksilver_nugget");
        Item block = item("metallurgy:quicksilver_block"), dust = item("metallurgy:quicksilver_dust");
        helper.assertTrue(drop != Items.AIR && quicksilver != Items.AIR && ingot != Items.AIR, "Both mods' quicksilver items are registered");

        check(helper, craft(level, nine(drop)), quicksilver, 1, "Nine Thaumaturge drops make Thaumaturge's quicksilver");
        check(helper, craft(level, nine(nugget)), quicksilver, 1, "Nine old Metallurgy nuggets make Thaumaturge's quicksilver");
        // Fundamentum 2.0-2.5 runs its unify by default and may hand back Metallurgy nuggets here; any quicksilver nugget is fine.
        TagKey<Item> nuggets = TagKey.create(Registries.ITEM, Identifier.parse("c:nuggets/quicksilver"));
        ItemStack drops = craft(level, new ItemStack(quicksilver));
        helper.assertTrue(drops.is(nuggets) && drops.getCount() == 9, "Thaumaturge's quicksilver breaks into nine drops, got " + drops);
        check(helper, craft(level, nine(drops.getItem())), quicksilver, 1, "Those nine drops make Thaumaturge's quicksilver again");
        check(helper, craft(level, new ItemStack(ingot)), quicksilver, 1, "An old Metallurgy ingot converts to Thaumaturge's quicksilver");
        check(helper, craft(level, new ItemStack(block)), quicksilver, 9, "A Metallurgy quicksilver block breaks into nine Thaumaturge quicksilver");
        check(helper, smelt(level, new ItemStack(dust)), quicksilver, 1, "Quicksilver dust smelts into Thaumaturge's quicksilver");

        helper.assertTrue(!new ItemStack(quicksilver).is(TagKey.create(Registries.ITEM, Identifier.parse("c:ingots/quicksilver"))),
                "Thaumaturge's quicksilver stays out of c:ingots/quicksilver, so no unify merges it into Metallurgy's ingot");
        check(helper, smelt(level, new ItemStack(quicksilver)), ingot, 1, "Thaumaturge's quicksilver smelts into a Metallurgy ingot for Metallurgy gear");
        for (Item nine : List.of(drop, nugget)) helper.assertTrue(recipes(level, nine(nine)).size() == 1, "One recipe takes nine " + nine + ", got " + recipes(level, nine(nine)));
        for (Item one : List.of(quicksilver, ingot, block)) helper.assertTrue(recipes(level, new ItemStack(one)).size() == 1, "One recipe takes one " + one + ", got " + recipes(level, new ItemStack(one)));

        // Unify off: the conditions are read again with the option flipped, since recipes only load at startup.
        boolean unify = GeneralConfig.thaumaturgeUnifyMetals;
        GeneralConfig.thaumaturgeUnifyMetals = false;
        try {
            helper.assertTrue(!loads(level, "legacy/generated/item/ingot_quicksilver"), "Unify off: nine drops still never make a Metallurgy ingot");
            helper.assertTrue(loads(level, "legacy/generated/item/shapeless/nugget_shapeless_quicksilver"), "Unify off: a Metallurgy ingot breaks into nuggets, which make Thaumaturge's quicksilver");
            helper.assertTrue(!loads(level, "compat/thaumaturge/quicksilver_ingot_conversion"), "Unify off: only one recipe takes a Metallurgy ingot");
            helper.assertTrue(loads(level, "legacy/generated/item/shapeless/ingot_shapeless_quicksilver") && !loads(level, "compat/thaumaturge/quicksilver_from_block"), "Unify off: only one recipe takes a Metallurgy block");
            helper.assertTrue(loads(level, "smelting/quicksilver_dust") && !loads(level, "compat/thaumaturge/quicksilver_dust_smelting"), "Unify off: only one recipe smelts the dust");
            helper.assertTrue(loads(level, "compat/thaumaturge/quicksilver_ingot_from_thaumaturge"), "Unify off: Thaumaturge's quicksilver still smelts into a Metallurgy ingot");
        } finally {
            GeneralConfig.thaumaturgeUnifyMetals = unify;
        }
        System.out.println("[quicksilver] Fundamentum " + net.neoforged.fml.ModList.get().getModContainerById("fundamentum")
                .map(c -> c.getModInfo().getVersion().toString()).orElse("absent"));
        helper.succeed();
    }

    /** Unified, the two mods' brass packs and unpacks one way only, and Metallurgy's ingot can still be made. */
    public static void brassThaumaturgeRoundTrip(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Item theirs = item("thaumaturge:ingot_brass"), theirNugget = item("thaumaturge:nugget_brass"), theirBlock = item("thaumaturge:metal_brass");
        Item ours = item("metallurgy:brass_ingot"), nugget = item("metallurgy:brass_nugget"), block = item("metallurgy:brass_block");
        helper.assertTrue(theirs != Items.AIR && theirBlock != Items.AIR && ours != Items.AIR, "Both mods' brass items are registered");
        for (Item nine : List.of(theirNugget, nugget)) {
            check(helper, craft(level, nine(nine)), merged(theirs, ours), 1, "Nine " + nine + " make Thaumaturge's brass");
            helper.assertTrue(recipes(level, nine(nine)).size() == 1, "One recipe takes nine " + nine + ", got " + recipes(level, nine(nine)));
        }
        for (Item ingot : List.of(theirs, ours)) {
            check(helper, craft(level, nine(ingot)), merged(theirBlock, block), 1, "Nine " + ingot + " make Thaumaturge's brass block");
            check(helper, craft(level, new ItemStack(ingot)), merged(theirNugget, nugget), 9, "One " + ingot + " breaks into Thaumaturge's nuggets");
            helper.assertTrue(recipes(level, nine(ingot)).size() == 1, "One recipe takes nine " + ingot + ", got " + recipes(level, nine(ingot)));
        }
        for (Item one : List.of(theirBlock, block)) check(helper, craft(level, new ItemStack(one)), merged(theirs, ours), 9, one + " breaks into Thaumaturge's brass");
        check(helper, smelt(level, new ItemStack(theirs)), ours, 1, "Thaumaturge's brass smelts into a Metallurgy ingot for Metallurgy gear");
        for (Item brass : List.of(ours, theirs)) {
            ItemStack[] chest = nine(brass);
            chest[4] = new ItemStack(item("metallurgy:bimetal_structure_block"));
            chest[7] = new ItemStack(Items.CHEST);
            check(helper, craft(level, chest), item("metallurgy:brass_chest"), 1, "Seven " + brass + " make a brass chest");
        }
        helper.assertTrue(loads(level, "compat/thaumaturge/brass_block_from_thaumaturge"), "Thaumaturge's brass block can be cut into Metallurgy's");
        helper.succeed();
    }

    /** Fundamentum before 2.6 merges shared metals by default and swaps every recipe result for Metallurgy's item. */
    private static Item merged(Item theirs, Item ours) {
        return net.neoforged.fml.ModList.get().getModContainerById("fundamentum")
                .filter(c -> c.getModInfo().getVersion().compareTo(new org.apache.maven.artifact.versioning.DefaultArtifactVersion("2.6.0")) < 0)
                .map(c -> ours).orElse(theirs);
    }

    static Item item(String id) {
        return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
    }

    static ItemStack[] nine(Item item) {
        ItemStack[] slots = new ItemStack[9];
        for (int i = 0; i < 9; i++) slots[i] = new ItemStack(item);
        return slots;
    }

    static void check(GameTestHelper helper, ItemStack result, Item expected, int count, String what) {
        helper.assertTrue(result.is(expected) && result.getCount() == count, what + ", got " + result);
    }

    /** Whether a Metallurgy recipe file would load under the current options. */
    static boolean loads(ServerLevel level, String recipe) {
        var file = Identifier.fromNamespaceAndPath("metallurgy", "recipe/" + recipe + ".json");
        try (var reader = level.getServer().getResourceManager().openAsReader(file)) {
            return ICondition.conditionsMatched(JsonOps.INSTANCE, JsonParser.parseReader(reader));
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    static List<String> recipes(ServerLevel level, ItemStack... slots) {
        var input = grid(slots).asCraftInput();
        return level.recipeAccess().recipeMap().getRecipesFor(RecipeType.CRAFTING, input, level)
                .map(recipe -> recipe.id().toString()).toList();
    }

    static TransientCraftingContainer grid(ItemStack... slots) {
        var menu = new AbstractContainerMenu(null, 0) {
            public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
            public boolean stillValid(Player player) { return true; }
        };
        var grid = new TransientCraftingContainer(menu, 3, 3);
        for (int i = 0; i < slots.length; i++) grid.setItem(i, slots[i].copy());
        return grid;
    }

    static ItemStack craft(ServerLevel level, ItemStack... slots) {
        var input = grid(slots).asCraftInput();
        return level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
    }

    static ItemStack smelt(ServerLevel level, ItemStack stack) {
        var input = new SingleRecipeInput(stack);
        return level.recipeAccess().getRecipeFor(RecipeType.SMELTING, input, level)
                .map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
    }
}
