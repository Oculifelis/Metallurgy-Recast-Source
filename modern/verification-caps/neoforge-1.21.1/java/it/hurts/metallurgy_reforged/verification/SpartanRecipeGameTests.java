package it.hurts.metallurgy_reforged.verification;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static it.hurts.metallurgy_reforged.verification.QuicksilverGameTests.*;

/** With Spartan Weaponry loaded, metals it already covers make its own weapons, and the rest make Metallurgy's. Needs Spartan in run/mods. */
@GameTestHolder("metallurgy")
@PrefixGameTestTemplate(false)
public final class SpartanRecipeGameTests {
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void spartanKeepsSharedMetals(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (String metal : List.of("bronze", "copper", "electrum", "platinum", "silver", "steel")) {
            ItemStack[] grid = battleaxe(item("metallurgy:" + metal + "_ingot"));
            check(helper, craft(level, grid), item("spartan_weaponry_unofficial:" + metal + "_battleaxe"), 1, "A " + metal + " battleaxe is Spartan's own");
            helper.assertTrue(recipes(level, grid).size() == 1, "One recipe makes a " + metal + " battleaxe, got " + recipes(level, grid));
        }
        ItemStack[] grid = battleaxe(item("metallurgy:mithril_ingot"));
        check(helper, craft(level, grid), item("metallurgy:battleaxe_mithril"), 1, "A mithril battleaxe is still Metallurgy's");
        helper.succeed();
    }

    private static ItemStack[] battleaxe(Item ingot) {
        ItemStack[] grid = new ItemStack[9];
        for (int i = 0; i < 9; i++) grid[i] = ItemStack.EMPTY;
        for (int i : new int[]{0, 1, 2, 3, 5}) grid[i] = new ItemStack(ingot);
        grid[4] = new ItemStack(Items.STICK);
        grid[7] = new ItemStack(item("spartan_weaponry_unofficial:handle"));
        return grid;
    }
}
