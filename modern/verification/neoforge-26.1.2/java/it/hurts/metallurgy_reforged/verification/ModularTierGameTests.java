package it.hurts.metallurgy_reforged.verification;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/** Modular tool harvest tiers against every Metallurgy ore. */
public final class ModularTierGameTests {
    private ModularTierGameTests() { }

    /** Harvest level each ore needs (0 wood .. 6). */
    static final Map<String,Integer> ORE_LEVELS=new TreeMap<>();
    static {
        for(String s:new String[]{"copper","deep_iron","prometheum","tin","zinc"}) ORE_LEVELS.put(s,1);
        for(String s:new String[]{"infuscolium","manganese","osmium","silver"}) ORE_LEVELS.put(s,2);
        for(String s:new String[]{"astral_silver","ignatius","oureclase","rubracium","shadow_iron"}) ORE_LEVELS.put(s,3);
        for(String s:new String[]{"ceruclase","eximite","kalendrite","midasium","orichalcum","platinum","vulcanite"}) ORE_LEVELS.put(s,4);
        for(String s:new String[]{"carmot","lemurite","meutoite","mithril","sanguinite","vyroxeres"}) ORE_LEVELS.put(s,5);
        for(String s:new String[]{"adamantine","alduorite","atlarus","lutetium"}) ORE_LEVELS.put(s,6);
    }

    /** Hephaestus tier positions: wood, stone, iron, diamond, gold, netherite, adamantite, aurichalcum. */
    private static final int[] POSITION_LEVEL={0,1,2,3,0,4,5,6};

    public static void hephaestusPickaxesMineOresByTier(GameTestHelper helper) {
        if(!ModList.get().isLoaded("hephaestus_tools")) {
            System.out.println("[metallurgy-qa] hephaestus tier test skipped: hephaestus_tools absent");
            helper.succeed();
            return;
        }
        Heph.run(helper);
    }

    /** Kept apart so the outer class loads without Hephaestus Tools. */
    private static final class Heph {
        static void run(GameTestHelper helper) {
            ServerLevel level=helper.getLevel();
            Player player=FakePlayerFactory.get(level,new GameProfile(UUID.randomUUID(),"TierTest"));
            var pickaxe=BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("hephaestus_tools","pickaxe"));
            Map<String,Integer> heads=new TreeMap<>();
            var resources=level.getServer().getResourceManager().listResources("hephaestus_tools/materials",
                    id->id.getNamespace().equals("metallurgy") && id.getPath().endsWith(".json"));
            resources.forEach((id,res)->{
                try(Reader r=res.openAsReader()) {
                    JsonObject o=JsonParser.parseReader(r).getAsJsonObject();
                    String name=id.getPath().substring(id.getPath().lastIndexOf('/')+1).replace(".json","");
                    if(o.has("head_stats")) heads.put(name,POSITION_LEVEL[o.getAsJsonObject("head_stats").get("tier").getAsInt()]);
                } catch(Exception e) { throw new IllegalStateException("Cannot read "+id,e); }
            });
            BlockPos pos=helper.absolutePos(new BlockPos(2,2,2));
            List<String> bad=new ArrayList<>();
            int built=0, checks=0;
            for(var head:heads.entrySet()) {
                ItemStack tool=com.titammods.hephaestus_tools.tools.helper.ToolBuildHandler.buildSingleMaterial(pickaxe,
                        com.titammods.hephaestus_tools.materials.MaterialId.of("hephaestus_tools",head.getKey()));
                if(tool.isEmpty()) { bad.add(head.getKey()+": tool not built"); continue; }
                built++;
                player.setItemInHand(InteractionHand.MAIN_HAND,tool);
                level.setBlockAndUpdate(pos,Blocks.STONE.defaultBlockState());
                if(!level.getBlockState(pos).canHarvestBlock(level,pos,player)) bad.add(head.getKey()+": cannot mine stone");
                for(var ore:ORE_LEVELS.entrySet()) {
                    Block block=BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("metallurgy",ore.getKey()+"_ore"));
                    if(block==Blocks.AIR) continue;
                    level.setBlockAndUpdate(pos,block.defaultBlockState());
                    BlockState state=level.getBlockState(pos);
                    boolean expect=head.getValue()>=ore.getValue(), actual=state.canHarvestBlock(level,pos,player);
                    checks++;
                    if(expect!=actual) bad.add(head.getKey()+"(level "+head.getValue()+") on "+ore.getKey()+"(level "+ore.getValue()+"): got "+actual);
                }
            }
            level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
            System.out.println("[metallurgy-qa] hephaestus tier test: heads="+heads.size()+" built="+built+" checks="+checks+" mismatches="+bad);
            helper.assertTrue(built>20,"Hephaestus pickaxes built from Metallurgy materials: "+built);
            helper.assertTrue(checks>500,"Ore checks run: "+checks);
            helper.assertTrue(bad.isEmpty(),"Harvest mismatches: "+bad);
            helper.succeed();
        }
    }
}
