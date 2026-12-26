package it.hurts.metallurgy_reforged.effect;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import java.util.*;

/** Original weapon loot probabilities, including Midasium's zero-looting
 * NaN quirk (+2 at level0, +1 at positive levels), kept explicit. */
public final class WeaponLoot {
    public static void apply(LivingEntity victim,DamageSource source,Collection<ItemEntity> drops) {
        if(!(victim.level() instanceof ServerLevel level)) return;
        // Player death drops are the player's own inventory, never bonus loot.
        if(victim instanceof net.minecraft.world.entity.player.Player) return;
        // Only what the loot table rolled is bonus loot. Worn gear and carried items, such as a donkey's chest, stay as they are.
        Set<ItemEntity> rolled=((RolledDrops)victim).metallurgy$takeRolledDrops();
        List<ItemEntity> loot=new ArrayList<>();
        for(ItemEntity drop:drops) if(rolled.contains(drop)) loot.add(drop);
        LivingEntity direct=source.getDirectEntity() instanceof LivingEntity living?living:null;
        LivingEntity owner=source.getEntity() instanceof LivingEntity living?living:null;
        if(owner!=null && EquipmentEffects.weapon(owner).equals("eximite") && level.dimension()==Level.END) {
            for(ItemEntity drop:loot) grow(level,drop,victim.getRandom().nextInt(3),drops);
        }
        if(direct==null) return;
        int looting=VersionBridge.looting(direct);
        String metal=EquipmentEffects.weapon(direct);
        if(metal.equals("ignatius") && Math.random()<(looting+1)/4F) {
            for(ItemEntity drop:loot) {
                ItemStack input=drop.getItem(),result=VersionBridge.smelt(level,input);
                if(!result.isEmpty()) { result.setCount(input.getCount());drop.setItem(result); }
            }
            it.hurts.metallurgy_reforged.visual.EffectParticles.block(level,victim.blockPosition(),metal,15,2,true,3,new net.minecraft.world.phys.Vec3(0,.04,0),new net.minecraft.world.phys.Vec3(.03125,0,.03125));
        } else if(metal.equals("midasium") && Math.random()<=(looting+1)*0.3F) {
            for(ItemEntity drop:loot) {
                if(Math.random()<=0.03+looting*0.05) drop.setItem(new ItemStack(Items.GOLD_INGOT,drop.getItem().getCount()));
                else grow(level,drop,looting==0?2:1,drops);
            }
            it.hurts.metallurgy_reforged.visual.EffectParticles.block(level,victim.blockPosition(),metal,loot.size(),1,true,5,net.minecraft.world.phys.Vec3.ZERO,new net.minecraft.world.phys.Vec3(.05,.05,.05));
        }
    }
    /** Adds bonus items in legal stacks. A totem or saddle does not stack, so its extras drop beside it. */
    private static void grow(ServerLevel level,ItemEntity drop,int extra,Collection<ItemEntity> drops) {
        ItemStack stack=drop.getItem();if(stack.isEmpty() || extra<=0) return;
        int max=Math.max(1,stack.getMaxStackSize()),total=stack.getCount()+extra,kept=Math.max(stack.getCount(),Math.min(total,max));
        for(int left=total-kept;left>0;left-=max) {
            ItemEntity more=new ItemEntity(level,drop.getX(),drop.getY(),drop.getZ(),stack.copyWithCount(Math.min(left,max)));
            more.setDefaultPickUpDelay();drops.add(more);
        }
        stack.setCount(kept);
    }
    private WeaponLoot() {}
}
