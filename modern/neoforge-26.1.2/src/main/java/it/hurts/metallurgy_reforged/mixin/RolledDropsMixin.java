package it.hurts.metallurgy_reforged.mixin;
import it.hurts.metallurgy_reforged.effect.RolledDrops;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.*;
@Mixin(LivingEntity.class)
public abstract class RolledDropsMixin implements RolledDrops {
    @Unique private Set<ItemEntity> metallurgy$before,metallurgy$rolled;
    @Unique private Set<ItemEntity> metallurgy$captured() {
        Set<ItemEntity> found=Collections.newSetFromMap(new IdentityHashMap<>());
        Collection<ItemEntity> drops=((LivingEntity)(Object)this).captureDrops();
        if(drops!=null) found.addAll(drops);
        return found;
    }
    @Inject(method="dropFromLootTable(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;Z)V",at=@At("HEAD"))
    private void metallurgy$beforeLoot(CallbackInfo callback) {
        metallurgy$before=metallurgy$captured();
        // Forget an earlier death, keep what this one already gave.
        if(metallurgy$rolled!=null) metallurgy$rolled.retainAll(metallurgy$before);
    }
    @Inject(method="dropFromLootTable(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;Z)V",at=@At("RETURN"))
    private void metallurgy$afterLoot(CallbackInfo callback) {
        Set<ItemEntity> added=metallurgy$captured();
        if(metallurgy$before!=null) added.removeAll(metallurgy$before);
        metallurgy$before=null;
        if(metallurgy$rolled==null) metallurgy$rolled=added;else metallurgy$rolled.addAll(added);
    }
    @Override public Set<ItemEntity> metallurgy$takeRolledDrops() {
        // Kept until the next death: metal weapons, wand caps and tool traits all read the same drops.
        return metallurgy$rolled==null?Set.of():metallurgy$rolled;
    }
}
