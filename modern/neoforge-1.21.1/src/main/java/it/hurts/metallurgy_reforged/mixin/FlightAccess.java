package it.hurts.metallurgy_reforged.mixin;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
/** Lets a hovering set reset the server's flying check. */
@Mixin(ServerGamePacketListenerImpl.class)
public interface FlightAccess {
    @Accessor("aboveGroundTickCount") void metallurgy$aboveGround(int ticks);
}
