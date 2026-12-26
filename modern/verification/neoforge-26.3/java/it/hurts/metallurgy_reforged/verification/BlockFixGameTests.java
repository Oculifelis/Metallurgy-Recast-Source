package it.hurts.metallurgy_reforged.verification;

import com.mojang.authlib.GameProfile;
import it.hurts.metallurgy_reforged.content.Content;
import it.hurts.metallurgy_reforged.machine.ChamberEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.*;

/** Dust ores with Silk Touch, quicksilver tools on instant blocks, charcoal blocks, and pipes on the Sublimation Chamber. */
@EventBusSubscriber(modid="metallurgy_checks")
public final class BlockFixGameTests {
    @SubscribeEvent public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION,helper->{
            helper.register(Identifier.fromNamespaceAndPath("metallurgy","silktouchtakesdustores"),BlockFixGameTests::silkTouchTakesDustOres);
            helper.register(Identifier.fromNamespaceAndPath("metallurgy","quicksilvertoolsbreakplants"),BlockFixGameTests::quicksilverToolsBreakPlants);
            helper.register(Identifier.fromNamespaceAndPath("metallurgy","charcoalblockunpacksintocharcoal"),BlockFixGameTests::charcoalBlockUnpacksIntoCharcoal);
            helper.register(Identifier.fromNamespaceAndPath("metallurgy","chambertakesonebatchfrompipes"),BlockFixGameTests::chamberTakesOneBatchFromPipes);
        });
    }
    public static void silkTouchTakesDustOres(GameTestHelper helper) {
        ServerLevel level=helper.getLevel();BlockPos pos=helper.absolutePos(new BlockPos(1,1,1));
        ItemStack plain=new ItemStack(Items.NETHERITE_PICKAXE),silk=plain.copy();silk.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH),1);
        for(String id:List.of("sulfur_ore","phosphorite_ore","tar_ore","potash_ore")) {
            var ore=Content.BLOCK_MAP.get(id).get();
            var dropped=Block.getDrops(ore.defaultBlockState(),level,pos,null,null,silk);
            helper.assertTrue(dropped.size()==1 && dropped.get(0).is(ore.asItem()),"Silk Touch takes "+id+", got "+dropped);
            dropped=Block.getDrops(ore.defaultBlockState(),level,pos,null,null,plain);
            helper.assertTrue(!dropped.isEmpty() && dropped.stream().noneMatch(stack->stack.is(ore.asItem())),"A plain pickaxe gets the drops of "+id+", got "+dropped);
        }
        helper.succeed();
    }
    public static void quicksilverToolsBreakPlants(GameTestHelper helper) {
        ServerLevel level=helper.getLevel();BlockPos pos=helper.absolutePos(new BlockPos(1,1,1));
        var player=FakePlayerFactory.get(level,new GameProfile(UUID.randomUUID(),"MetalTest"));
        for(String tool:List.of("quicksilver_pickaxe","quicksilver_axe","quicksilver_shovel")) {
            player.setItemInHand(InteractionHand.MAIN_HAND,Content.stack(tool));
            for(Block block:List.of(Blocks.TORCH,Blocks.POPPY)) {
                float progress=block.defaultBlockState().getDestroyProgress(player,level,pos);
                helper.assertTrue(progress>=1,tool+" breaks "+block+" at once, got "+progress);
            }
        }
        helper.succeed();
    }
    public static void charcoalBlockUnpacksIntoCharcoal(GameTestHelper helper) {
        ServerLevel level=helper.getLevel();
        var menu=new AbstractContainerMenu(null,0) {
            public ItemStack quickMoveStack(Player player,int slot) { return ItemStack.EMPTY; }
            public boolean stillValid(Player player) { return true; }
        };
        var grid=new TransientCraftingContainer(menu,3,3);grid.setItem(0,Content.stack("charcoal_block"));
        ItemStack result=level.recipeAccess().getRecipeFor(RecipeType.CRAFTING,grid.asCraftInput(),level).map(recipe->recipe.value().assemble(grid.asCraftInput())).orElse(ItemStack.EMPTY);
        helper.assertTrue(result.is(Items.CHARCOAL) && result.getCount()==9,"A charcoal block makes nine charcoal, got "+result);
        helper.succeed();
    }
    public static void chamberTakesOneBatchFromPipes(GameTestHelper helper) {
        ServerLevel level=helper.getLevel();BlockPos pos=helper.absolutePos(new BlockPos(3,2,3));
        level.setBlockAndUpdate(pos,Content.BLOCK_MAP.get("sublimation_chamber").get().defaultBlockState());
        ChamberEntity chamber=(ChamberEntity)level.getBlockEntity(pos);
        var top=new TestTransferHandler(level.getCapability(Capabilities.Item.BLOCK,pos,Direction.UP));
        ItemStack blocks=Content.stack("adamantine_block");blocks.setCount(40);
        ItemStack rest=top.insertItem(0,blocks,false);int batch=chamber.getItem(0).getCount();
        helper.assertTrue(batch>0 && batch<40 && rest.getCount()==40-batch,"One batch goes in, got "+batch+" with "+rest.getCount()+" left");
        top.insertItem(0,rest,false);
        helper.assertTrue(chamber.getItem(0).getCount()==batch,"A full batch takes no more, got "+chamber.getItem(0).getCount());
        chamber.setItem(1,new ItemStack(Items.COAL,2));
        var bottom=new TestTransferHandler(level.getCapability(Capabilities.Item.BLOCK,pos,Direction.DOWN));
        helper.assertTrue(bottom.extractItem(0,1,false).isEmpty() && chamber.getItem(1).getCount()==2,"Fuel stays in the chamber");
        helper.succeed();
    }
    private BlockFixGameTests() {}
}
