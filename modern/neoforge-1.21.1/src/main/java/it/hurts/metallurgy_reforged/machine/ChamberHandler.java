package it.hurts.metallurgy_reforged.machine;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;

/** Item access for pipes. The top slot takes only what one batch still needs, because the
 * chamber runs on an exact count and an overfilled slot would never start. */
public final class ChamberHandler extends SidedInvWrapper {
    private final ChamberEntity chamber;
    private final Direction face;
    public ChamberHandler(ChamberEntity chamber,Direction face) { super(chamber,face);this.chamber=chamber;this.face=face; }
    @Override public ItemStack insertItem(int slot,ItemStack stack,boolean simulate) {
        if(face!=Direction.UP || stack.isEmpty()) return super.insertItem(slot,stack,simulate);
        int room=chamber.batch(stack)-chamber.getItem(0).getCount();
        if(room<=0) return stack;
        if(room>=stack.getCount()) return super.insertItem(slot,stack,simulate);
        ItemStack rest=super.insertItem(slot,stack.copyWithCount(room),simulate);
        return stack.copyWithCount(stack.getCount()-room+rest.getCount());
    }
}
