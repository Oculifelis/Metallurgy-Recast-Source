package it.hurts.metallurgy_reforged.verification;

import it.hurts.metallurgy_reforged.content.Content;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.ArrayList;
import java.util.List;

/** Ore loot tables in the 26.3 format: a plain pickaxe gets the ore's drop, Silk Touch gets the ore block. */
@EventBusSubscriber(modid = "metallurgy_checks")
public final class OreLootGameTests {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, helper ->
            helper.register(Identifier.fromNamespaceAndPath("metallurgy", "oreloot"), OreLootGameTests::oreLoot));
    }

    public static void oreLoot(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        Holder<Enchantment> silk = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH);
        ItemStack pick = new ItemStack(Items.NETHERITE_PICKAXE);
        ItemStack silkPick = pick.copy();
        silkPick.enchant(silk, 1);
        int ores = 0, silkOres = 0;
        List<String> fails = new ArrayList<>();
        for (var entry : Content.BLOCK_MAP.entrySet()) {
            if (!entry.getKey().endsWith("_ore")) continue;
            ores++;
            Block block = entry.getValue().get();
            BlockState state = block.defaultBlockState();
            Item self = block.asItem();
            List<ItemStack> plain = Block.getDrops(state, level, pos, null, null, pick);
            List<ItemStack> silky = Block.getDrops(state, level, pos, null, null, silkPick);
            boolean silkSelf = silky.stream().anyMatch(s -> s.is(self));
            boolean plainSelf = plain.stream().anyMatch(s -> s.is(self));
            if (silkSelf) silkOres++;
            if (plain.isEmpty()) fails.add(entry.getKey() + " drops nothing");
            else if (silkSelf && plainSelf) fails.add(entry.getKey() + " drops itself without Silk Touch");
        }
        System.out.println("ORELOOT ores=" + ores + " silk_alternatives=" + silkOres + " fails=" + fails.size() + " " + fails.stream().limit(8).toList());
        // 44 metal ores; copper ore became vanilla copper on 26.x.
        helper.assertTrue(silkOres >= 44, "Silk Touch alternatives work on the metal ores (" + silkOres + ")");
        helper.assertTrue(fails.isEmpty(), "Ores drop their item without Silk Touch: " + fails.stream().limit(5).toList());
        helper.succeed();
    }
}
