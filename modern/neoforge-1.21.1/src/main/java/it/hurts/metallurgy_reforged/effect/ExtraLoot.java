package it.hurts.metallurgy_reforged.effect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import java.util.*;
import java.util.function.IntSupplier;

/** Extra mob drops from wand caps. Needs no other mod, so it can be tested alone. */
public final class ExtraLoot {
    /** Adds items to every stackable loot table drop. The caller rolls how many. */
    public static void grow(LivingEntity victim,Collection<ItemEntity> drops,IntSupplier extra) {
        for(ItemEntity drop:loot(victim,drops)) {
            ItemStack stack=drop.getItem();
            if(stack.getMaxStackSize()>1) { stack.grow(extra.getAsInt());drop.setItem(stack); }
        }
    }
    /** Only what the loot table rolled. Cargo, saddles, worn or picked up gear and a player's items stay as they are. */
    private static List<ItemEntity> loot(LivingEntity victim,Collection<ItemEntity> drops) {
        if(victim instanceof Player) return List.of();
        Set<ItemEntity> rolled=((RolledDrops)victim).metallurgy$takeRolledDrops();
        List<ItemEntity> loot=new ArrayList<>();
        for(ItemEntity drop:drops) if(rolled.contains(drop)) loot.add(drop);
        return loot;
    }
    private ExtraLoot() {}
}
