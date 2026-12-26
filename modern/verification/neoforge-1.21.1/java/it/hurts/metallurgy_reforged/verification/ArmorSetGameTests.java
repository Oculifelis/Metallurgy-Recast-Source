package it.hurts.metallurgy_reforged.verification;

import com.mojang.authlib.GameProfile;
import it.hurts.metallurgy_reforged.content.Content;
import it.hurts.metallurgy_reforged.effect.*;
import it.hurts.metallurgy_reforged.material.Materials;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.*;

import java.util.UUID;

/** Set-effect fixtures for the armour sets CoreGameTests does not cover. */
@GameTestHolder("metallurgy")
@PrefixGameTestTemplate(false)
public final class ArmorSetGameTests {
    private static final String[] FORMS={"helmet","chestplate","leggings","boots"};
    private static final EquipmentSlot[] SLOTS={EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET};

    /** A hit of Float.MAX_VALUE, as /kill deals, must not cost a roll per point on an Unbreaking item: best of five under one tick. */
    @GameTest(template="empty",timeoutTicks=200)
    public static void hugeHitOnBlackSteelWeaponIsQuick(GameTestHelper helper) {
        Cow holder=cow(helper,2,2,2);ItemStack probe=unbreaking(helper,"black_steel_sword");
        long start=System.nanoTime();probe.hurtAndBreak(20_000_000,holder,EquipmentSlot.MAINHAND);
        System.out.println("METALLURGY huge hit: the game alone took "+(System.nanoTime()-start)/1_000_000+" ms for 20 million points");
        long best=Long.MAX_VALUE;
        for(int i=0;i<5;i++) {
            holder.setItemSlot(EquipmentSlot.MAINHAND,unbreaking(helper,"black_steel_sword"));
            start=System.nanoTime();float left=WeaponDamage.beforeArmor(holder,holder.damageSources().generic(),Float.MAX_VALUE);
            best=Math.min(best,(System.nanoTime()-start)/1_000_000);
            helper.assertTrue(left>0 && left<Float.MAX_VALUE,"Black steel still takes a part of the hit");
        }
        System.out.println("METALLURGY huge hit: weapon "+best+" ms");
        helper.assertTrue(best<50,"A huge hit on a black steel weapon takes under one tick, took "+best+" ms");
        holder.setItemSlot(EquipmentSlot.MAINHAND,Content.stack("black_steel_sword"));
        WeaponDamage.beforeArmor(holder,holder.damageSources().generic(),Float.MAX_VALUE);
        helper.assertTrue(holder.getMainHandItem().isEmpty(),"A huge hit still breaks a plain black steel sword");
        helper.succeed();
    }

    @GameTest(template="empty",timeoutTicks=200)
    public static void hugeHitOnShadowIronArmorIsQuick(GameTestHelper helper) {
        int blocked=0;long best=Long.MAX_VALUE;
        for(int i=0;i<40;i++) {
            Cow worn=cow(helper,8,2,8);
            for(int s=0;s<4;s++) worn.setItemSlot(SLOTS[s],unbreaking(helper,"shadow_iron_"+FORMS[s]));
            long start=System.nanoTime();boolean stopped=ArmorEffects.incoming(worn,worn.damageSources().generic(),Float.MAX_VALUE);
            long took=(System.nanoTime()-start)/1_000_000;worn.discard();
            if(stopped) { blocked++;best=Math.min(best,took); }
            helper.assertTrue(took<2000,"A huge hit on shadow iron armor held up the server for "+took+" ms");
        }
        System.out.println("METALLURGY huge hit: armor "+best+" ms, "+blocked+"/40 blocked");
        helper.assertTrue(blocked>0,"Shadow iron blocked at least one huge hit");
        helper.assertTrue(best<50,"A huge hit on shadow iron armor takes under one tick, took "+best+" ms");
        helper.succeed();
    }

    private static ItemStack unbreaking(GameTestHelper helper,String item) { ItemStack stack=Content.stack(item);stack.enchant(helper.getLevel().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getOrThrow(net.minecraft.world.item.enchantment.Enchantments.UNBREAKING),3);return stack; }

