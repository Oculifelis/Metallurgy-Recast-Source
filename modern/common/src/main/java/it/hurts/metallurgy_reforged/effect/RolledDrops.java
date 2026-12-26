package it.hurts.metallurgy_reforged.effect;
import net.minecraft.world.entity.item.ItemEntity;
import java.util.Set;

/** Mixed into every living entity. Tells what its loot table dropped apart from what it wore or carried. */
public interface RolledDrops {
    /** The items the loot table gave at this death, by identity. Reading them clears the record. */
    Set<ItemEntity> metallurgy$takeRolledDrops();
}
