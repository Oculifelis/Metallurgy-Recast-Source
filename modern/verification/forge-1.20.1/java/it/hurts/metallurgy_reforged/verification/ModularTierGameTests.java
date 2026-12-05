package it.hurts.metallurgy_reforged.verification;

import com.mojang.authlib.GameProfile;
import it.hurts.metallurgy_reforged.content.Content;
import it.hurts.metallurgy_reforged.material.Materials;
import java.io.BufferedReader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.*;
import net.minecraftforge.registries.ForgeRegistries;

/** Tinkers' pickaxes against every Metallurgy ore. Runs only when Tinkers' Construct is loaded. */
@GameTestHolder("metallurgy")
@PrefixGameTestTemplate(false)
public final class ModularTierGameTests {
    private static final Pattern TIER=Pattern.compile("\"mining_tier\"\s*:\s*\"([^\"]+)\"");

    @GameTest(template="empty",timeoutTicks=200)
    public static void tinkersPickaxesMineOresByTier(GameTestHelper helper) {
        if(!ModList.get().isLoaded("tconstruct")) { System.out.println("[metallurgy-qa] tinkers tier test skipped: tconstruct absent"); helper.succeed(); return; }
        ServerLevel level=helper.getLevel();
        Player player=FakePlayerFactory.get(level,new GameProfile(UUID.randomUUID(),"MetalTierTest"));
        Map<String,Integer> heads=new LinkedHashMap<>();
        heads.put("tconstruct:wood",0);heads.put("tconstruct:flint",1);heads.put("tconstruct:iron",2);heads.put("tconstruct:cobalt",3);heads.put("tconstruct:manyullyn",4);
        for(Materials.Definition m:Materials.ALL) {
            var res=level.getServer().getResourceManager().getResource(new ResourceLocation("metallurgy","tinkering/materials/stats/"+m.name()+".json"));
            if(res.isEmpty()) continue;
            try(BufferedReader reader=res.get().openAsReader()) {
                Matcher match=TIER.matcher(reader.lines().collect(Collectors.joining("\n")));
                if(match.find()) heads.put("metallurgy:"+m.name(),tierLevel(match.group(1)));
            } catch(Exception e) { helper.fail("Reading Tinkers' stats for "+m.name()+": "+e); return; }
        }
        BlockPos pos=helper.absolutePos(new BlockPos(1,2,1));
        List<String> wrong=new ArrayList<>();int checked=0,ores=0;
        for(var head:heads.entrySet()) {
            ItemStack tool=tool(head.getKey());
            if(!tool.isCorrectToolForDrops(Blocks.STONE.defaultBlockState())) { wrong.add(head.getKey()+" pickaxe did not build"); continue; }
            player.setItemInHand(InteractionHand.MAIN_HAND,tool);
            ores=0;
            for(Materials.Definition m:Materials.ALL) {
                if(m.oreLevel()<0) continue;
                Block block=Block.byItem(Content.stack(m.name()+"_ore").getItem());
                level.setBlockAndUpdate(pos,block.defaultBlockState());
                BlockState state=level.getBlockState(pos);
                boolean expected=head.getValue()>=m.oreLevel(),actual=state.canHarvestBlock(level,pos,player);
                if(expected!=actual) wrong.add(head.getKey()+" (tier "+head.getValue()+") on "+m.name()+"_ore (level "+m.oreLevel()+"): "+(actual?"mines":"cannot mine"));
                checked++;ores++;
            }
        }
        System.out.println("[metallurgy-qa] tinkers tier test: "+heads.size()+" heads x "+ores+" ores = "+checked+" checks, "+wrong.size()+" wrong");
        helper.assertTrue(heads.size()>20 && ores>25,"Tinkers' heads and Metallurgy ores found ("+heads.size()+", "+ores+")");
        helper.assertTrue(wrong.isEmpty(),"Tinkers' harvest mismatches: "+wrong.stream().limit(12).toList());
        helper.succeed();
    }

    private static int tierLevel(String id) {
        if(id.startsWith("metallurgy:level_")) return Integer.parseInt(id.substring(17));
        return switch(id) { case "minecraft:wood" -> 0; case "minecraft:stone" -> 1; case "minecraft:iron" -> 2; case "minecraft:diamond" -> 3; case "minecraft:netherite" -> 4; default -> -1; };
    }

    /** Builds the pickaxe the way a loaded save would: materials in NBT, then Tinkers' own stat rebuild. */
    private static ItemStack tool(String head) {
        ItemStack stack=new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("tconstruct","pickaxe")));
        ListTag materials=new ListTag();
        for(String id:List.of(head,"tconstruct:wood","tconstruct:wood")) materials.add(StringTag.valueOf(id));
        stack.getOrCreateTag().put("tic_materials",materials);
        try {
            Class<?> type=Class.forName("slimeknights.tconstruct.library.tools.nbt.ToolStack");
            Object tool=type.getMethod("from",ItemStack.class).invoke(null,stack);
            type.getMethod("rebuildStats").invoke(tool);
        } catch(ReflectiveOperationException e) { throw new IllegalStateException(e); }
        return stack;
    }
}