    @GameTest(template="empty",timeoutTicks=110)
    public static void shadowIronCancelsAndWearsPiece(GameTestHelper helper) {
        Cow one=cow(helper,2,2,2);wear(one,"shadow_iron",1);
        ItemStack helmet=one.getItemBySlot(EquipmentSlot.HEAD);int per=Math.round(4/200F*helmet.getMaxDamage());
        helper.assertTrue(per>0,"Shadow iron helmet takes wear per blocked hit");
        int cancels=0;for(int i=0;i<100;i++) if(ArmorEffects.incoming(one,one.damageSources().generic(),4)) cancels++;
        helper.assertTrue(cancels>0 && cancels<40,"One piece blocks about 10% of hits, got "+cancels+"/100");
        helper.assertTrue(helmet.getDamageValue()==cancels*per,"Each blocked hit wears the piece by amount/200 of its durability");
        Cow four=cow(helper,8,2,8);wear(four,"shadow_iron",4);
        int fourCancels=0;for(int i=0;i<200;i++) if(ArmorEffects.incoming(four,four.damageSources().generic(),1)) fourCancels++;
        helper.assertTrue(fourCancels>=45 && fourCancels<=115,"Four pieces block about 40% of hits, got "+fourCancels+"/200");
        helper.succeed();
    }

    @GameTest(template="empty",timeoutTicks=110)
    public static void blackSteelStacksResistance(GameTestHelper helper) {
        Cow four=cow(helper,2,2,2);wear(four,"black_steel",4);
        Cow one=cow(helper,8,2,8);wear(one,"black_steel",1);
        for(int i=0;i<60;i++) { ArmorEffects.incoming(four,four.damageSources().generic(),1);ArmorEffects.incoming(one,one.damageSources().generic(),1); }
        helper.assertTrue(VersionBridge.amplifier(four,"resistance")==3 && VersionBridge.amplifier(four,"slowness")==3,"Four pieces stack resistance and slowness to IV");
        helper.assertTrue(VersionBridge.amplifier(one,"resistance")==1 && VersionBridge.amplifier(one,"slowness")==1,"One piece caps at resistance and slowness II, as in the original (count > amplifier) (res "+VersionBridge.amplifier(one,"resistance")+" slow "+VersionBridge.amplifier(one,"slowness")+")");
        helper.assertTrue(VersionBridge.duration(four,"resistance")<=200,"Black steel buffs last 200 ticks");
        helper.succeed();
    }

    @GameTest(template="empty",timeoutTicks=110)
    public static void electrumHitWithoutChargeableItems(GameTestHelper helper) {
        Player wearer=player(helper,3,2,3);wear(wearer,"electrum",4);
        helper.assertTrue(!ArmorEffects.incoming(wearer,wearer.damageSources().generic(),6),"Electrum never cancels the hit");
        helper.assertTrue(!ArmorEffects.incoming(wearer,wearer.damageSources().generic(),100),"Lethal-sized hit with no chargeable items is safe");
        helper.succeed();
    }

    @GameTest(template="empty",timeoutTicks=110)
    public static void osmiumKnocksAttackerBack(GameTestHelper helper) {
        Cow one=cow(helper,2,2,2);wear(one,"osmium",1);Zombie a1=zombie(helper,4,2,2);
        Cow four=cow(helper,2,2,8);wear(four,"osmium",4);Zombie a4=zombie(helper,4,2,8);
        Cow none=cow(helper,8,2,5);Zombie a0=zombie(helper,10,2,5);
        ArmorEffects.damaged(one,a1.damageSources().mobAttack(a1));
        ArmorEffects.damaged(four,a4.damageSources().mobAttack(a4));
        ArmorEffects.damaged(none,a0.damageSources().mobAttack(a0));
        helper.assertTrue(a1.getDeltaMovement().x>0,"Osmium pushes the attacker away from the wearer");
        helper.assertTrue(a4.getDeltaMovement().x>a1.getDeltaMovement().x+0.1,"Knockback grows with pieces worn");
        helper.assertTrue(a0.getDeltaMovement().x==0,"No osmium, no knockback");
        helper.succeed();
    }

