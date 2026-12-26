package it.hurts.metallurgy_reforged.verification;

import com.mojang.authlib.GameProfile;
import it.hurts.metallurgy_reforged.content.Content;
import it.hurts.metallurgy_reforged.effect.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.neoforged.neoforge.gametest.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.Donkey;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import java.util.*;
import java.util.function.Consumer;

/** Shadow Steel pairs, items a mob or player carried, Desichalkos kills, leftover item data and Krik armor below Y 0. */
@GameTestHolder("metallurgy")
@PrefixGameTestTemplate(false)
public final class CrashDupeGameTests {
    @GameTest(template="empty",timeoutTicks=100)
    public static void shadowSteelPairStops(GameTestHelper helper) {
        ServerLevel level=helper.getLevel();
        level.setBlockAndUpdate(helper.absolutePos(new BlockPos(5,2,4)),Blocks.LIGHT.defaultBlockState());
        helper.runAfterDelay(10,()->{
            Zombie one=zombie(helper,4,2,4),two=zombie(helper,5,2,5);
            // A light hit first: 1.20.1 only repeats while both are still in their short cooldown.
            VersionBridge.hit(one,level.damageSources().generic(),1);VersionBridge.hit(two,level.damageSources().generic(),1);
            wear(one,"shadow_steel");wear(two,"shadow_steel");float before=one.getHealth(),other=two.getHealth();
            boolean endless=false;
            try { VersionBridge.hit(one,level.damageSources().generic(),2); } catch(StackOverflowError error) { endless=true; }
            float first=before-one.getHealth(),second=other-two.getHealth();one.discard();two.discard();
            helper.assertTrue(!endless,"Two Shadow Steel wearers in the light do not hit each other without end");
            helper.assertTrue(first<=2.001F,"The first wearer takes only the hit it was given, took "+first);
            helper.assertTrue(second>0,"The burst still burns the other wearer");
            helper.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void midasiumChangesOnlyLoot(GameTestHelper helper) {
        ServerLevel level=helper.getLevel();Player attacker=attacker(level,"midasium");
        carriedStayTheSame(helper,donkey(level,helper.absoluteVec(new Vec3(4.5,2,4.5))),attacker,"Midasium");
        Zombie armed=zombie(helper,4,2,4);armed.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.IRON_SWORD));armed.setGuaranteedDrop(EquipmentSlot.MAINHAND);
        var swords=kill(level,armed,attacker).stream().filter(drop->drop.before.is(Items.IRON_SWORD)).toList();
        helper.assertTrue(swords.size()==1 && swords.get(0).same(),"A zombie's own sword drops once and unchanged");
        IronGolem golem=new IronGolem(EntityType.IRON_GOLEM,level);golem.setPos(helper.absoluteVec(new Vec3(4.5,2,4.5)));
        var loot=kill(level,golem,attacker);
        helper.assertTrue(!loot.isEmpty() && loot.stream().allMatch(drop->drop.now().is(Items.GOLD_INGOT) && drop.now().getCount()==drop.before.getCount() || drop.now().getCount()==drop.before.getCount()+1),"Loot table drops still get the Midasium bonus");
        helper.succeed();
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void eximiteChangesOnlyLoot(GameTestHelper helper) {
        ServerLevel end=helper.getLevel().getServer().getLevel(Level.END);
        carriedStayTheSame(helper,donkey(end,new Vec3(0.5,200,0.5)),attacker(end,"eximite"),"Eximite");
        helper.succeed();
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void killedPlayerDropsStayTheSame(GameTestHelper helper) {
        ServerLevel level=helper.getLevel().getServer().getLevel(Level.END);
        for(String metal:List.of("midasium","ignatius","eximite")) {
            DamageSource source=level.damageSources().playerAttack(attacker(level,metal));
            var victim=new FakePlayer(level,new GameProfile(UUID.randomUUID(),"DropTest")) { void dropAll() { dropAllDeathLoot(level,source); } };
            victim.setPos(0.5,200,0.5);
            for(int slot=0;slot<8;slot++) victim.getInventory().setItem(slot,new ItemStack(Items.RAW_IRON));
            var drops=watch(victim,victim::dropAll);
            helper.assertTrue(drops.size()==8 && drops.stream().allMatch(drop->drop.before.is(Items.RAW_IRON) && drop.same()),"A player killed with "+metal+" drops exactly what they carried, got "+drops);
        }
        helper.succeed();
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void desichalkosKillsAreRealDeaths(GameTestHelper helper) {
        ServerLevel level=helper.getLevel();DamageSource source=level.damageSources().playerAttack(attacker(level,"desichalkos"));
        int[] deaths={0};
        Zombie target=new Zombie(level) { @Override public void die(DamageSource cause) { deaths[0]++;super.die(cause); } };
        ready(helper,target,4,2,4);target.setHealth(20);
        VersionBridge.hit(target,source,4);
        helper.assertTrue(Math.abs(target.getHealth()-16)<0.001F,"The first hit takes 4 health");
        VersionBridge.hit(target,source,100);
        helper.assertTrue(target.getHealth()<=0 && deaths[0]==1,"A deadly second hit within half a second is a real death, health "+target.getHealth()+" deaths "+deaths[0]);
        Zombie saved=zombie(helper,6,2,6);saved.setHealth(20);saved.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Items.TOTEM_OF_UNDYING));
        VersionBridge.hit(saved,source,4);VersionBridge.hit(saved,source,100);
        helper.assertTrue(saved.isAlive() && saved.getHealth()>0 && saved.getOffhandItem().isEmpty(),"A totem still saves its holder from the second hit");
        Zombie armored=zombie(helper,2,2,6);armored.getAttribute(Attributes.ARMOR).setBaseValue(20);armored.setAbsorptionAmount(4);armored.setHealth(50);
        VersionBridge.buff(armored,"resistance",100,1);VersionBridge.hit(armored,source,10);
        helper.assertTrue(Math.abs(armored.getHealth()-40)<0.001F && armored.getAbsorptionAmount()==0,"Armor, resistance and absorption still do not help, health "+armored.getHealth());
        target.discard();saved.discard();armored.discard();
        helper.succeed();
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void heldItemsStayStackable(GameTestHelper helper) {
        Player holder=FakePlayerFactory.get(helper.getLevel(),new GameProfile(UUID.randomUUID(),"MetalTest"));
        ItemStack stack=new ItemStack(Items.DIAMOND);holder.setItemInHand(InteractionHand.MAIN_HAND,stack);
        ToolEffects.cleanup(holder);
        helper.assertTrue(!stack.has(net.minecraft.core.component.DataComponents.CUSTOM_DATA) && ItemStack.isSameItemSameComponents(stack,new ItemStack(Items.DIAMOND)),"Logging out leaves nothing on the held item");
        try(State state=VersionBridge.stack(stack)) { state.integer("hoe.range",2); }
        ToolEffects.cleanup(holder);
        helper.assertTrue(!stack.has(net.minecraft.core.component.DataComponents.CUSTOM_DATA),"Taking off the last value takes the whole tag off");
        stack.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.EMPTY);
        ToolEffects.cleanup(holder);
        helper.assertTrue(!stack.has(net.minecraft.core.component.DataComponents.CUSTOM_DATA),"An empty tag left by an older version is taken off");
        try(State state=VersionBridge.stack(stack)) { state.integer("hoe.range",2);state.integer("kept",7); }
        ToolEffects.cleanup(holder);
        try(State state=VersionBridge.stack(stack)) { helper.assertTrue(state.integer("kept")==7 && !state.has("hoe.range"),"Other values stay"); }
        helper.succeed();
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void krikDoesNotLiftBelowZero(GameTestHelper helper) {
        Player wearer=FakePlayerFactory.get(helper.getLevel(),new GameProfile(UUID.randomUUID(),"MetalTest"));wearer.getInventory().clearContent();
        wear(wearer,"krik");wearer.setPos(0.5,-30,0.5);wearer.setDeltaMovement(0,-0.5,0);
        ArmorControls.tick(wearer);
        helper.assertTrue(wearer.getDeltaMovement().y==-0.5,"Krik armor at height 0 does not lift its wearer below Y 0, speed "+wearer.getDeltaMovement().y);
        try(State state=VersionBridge.entity(wearer)) { state.integer("krik_height",1); }
        ArmorControls.tick(wearer);
        helper.assertTrue(wearer.getDeltaMovement().y==0.4,"A chosen height still lifts");
        ArmorControls.cleanup(wearer);helper.succeed();
    }

    @GameTest(template="empty",timeoutTicks=140)
    public static void revivedMobsDropCargoOnce(GameTestHelper helper) {
        ServerLevel level=helper.getLevel();Player attacker=attacker(level,"eximite");attacker.setItemSlot(EquipmentSlot.HEAD,Content.stack("sanguinite_helmet"));
        revives(helper,donkey(level,Vec3.ZERO),attacker,Items.DIAMOND,8,"chest contents");
        var enderman=new net.minecraft.world.entity.monster.EnderMan(EntityType.ENDERMAN,level);enderman.setCarriedBlock(Blocks.STONE.defaultBlockState());
        revives(helper,enderman,attacker,Items.STONE,1,"carried block");
        var pig=new net.minecraft.world.entity.animal.Pig(EntityType.PIG,level);((it.hurts.metallurgy_reforged.mixin.PigAccess)pig).metallurgy$steering().setSaddle(true);
        revives(helper,pig,attacker,Items.SADDLE,1,"saddle");
        var strider=new net.minecraft.world.entity.monster.Strider(EntityType.STRIDER,level);((it.hurts.metallurgy_reforged.mixin.StriderAccess)strider).metallurgy$steering().setSaddle(true);
        revives(helper,strider,attacker,Items.SADDLE,1,"saddle");
        helper.runAfterDelay(65,helper::succeed);
    }
    private static void revives(GameTestHelper helper,Mob mob,Player attacker,Item item,int count,String what) {
        ServerLevel level=helper.getLevel();mob.setPos(helper.absoluteVec(new Vec3(4.5,2,4.5)));mob.setNoAi(true);mob.setNoGravity(true);level.addFreshEntity(mob);
        int first=kill(level,mob,attacker).stream().filter(drop->drop.before.is(item)).mapToInt(drop->drop.before.getCount()).sum();
        helper.assertTrue(first==count,"The first death drops the "+what+", got "+first);
        helper.runAfterDelay(58,()->{
            helper.assertTrue(mob.isAlive(),"Sanguinite armor revives the mob with the "+what);
            int second=kill(level,mob,attacker).stream().filter(drop->drop.before.is(item)).mapToInt(drop->drop.before.getCount()).sum();mob.discard();
            helper.assertTrue(second==0,"A revived mob does not drop its "+what+" again, got "+second);
        });
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void bonusLootStaysInLegalStacks(GameTestHelper helper) {
        ServerLevel level=helper.getLevel();Player attacker=attacker(level,"midasium");int doubled=0;
        for(int i=0;i<12;i++) {
            var evoker=new net.minecraft.world.entity.monster.Evoker(EntityType.EVOKER,level);evoker.setPos(helper.absoluteVec(new Vec3(4.5,2,4.5)));
            List<Collection<ItemEntity>> seen=new ArrayList<>();
            Consumer<LivingDropsEvent> watcher=event->{ if(event.getEntity()==evoker) seen.add(event.getDrops()); };
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.HIGHEST,false,LivingDropsEvent.class,watcher);
            try { VersionBridge.hit(evoker,level.damageSources().playerAttack(attacker),1000); } finally { net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(watcher); }
            helper.assertTrue(seen.size()==1 && seen.get(0).stream().allMatch(drop->drop.getItem().getCount()<=drop.getItem().getMaxStackSize()),"No drop is larger than its stack limit");
            long totems=seen.get(0).stream().filter(drop->drop.getItem().is(Items.TOTEM_OF_UNDYING)).count();
            helper.assertTrue(totems==0 || totems==2,"The bonus totem drops beside the first one, got "+totems);
            if(totems==2) doubled++;
        }
        helper.assertTrue(doubled>0,"Midasium still doubles a totem");
        helper.succeed();
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void inolashiteForgetsDeathAndOldArmor(GameTestHelper helper) {
        ServerLevel level=helper.getLevel();
        for(boolean died:new boolean[]{true,false}) {
            var wearer=new FakePlayer(level,new GameProfile(UUID.randomUUID(),"RecallTest"));
            wearer.setPos(helper.absoluteVec(new Vec3(8.5,3,8.5)));wear(wearer,"inolashite");
            wearer.tickCount=5;ArmorControls.tick(wearer);
            if(died) wearer.setHealth(0);else for(var slot:EquipmentEffects.ARMOR_SLOTS) wearer.setItemSlot(slot,ItemStack.EMPTY);
            wearer.tickCount=10;ArmorControls.tick(wearer);
            wearer.setHealth(20);wear(wearer,"inolashite");wearer.setShiftKeyDown(true);ArmorControls.jumped(wearer);
            try(State state=VersionBridge.entity(wearer)) { helper.assertTrue(!state.has("inolashite_recall_at"),died?"No recall to where the player died":"No recall to before the armor was taken off"); }
            ArmorControls.cleanup(wearer);
        }
        helper.succeed();
    }

    /** One dropped item as it was before any weapon touched it, and the entity to read it from afterwards. */
    private record Drop(ItemEntity entity,ItemStack before) {
        ItemStack now() { return entity.getItem(); }
        boolean same() { return ItemStack.matches(before,now()); }
        @Override public String toString() { return before+" -> "+now(); }
    }
    private static List<Drop> watch(LivingEntity victim,Runnable death) {
        List<Drop> drops=new ArrayList<>();
        Consumer<LivingDropsEvent> watcher=event->{ if(event.getEntity()==victim) for(ItemEntity drop:event.getDrops()) drops.add(new Drop(drop,drop.getItem().copy())); };
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.HIGHEST,false,LivingDropsEvent.class,watcher);
        try { death.run(); } finally { net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(watcher); }
        return drops;
    }
    private static List<Drop> kill(ServerLevel level,LivingEntity victim,Player attacker) {
        return watch(victim,()->VersionBridge.hit(victim,level.damageSources().playerAttack(attacker),1000));
    }
    @GameTest(template="empty")
    public static void disarmLeavesTradeOffersShown(GameTestHelper helper) {
        ServerLevel level=helper.getLevel();Player attacker=attacker(level,"hepatizon");
        var villager=new net.minecraft.world.entity.npc.Villager(EntityType.VILLAGER,level);Zombie zombie=new Zombie(level);
        for(Mob mob:new Mob[]{villager,zombie}) {
            mob.setPos(helper.absoluteVec(new Vec3(mob==villager?2.5:5.5,2,2.5)));mob.setNoAi(true);mob.setNoGravity(true);level.addFreshEntity(mob);
            for(EquipmentSlot slot:EquipmentSlot.values()) mob.setItemSlot(slot,ItemStack.EMPTY);
            mob.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.EMERALD));
            for(int i=0;i<200;i++) { mob.setHealth(mob.getMaxHealth());mob.invulnerableTime=0;VersionBridge.hit(mob,level.damageSources().playerAttack(attacker),1); }
        }
        boolean kept=villager.getMainHandItem().is(Items.EMERALD),taken=zombie.getMainHandItem().isEmpty();
        villager.discard();zombie.discard();
        helper.assertTrue(kept,"A villager keeps the trade item it is showing");
        helper.assertTrue(taken,"An ordinary mob is still disarmed");
        helper.succeed();
    }
    private static void carriedStayTheSame(GameTestHelper helper,Donkey donkey,Player attacker,String metal) {
        var carried=kill((ServerLevel)donkey.level(),donkey,attacker).stream().filter(drop->drop.before.is(Items.DIAMOND)).toList();
        helper.assertTrue(carried.size()==8 && carried.stream().allMatch(Drop::same),metal+" leaves the items in a donkey's chest alone, got "+carried);
    }
    private static Donkey donkey(ServerLevel level,Vec3 pos) {
        Donkey donkey=new Donkey(EntityType.DONKEY,level);donkey.setPos(pos);donkey.getSlot(499).set(new ItemStack(Items.CHEST));
        for(int slot=0;slot<8;slot++) donkey.getSlot(500+slot).set(new ItemStack(Items.DIAMOND));
        return donkey;
    }
    /** Looting 3 makes the Midasium and Ignatius rolls certain. */
    private static Player attacker(ServerLevel level,String metal) {
        Player attacker=FakePlayerFactory.get(level,new GameProfile(UUID.randomUUID(),"MetalTest"));
        ItemStack sword=Content.stack(metal+"_sword");sword.enchant(level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getOrThrow(net.minecraft.world.item.enchantment.Enchantments.LOOTING),3);attacker.setItemInHand(InteractionHand.MAIN_HAND,sword);return attacker;
    }
    private static void wear(LivingEntity entity,String metal) {
        entity.setItemSlot(EquipmentSlot.HEAD,Content.stack(metal+"_helmet"));entity.setItemSlot(EquipmentSlot.CHEST,Content.stack(metal+"_chestplate"));
        entity.setItemSlot(EquipmentSlot.LEGS,Content.stack(metal+"_leggings"));entity.setItemSlot(EquipmentSlot.FEET,Content.stack(metal+"_boots"));
    }
    private static Zombie zombie(GameTestHelper helper,int x,int y,int z) { Zombie zombie=new Zombie(helper.getLevel());ready(helper,zombie,x,y,z);return zombie; }
    private static void ready(GameTestHelper helper,Zombie zombie,int x,int y,int z) {
        zombie.setPos(helper.absoluteVec(new Vec3(x+0.5,y,z+0.5)));zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);zombie.getAttribute(Attributes.ARMOR).setBaseValue(0);
        zombie.setHealth(100);zombie.setNoAi(true);zombie.setNoGravity(true);
        try(State state=VersionBridge.entity(zombie)) { state.flag("spawn_equipment_tried",true); }
        helper.getLevel().addFreshEntity(zombie);
    }
    private CrashDupeGameTests() {}
}
