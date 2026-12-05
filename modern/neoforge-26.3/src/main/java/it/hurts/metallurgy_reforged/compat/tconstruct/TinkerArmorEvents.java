package it.hurts.metallurgy_reforged.compat.tconstruct;

import it.hurts.metallurgy_reforged.config.GeneralConfig;
import it.hurts.metallurgy_reforged.effect.VersionBridge;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import slimeknights.tconstruct.common.TinkerTags;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import java.util.*;

/** Source ConArmory powers on Tinkers' native plating/maille armor. */
public final class TinkerArmorEvents {
    private static final List<EquipmentSlot> ARMOR=List.of(EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET);
    private static final Set<Player> EYES=Collections.newSetFromMap(Collections.synchronizedMap(new WeakHashMap<>()));
    public static int count(LivingEntity player,String name) {
        if(!GeneralConfig.tiCIntegration || !GeneralConfig.conarmIntegration) return 0;
        int count=0;var id=new ModifierId("metallurgy","armor_"+name);
        for(var slot:ARMOR) {
            var stack=player.getItemBySlot(slot);
            if(!stack.isEmpty() && stack.is(TinkerTags.Items.MODIFIABLE)) {var tool=ToolStack.from(stack);if(!tool.isBroken() && tool.getModifierLevel(id)>0) count++;}
        }
        return count;
    }
    public static boolean locked(Player player) {return player.isAlive() && !player.getAbilities().instabuild && player.isInWater() && count(player,"deeply")>0;}
    public static void tick(PlayerTickEvent.Post event) {
        var player=event.getEntity();
        boolean deeply=locked(player);
        if(deeply) {
            if(!player.onGround()) player.setDeltaMovement(player.getDeltaMovement().multiply(.5,1,.5));
            player.setDeltaMovement(player.getDeltaMovement().with(net.minecraft.core.Direction.Axis.Y,-.6));
        }
        if(player.level().isClientSide()) return;
        // The old mod set step height to a full block; the attribute default is 0.6.
        if(deeply) {VersionBridge.attribute(player,"step_height","tinker_deeply_step",.4,0);buff(player,"water_breathing",230,3);buff(player,"night_vision",230,1);VersionBridge.attribute(player,"swim_speed","tinker_deeply",7,0);VersionBridge.velocity(player);}
        else {VersionBridge.removeAttribute(player,"step_height","tinker_deeply_step");VersionBridge.removeAttribute(player,"swim_speed","tinker_deeply");}
        if(!player.isAlive()) return;
        // Both old Strongly instances subscribed globally and accepted either
        // material: the effective legacy result is StrengthII for both.
        if(count(player,"strongly")>0) buff(player,"strength",40,1);
        if(count(player,"jump_master")>0) buff(player,"jump_boost",40,1);
        if(count(player,"resistance")>0) buff(player,"resistance",100,1);
        if(count(player,"volcano")>0) player.clearFire();
        if(count(player,"prometheum")>0) VersionBridge.removeBuff(player,"poison");
        if(count(player,"blindness")>0) VersionBridge.removeBuff(player,"blindness");
        boolean eyes=count(player,"cat_eyes")>0;
        if(eyes) {buff(player,"night_vision",220,0);EYES.add(player);}
        else if(EYES.remove(player) && !deeply && VersionBridge.amplifier(player,"night_vision")==0 && VersionBridge.duration(player,"night_vision")<=220) VersionBridge.removeBuff(player,"night_vision");
        if(count(player,"foodly")>0 && player.tickCount%20==0 && player.canEat(false) && (player.experienceLevel>0 || player.experienceProgress*player.getXpNeededForNextLevel()>=4)) {
            player.giveExperiencePoints(-4);player.getFoodData().eat(1,.5F);
            VersionBridge.privateSound(player,player.position(),"entity.generic.eat",.3F,1.5F);
        }
    }
    private static void buff(Player player,String effect,int ticks,int amplifier) {VersionBridge.buff(player,effect,ticks,amplifier,false,false);}
    public static void using(LivingEntityUseItemEvent.Tick event) {
        if(!(event.getEntity() instanceof Player player)) return;int count=count(player,"quickly");
        if(count>0 && (event.getDuration()+1)%4<count) {VersionBridge.useTick(player,event.getItem(),event.getDuration());event.setDuration(event.getDuration()-1);}
    }
    private TinkerArmorEvents() {}
}