    @GameTest(template="empty",timeoutTicks=110)
    public static void orichalcumStrengthFromMobsTargetingOwner(GameTestHelper helper) {
        // A fake player is not in the level, so mobs drop it as a target; an added mob owner keeps the targets.
        Zombie owner=zombie(helper,5,2,5);wear(owner,"orichalcum",4);
        Zombie dead=zombie(helper,3,2,5),first=zombie(helper,7,2,5),second=zombie(helper,5,2,8);
        dead.setTarget(owner);first.setTarget(owner);second.setTarget(owner);
        dead.setHealth(0);
        ArmorEffects.death(dead,owner.damageSources().mobAttack(owner));
        helper.assertTrue(VersionBridge.amplifier(owner,"strength")==1 && VersionBridge.duration(owner,"strength")==240,"Two mobs still targeting the owner give strength II for count*60 ticks (amp "+VersionBridge.amplifier(owner,"strength")+" dur "+VersionBridge.duration(owner,"strength")+")");
        VersionBridge.removeBuff(owner,"strength");
        for(int i=1;i<4;i++) owner.setItemSlot(SLOTS[i],ItemStack.EMPTY);
        second.discard();
        ArmorEffects.death(dead,owner.damageSources().mobAttack(owner));
        helper.assertTrue(VersionBridge.amplifier(owner,"strength")==0 && VersionBridge.duration(owner,"strength")==60,"One piece and one attacker give strength I for 60 ticks");
        VersionBridge.removeBuff(owner,"strength");first.discard();
        ArmorEffects.death(dead,owner.damageSources().mobAttack(owner));
        helper.assertTrue(VersionBridge.amplifier(owner,"strength")==-1,"No other attackers, no strength");
        helper.succeed();
    }

    @GameTest(template="empty",timeoutTicks=110)
    public static void eximiteShulkerRetargets(GameTestHelper helper) {
        Shulker shulker=new Shulker(EntityType.SHULKER,helper.getLevel());
        shulker.setPos(helper.absoluteVec(new Vec3(5.5,2,5.5)));shulker.setNoAi(true);helper.getLevel().addFreshEntity(shulker);
        Player four=player(helper,3,2,5),three=player(helper,7,2,5);
        wear(four,"eximite",4);wear(three,"eximite",3);
        helper.assertTrue(ArmorEffects.target(shulker,four)!=four,"Shulkers drop a target wearing full eximite");
        helper.assertTrue(ArmorEffects.target(shulker,three)==three,"Three pieces do not hide the wearer");
        Zombie zombie=zombie(helper,9,2,9);
        helper.assertTrue(ArmorEffects.target(zombie,four)==four,"Only shulkers are affected");
        helper.succeed();
    }

    @GameTest(template="empty",timeoutTicks=110)
    public static void carmotFasterUseAndHaste(GameTestHelper helper) {
        Cow one=cow(helper,2,2,2);wear(one,"carmot",1);
        Cow three=cow(helper,8,2,2);wear(three,"carmot",3);
        Cow four=cow(helper,2,2,8);wear(four,"carmot",4);
        int[] calls=new int[3];ItemStack stick=new ItemStack(Items.STICK);
        for(int d=0;d<40;d++) {
            ArmorEffects.useTick(one,stick,d,x->calls[0]++);
            ArmorEffects.useTick(three,stick,d,x->calls[1]++);
            ArmorEffects.useTick(four,stick,d,x->calls[2]++);
        }
        helper.assertTrue(calls[0]==10 && calls[1]==30 && calls[2]==40,"Carmot speeds up item use by a quarter per piece, got "+calls[0]+"/"+calls[1]+"/"+calls[2]);
        int[] last={0};ArmorEffects.useTick(four,stick,20,x->last[0]=x);
        helper.assertTrue(last[0]==19,"Extra use tick shortens the remaining duration by one");
        four.tickCount=40;three.tickCount=40;
        ArmorEffects.tick(four);ArmorEffects.tick(three);
        helper.assertTrue(VersionBridge.amplifier(four,"haste")==2 && VersionBridge.duration(four,"haste")==100,"Full carmot gives haste III");
        helper.assertTrue(VersionBridge.amplifier(three,"haste")==-1,"Three pieces give no haste");
        helper.succeed();
    }

