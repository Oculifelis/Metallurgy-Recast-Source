package it.hurts.metallurgy_reforged.verification;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static it.hurts.metallurgy_reforged.verification.QuicksilverRecipeGameTests.*;

/** Minecraft's copper block always unpacks into Minecraft's ingots, and Metallurgy's copper packs and unpacks on its own. */
@GameTestHolder("metallurgy")
@PrefixGameTestTemplate(false)
public final class CopperRecipeGameTests {
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void copperBlocksKeepTheirOwnIngots(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Item ingot = item("metallurgy:copper_ingot"), block = item("metallurgy:copper_block");
        check(helper, craft(level, new ItemStack(Items.COPPER_BLOCK)), Items.COPPER_INGOT, 9, "A Minecraft copper block makes nine Minecraft ingots");
        check(helper, craft(level, nine(Items.COPPER_INGOT)), Items.COPPER_BLOCK, 1, "Nine Minecraft copper ingots make a Minecraft block");
        check(helper, craft(level, new ItemStack(block)), ingot, 9, "A Metallurgy copper block makes nine Metallurgy ingots");
        check(helper, craft(level, nine(ingot)), block, 1, "Nine Metallurgy copper ingots make a Metallurgy block");
        helper.succeed();
    }
}
