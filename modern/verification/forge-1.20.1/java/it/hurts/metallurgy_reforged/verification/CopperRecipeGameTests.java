package it.hurts.metallurgy_reforged.verification;

import it.hurts.metallurgy_reforged.content.Content;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Minecraft's copper block always unpacks into Minecraft's ingots, and Metallurgy's copper packs and unpacks on its own. */
@GameTestHolder("metallurgy")
@PrefixGameTestTemplate(false)
public final class CopperRecipeGameTests {
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void copperBlocksKeepTheirOwnIngots(GameTestHelper helper) {
        Item ingot = Content.stack("copper_ingot").getItem(), block = Content.stack("copper_block").getItem();
        check(helper, Items.COPPER_BLOCK, 1, Items.COPPER_INGOT, 9);
        check(helper, Items.COPPER_INGOT, 9, Items.COPPER_BLOCK, 1);
        check(helper, block, 1, ingot, 9);
        check(helper, ingot, 9, block, 1);
        helper.succeed();
    }

    private static void check(GameTestHelper helper, Item input, int slots, Item expected, int count) {
        var menu = new AbstractContainerMenu(null, 0) {
            public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
            public boolean stillValid(Player player) { return true; }
        };
        var grid = new TransientCraftingContainer(menu, 3, 3);
        for (int i = 0; i < slots; i++) grid.setItem(i, new ItemStack(input));
        var level = helper.getLevel();
        ItemStack result = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level)
                .map(recipe -> recipe.assemble(grid, level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(result.is(expected) && result.getCount() == count, slots + " " + input + " make " + count + " " + expected + ", got " + result);
    }
}
