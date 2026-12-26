package it.hurts.metallurgy_reforged.verification;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Without Thaumaturge, Metallurgy's own quicksilver keeps its nugget, ingot, block and dust recipes. */
@GameTestHolder("metallurgy")
@PrefixGameTestTemplate(false)
public final class QuicksilverRecipeGameTests {
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void quicksilverOwnRecipesWithoutThaumaturge(GameTestHelper helper) {
        helper.assertTrue(!net.neoforged.fml.ModList.get().isLoaded("thaumaturge"), "This check runs without Thaumaturge");
        ServerLevel level = helper.getLevel();
        Item ingot = item("metallurgy:quicksilver_ingot"), nugget = item("metallurgy:quicksilver_nugget");
        Item block = item("metallurgy:quicksilver_block"), dust = item("metallurgy:quicksilver_dust");
        check(helper, craft(level, nine(nugget)), ingot, 1, "Nine quicksilver nuggets make a quicksilver ingot");
        check(helper, craft(level, new ItemStack(ingot)), nugget, 9, "A quicksilver ingot breaks into nine nuggets");
        check(helper, craft(level, nine(ingot)), block, 1, "Nine quicksilver ingots make a block");
        check(helper, craft(level, new ItemStack(block)), ingot, 9, "A quicksilver block breaks into nine ingots");
        check(helper, smelt(level, new ItemStack(dust)), ingot, 1, "Quicksilver dust smelts into a quicksilver ingot");
        helper.succeed();
    }

    static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    static ItemStack[] nine(Item item) {
        ItemStack[] slots = new ItemStack[9];
        for (int i = 0; i < 9; i++) slots[i] = new ItemStack(item);
        return slots;
    }

    static void check(GameTestHelper helper, ItemStack result, Item expected, int count, String what) {
        helper.assertTrue(result.is(expected) && result.getCount() == count, what + ", got " + result);
    }

    static ItemStack craft(ServerLevel level, ItemStack... slots) {
        var menu = new AbstractContainerMenu(null, 0) {
            public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
            public boolean stillValid(Player player) { return true; }
        };
        var grid = new TransientCraftingContainer(menu, 3, 3);
        for (int i = 0; i < slots.length; i++) grid.setItem(i, slots[i].copy());
        var input = grid.asCraftInput();
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(recipe -> recipe.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
    }

    static ItemStack smelt(ServerLevel level, ItemStack stack) {
        var input = new SingleRecipeInput(stack);
        return level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, level)
                .map(recipe -> recipe.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
    }
}