    @GameTest(template="empty",timeoutTicks=110)
    public static void deepIronWaterBreathingAndSwim(GameTestHelper helper) {
        ServerLevel level=helper.getLevel();
        for(int x:new int[]{3,7}) for(int y=2;y<=3;y++) level.setBlockAndUpdate(helper.absolutePos(new BlockPos(x,y,3)),Blocks.WATER.defaultBlockState());
        Cow two=cow(helper,3,2,3);wear(two,"deep_iron",2);
        Cow one=cow(helper,7,2,3);wear(one,"deep_iron",1);
        helper.runAfterDelay(35,()->{
            helper.assertTrue(two.isInWater() && one.isInWater(),"Fixtures stand in water");
            helper.assertTrue(VersionBridge.amplifier(two,"water_breathing")==0 && VersionBridge.amplifier(one,"water_breathing")==0,"Deep iron gives water breathing in water");
            helper.assertTrue(VersionBridge.amplifier(two,"night_vision")>=0,"Two pieces add night vision");
            helper.assertTrue(VersionBridge.amplifier(one,"night_vision")==-1,"One piece gives no night vision");
            helper.assertTrue(swimBonus(two)==2,"Swim speed rises by one per piece");
            for(int x:new int[]{3,7}) for(int y=2;y<=3;y++) level.setBlockAndUpdate(helper.absolutePos(new BlockPos(x,y,3)),Blocks.AIR.defaultBlockState());
        });
        helper.runAfterDelay(45,()->{
            helper.assertTrue(Double.isNaN(swimBonus(two)),"Swim bonus is removed out of water");
            helper.succeed();
        });
    }

    @GameTest(template="empty",timeoutTicks=110)
    public static void astralSilverEndSky(GameTestHelper helper) {
        ServerLevel end=helper.getLevel().getServer().getLevel(Level.END);
        helper.assertTrue(end!=null,"The End is loaded");end.getChunk(0,0);
        Player one=FakePlayerFactory.get(end,new GameProfile(UUID.randomUUID(),"MetalTest"));one.setPos(0.5,200,0.5);wear(one,"astral_silver",1);
        Player three=FakePlayerFactory.get(end,new GameProfile(UUID.randomUUID(),"MetalTest"));three.setPos(2.5,200,0.5);wear(three,"astral_silver",3);
        one.tickCount=79;ArmorEffects.tick(one);
        helper.assertTrue(VersionBridge.amplifier(one,"night_vision")==-1,"Only every 80 ticks");
        one.tickCount=80;three.tickCount=80;ArmorEffects.tick(one);ArmorEffects.tick(three);
        helper.assertTrue(VersionBridge.amplifier(one,"night_vision")==0 && VersionBridge.duration(one,"night_vision")==300,"Open sky in the End gives night vision");
        helper.assertTrue(VersionBridge.amplifier(one,"speed")==-1,"One piece gives no speed");
        helper.assertTrue(VersionBridge.amplifier(three,"speed")==1 && VersionBridge.duration(three,"speed")==100,"Three pieces give speed II");
        helper.succeed();
    }

    @GameTest(template="empty",timeoutTicks=110)
    public static void oureclaseSprintShock(GameTestHelper helper) {
        Cow four=cow(helper,3,2,3);wear(four,"oureclase",4);Cow hit=cow(helper,5,2,3);
        Cow one=cow(helper,3,2,9);wear(one,"oureclase",1);Cow pushed=cow(helper,5,2,9);
        Cow walker=cow(helper,9,2,3);wear(walker,"oureclase",4);Cow calm=cow(helper,9,2,5);
        four.setSprinting(true);one.setSprinting(true);
        four.tickCount=10;one.tickCount=10;walker.tickCount=10;
        ArmorEffects.tick(four);ArmorEffects.tick(one);ArmorEffects.tick(walker);
        CoreHelpers.close(helper,hit.getHealth(),44,"Four pieces deal 6 damage while sprinting");
        helper.assertTrue(hit.getDeltaMovement().x>0,"Shock pushes nearby mobs away");
        helper.assertTrue(pushed.getDeltaMovement().x>0,"One piece still pushes");
        CoreHelpers.close(helper,calm.getHealth(),50,"No shock without sprinting");
        helper.succeed();
    }

