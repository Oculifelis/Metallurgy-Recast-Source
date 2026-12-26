package it.hurts.metallurgy_reforged.verification;

import com.mojang.authlib.GameProfile;
import it.hurts.metallurgy_reforged.effect.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.equine.*;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import java.util.*;
import java.util.function.Consumer;

/** Extra mob drops add to what the loot table gave, never to what the victim wore, held or carried. */
public final class ExtraLootGameTests {
    private interface Bonus { void apply(LivingEntity victim,Collection<ItemEntity> drops); }
    /** Every bonus with its roll forced: the best wand cap roll and a won Hephaestus copy. */
    private static final Map<String,Bonus> BONUSES=Map.of("Wand cap bonus",(victim,drops)->ExtraLoot.grow(victim,drops,()->2),
        "Hephaestus copy",ExtraLoot::copy);

    public static void donkeyCargoAndSaddleStayTheSame(GameTestHelper helper) {
        BONUSES.forEach((name,bonus)->{
            Donkey donkey=new Donkey(EntityType.DONKEY,helper.getLevel());donkey.getSlot(499).set(new ItemStack(Items.CHEST));
            donkey.setItemSlot(EquipmentSlot.SADDLE,new ItemStack(Items.SADDLE));donkey.setGuaranteedDrop(EquipmentSlot.SADDLE);
            for(int slot=0;slot<8;slot++) donkey.getSlot(500+slot).set(new ItemStack(Items.DIAMOND,4));
            var drops=kill(helper,donkey,bonus);
            helper.assertTrue(drops.same(Items.DIAMOND,32),name+" leaves a donkey's cargo alone, got "+drops);
            helper.assertTrue(drops.same(Items.SADDLE,1) && drops.same(Items.CHEST,1),name+" leaves a donkey's saddle and chest alone, got "+drops);
        });
        helper.succeed();
    }
    public static void llamaCargoStaysTheSame(GameTestHelper helper) {
        BONUSES.forEach((name,bonus)->{
            ServerLevel level=helper.getLevel();Llama llama=new Llama(EntityType.LLAMA,level);
            // Spawning gives a llama its strength, and with it at least three slots.
            llama.finalizeSpawn(level,level.getCurrentDifficultyAt(helper.absolutePos(new BlockPos(4,2,4))),EntitySpawnReason.EVENT,null);llama.setAge(0);
            llama.getSlot(499).set(new ItemStack(Items.CHEST));
            for(int slot=0;slot<3;slot++) llama.getSlot(500+slot).set(new ItemStack(Items.DIAMOND,4));
            var drops=kill(helper,llama,bonus);
            helper.assertTrue(drops.same(Items.DIAMOND,12) && drops.same(Items.CHEST,1),name+" leaves a llama's cargo alone, got "+drops);
        });
        helper.succeed();
    }
    public static void pickedUpGearStaysTheSame(GameTestHelper helper) {
        BONUSES.forEach((name,bonus)->{
            Zombie zombie=new Zombie(helper.getLevel());
            zombie.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.DIAMOND_SWORD));zombie.setGuaranteedDrop(EquipmentSlot.MAINHAND);
            zombie.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Items.GOLD_INGOT,3));zombie.setGuaranteedDrop(EquipmentSlot.OFFHAND);
            var drops=kill(helper,zombie,bonus);
            helper.assertTrue(drops.same(Items.DIAMOND_SWORD,1) && drops.same(Items.GOLD_INGOT,3),name+" leaves what a zombie picked up alone, got "+drops);
        });
        helper.succeed();
    }
    public static void killedPlayerInventoryStaysTheSame(GameTestHelper helper) {
        BONUSES.forEach((name,bonus)->{
            ServerLevel level=helper.getLevel();DamageSource source=level.damageSources().playerAttack(attacker(level));
            var victim=new FakePlayer(level,new GameProfile(UUID.randomUUID(),"ExtraLootDeath")) { void dropAll() { dropAllDeathLoot(level,source); } };
            victim.setPos(helper.absoluteVec(new Vec3(4.5,2,4.5)));
            for(int slot=0;slot<8;slot++) victim.getInventory().setItem(slot,new ItemStack(Items.DIAMOND,4));
            var drops=watch(victim,victim::dropAll,bonus);
            helper.assertTrue(drops.same(Items.DIAMOND,32),name+" leaves a killed player's items alone, got "+drops);
        });
        helper.succeed();
    }
    public static void lootTableDropsStillGetTheBonus(GameTestHelper helper) {
        ServerLevel level=helper.getLevel();
        var grown=kill(helper,new IronGolem(EntityType.IRON_GOLEM,level),BONUSES.get("Wand cap bonus"));int iron=grown.before(Items.IRON_INGOT);
        helper.assertTrue(iron>=3 && grown.after(Items.IRON_INGOT)==iron+2,"The wand cap bonus still adds to loot table drops, got "+grown);
        var copied=kill(helper,new IronGolem(EntityType.IRON_GOLEM,level),BONUSES.get("Hephaestus copy"));iron=copied.before(Items.IRON_INGOT);
        helper.assertTrue(iron>=3 && copied.after(Items.IRON_INGOT)==iron*2,"The Hephaestus copy still doubles loot table drops, got "+copied);
        var both=kill(helper,new IronGolem(EntityType.IRON_GOLEM,level),(victim,drops)->{ for(String name:List.of("Wand cap bonus","Hephaestus copy")) BONUSES.get(name).apply(victim,drops); });iron=both.before(Items.IRON_INGOT);
        helper.assertTrue(iron>=3 && both.after(Items.IRON_INGOT)==(iron+2)*2,"Both bonuses work on the same kill, got "+both);
        helper.succeed();
    }

    /** Item counts before anything touched the drops, and after the bonus. */
    private record Drops(Map<Item,Integer> before,Map<Item,Integer> after) {
        int before(Item item) { return before.getOrDefault(item,0); }
        int after(Item item) { return after.getOrDefault(item,0); }
        boolean same(Item item,int count) { return before(item)==count && after(item)==count; }
    }
    /** Runs the bonus last, after the metal weapon bonus has read the same drops. */
    private static Drops watch(LivingEntity victim,Runnable death,Bonus bonus) {
        Drops drops=new Drops(new HashMap<>(),new HashMap<>());
        Consumer<LivingDropsEvent> first=event->{ if(event.getEntity()==victim) count(event.getDrops(),drops.before); };
        Consumer<LivingDropsEvent> last=event->{
            if(event.getEntity()!=victim) return;
            bonus.apply(victim,event.getDrops());count(event.getDrops(),drops.after);event.getDrops().clear();
        };
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST,false,LivingDropsEvent.class,first);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,false,LivingDropsEvent.class,last);
        try { death.run(); } finally { NeoForge.EVENT_BUS.unregister(first);NeoForge.EVENT_BUS.unregister(last); }
        return drops;
    }
    private static void count(Collection<ItemEntity> drops,Map<Item,Integer> counts) {
        for(ItemEntity drop:drops) counts.merge(drop.getItem().getItem(),drop.getItem().getCount(),Integer::sum);
    }
    private static Drops kill(GameTestHelper helper,LivingEntity victim,Bonus bonus) {
        ServerLevel level=helper.getLevel();victim.setPos(helper.absoluteVec(new Vec3(4.5,2,4.5)));
        return watch(victim,()->VersionBridge.hit(victim,level.damageSources().playerAttack(attacker(level)),1000),bonus);
    }
    /** Bare hands, so no metal weapon changes the drops. */
    private static Player attacker(ServerLevel level) { return FakePlayerFactory.get(level,new GameProfile(UUID.randomUUID(),"ExtraLootTest")); }
    private ExtraLootGameTests() {}
}