    @GameTest(template="empty",timeoutTicks=110)
    public static void angmallenOreBellScan(GameTestHelper helper) {
        ServerLevel level=helper.getLevel();
        Materials.Definition rich=null;
        for(Materials.Definition material:Materials.ALL) if(material.oreLevel()>3 && Content.BLOCK_MAP.containsKey(material.name()+"_ore")) { rich=material;break; }
        helper.assertTrue(rich!=null,"A high-level metallurgy ore exists");
        level.setBlockAndUpdate(helper.absolutePos(new BlockPos(5,1,3)),Content.BLOCK_MAP.get(rich.name()+"_ore").get().defaultBlockState());
        Player wearer=player(helper,3,2,3);wear(wearer,"angmallen",4);
        for(int i=1;i<=50;i++) { wearer.tickCount=i*20;ArmorEffects.tick(wearer); }
        helper.succeed();
    }

    @GameTest(template="empty",timeoutTicks=110)
    public static void hepatizonVisibility(GameTestHelper helper) {
        Cow wearer=cow(helper,3,2,3);
        for(int n=0;n<=4;n++) {
            for(var slot:SLOTS) wearer.setItemSlot(slot,ItemStack.EMPTY);
            wear(wearer,"hepatizon",n);
            helper.assertTrue(Math.abs(ArmorEffects.visibility(wearer)-(1-n/5D))<1E-9,n+" hepatizon pieces cut visibility by a fifth each");
        }
        helper.succeed();
    }

    @GameTest(template="empty",timeoutTicks=110)
    public static void shadowSteelDarkAndLight(GameTestHelper helper) {
        ServerLevel level=helper.getLevel();
        for(int x=1;x<=3;x++) for(int y=1;y<=4;y++) for(int z=1;z<=3;z++) if(!(x==2 && z==2 && (y==2 || y==3))) level.setBlockAndUpdate(helper.absolutePos(new BlockPos(x,y,z)),Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(helper.absolutePos(new BlockPos(8,2,3)),Blocks.LIGHT.defaultBlockState());
        helper.runAfterDelay(10,()->{
            Player dark=player(helper,2,2,2);wear(dark,"shadow_steel",4);
            helper.assertTrue(!ArmorLifecycle.hurt(dark,dark.damageSources().generic(),2),"First hit in the dark is not cancelled");
            helper.assertTrue(Math.abs(speedBonus(dark)-0.8)<1E-6,"Dark hit gives 20% speed per piece");
            helper.assertTrue(ArmorLifecycle.hurt(dark,dark.damageSources().generic(),2),"Hits are cancelled while shadow armour runs");
            try(State state=VersionBridge.entity(dark)) { state.longValue("shadow_armor_until",level.getGameTime()); }
            ArmorLifecycle.tick(dark);
            helper.assertTrue(Double.isNaN(speedBonus(dark)),"Speed ends with the timer");
            helper.assertTrue(VersionBridge.cooldown(dark,dark.getItemBySlot(EquipmentSlot.HEAD))>0,"Then the set goes on cooldown");
            helper.assertTrue(!ArmorLifecycle.hurt(dark,dark.damageSources().generic(),2) && Double.isNaN(speedBonus(dark)),"No effect during cooldown");

            Player lit=player(helper,8,2,3);wear(lit,"shadow_steel",2);Cow near=cow(helper,9,2,3);
            helper.assertTrue(!ArmorLifecycle.hurt(lit,lit.damageSources().generic(),2),"Lit hit is not cancelled");
            CoreHelpers.close(helper,near.getHealth(),44,"Lit hit burns mobs nearby for 3 per piece");
            helper.assertTrue(VersionBridge.amplifier(near,"blindness")==0,"And blinds them");

            Cow mob=cow(helper,8,2,8);wear(mob,"shadow_steel",2);VersionBridge.buff(mob,"speed",60,0);
            helper.assertTrue(ArmorLifecycle.hurt(mob,mob.damageSources().generic(),2) && VersionBridge.amplifier(mob,"speed")==-1,"A mob wearer spends its speed to dodge one hit");
            helper.succeed();
        });
    }

    @GameTest(template="empty",timeoutTicks=110)
    public static void vulcaniteSixthHitExplodes(GameTestHelper helper) {
        Player wearer=player(helper,3,2,3);wear(wearer,"vulcanite",3);Cow near=cow(helper,5,2,3);
        for(int i=0;i<5;i++) helper.assertTrue(!ArmorLifecycle.hurt(wearer,wearer.damageSources().generic(),1),"Vulcanite never cancels");
        CoreHelpers.close(helper,near.getHealth(),50,"No blast for the first five hits");
        helper.assertTrue(VersionBridge.amplifier(wearer,"fire_resistance")==-1,"No fire resistance before the blast");
        ArmorLifecycle.hurt(wearer,wearer.damageSources().generic(),1);
        helper.assertTrue(near.getHealth()<50,"Sixth hit blasts nearby mobs");
        helper.assertTrue(VersionBridge.amplifier(wearer,"fire_resistance")==0,"Three pieces give fire resistance with the blast");
        try(State state=VersionBridge.entity(wearer)) { helper.assertTrue(state.integer("vulcanite_armor_hits")==0,"Hit count resets"); }
        helper.succeed();
    }

    private static double swimBonus(LivingEntity e) { return bonus(e.getAttribute(net.neoforged.neoforge.common.NeoForgeMod.SWIM_SPEED),"deep_iron_swim"); }
    private static double speedBonus(LivingEntity e) { return bonus(e.getAttribute(Attributes.MOVEMENT_SPEED),"shadow_steel_armor"); }
    private static double bonus(net.minecraft.world.entity.ai.attributes.AttributeInstance a,String key) { var m=a==null?null:a.getModifier(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("metallurgy",key));return m==null?Double.NaN:m.amount(); }
    private static void wear(LivingEntity entity,String metal,int pieces) { for(int i=0;i<pieces;i++) entity.setItemSlot(SLOTS[i],Content.stack(metal+"_"+FORMS[i])); }
    private static Player player(GameTestHelper helper,double x,double y,double z) {
        Player player=FakePlayerFactory.get(helper.getLevel(),new GameProfile(UUID.randomUUID(),"MetalTest"));
        Vec3 pos=helper.absoluteVec(new Vec3(x+0.5,y,z+0.5));player.setPos(pos.x,pos.y,pos.z);return player;
    }
    private static Cow cow(GameTestHelper helper,double x,double y,double z) {
        Cow cow=new Cow(EntityType.COW,helper.getLevel());
        cow.setPos(helper.absoluteVec(new Vec3(x+0.5,y,z+0.5)));
        cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);cow.getAttribute(Attributes.ARMOR).setBaseValue(0);
        cow.setHealth(50);cow.setNoAi(true);cow.setNoGravity(true);helper.getLevel().addFreshEntity(cow);return cow;
    }
    private static Zombie zombie(GameTestHelper helper,double x,double y,double z) {
        Zombie zombie=new Zombie(helper.getLevel());
        zombie.setPos(helper.absoluteVec(new Vec3(x+0.5,y,z+0.5)));
        zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);zombie.getAttribute(Attributes.ARMOR).setBaseValue(0);
        zombie.setHealth(50);zombie.setNoAi(true);zombie.setNoGravity(true);
        zombie.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.CARVED_PUMPKIN));
        helper.getLevel().addFreshEntity(zombie);return zombie;
    }
    private static final class CoreHelpers {
        static void close(GameTestHelper helper,float actual,float expected,String label) { helper.assertTrue(Math.abs(actual-expected)<0.001F,label+" expected"+expected+" actual"+actual); }
    }
    private ArmorSetGameTests() {}
}
