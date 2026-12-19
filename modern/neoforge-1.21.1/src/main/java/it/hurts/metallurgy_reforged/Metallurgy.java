package it.hurts.metallurgy_reforged;
import it.hurts.metallurgy_reforged.content.Content;
import it.hurts.metallurgy_reforged.effect.EffectEvents;
import net.neoforged.fml.common.Mod;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
@Mod("metallurgy")
public final class Metallurgy {
    public Metallurgy(IEventBus bus) {
        it.hurts.metallurgy_reforged.config.ConfigBootstrap.initialize();
        if(net.neoforged.fml.ModList.get().isLoaded("patchouli")) it.hurts.metallurgy_reforged.compat.HandbookFlags.apply();
        it.hurts.metallurgy_reforged.config.ContentCondition.register(bus);
        it.hurts.metallurgy_reforged.config.IntegrationCondition.register(bus);
        it.hurts.metallurgy_reforged.recipe.ProcessingRegistration.register(bus);
        it.hurts.metallurgy_reforged.world.WorldRegistration.register(bus);
        it.hurts.metallurgy_reforged.advancement.Advancements.register(bus);
        it.hurts.metallurgy_reforged.compat.OptionalPacks.register(bus);
        Content.register(bus);
        if(net.neoforged.fml.ModList.get().isLoaded("tconstruct") && it.hurts.metallurgy_reforged.config.GeneralConfig.tiCIntegration) it.hurts.metallurgy_reforged.compat.tconstruct.TinkerIntegration.register(bus);
        if(net.neoforged.fml.ModList.get().isLoaded("thaumaturge") && it.hurts.metallurgy_reforged.config.GeneralConfig.thaumaturgeIntegration) it.hurts.metallurgy_reforged.compat.thaumaturge.ThaumaturgeCompat.register(bus);
        if(net.neoforged.fml.ModList.get().isLoaded(it.hurts.metallurgy_reforged.compat.spartan.SpartanIntegration.SPARTAN) && it.hurts.metallurgy_reforged.config.GeneralConfig.spartanWeaponryIntegration) it.hurts.metallurgy_reforged.compat.spartan.SpartanIntegration.register(bus);
        if(net.neoforged.fml.ModList.get().isLoaded("throwing_disc") && it.hurts.metallurgy_reforged.config.GeneralConfig.throwingDiscIntegration) it.hurts.metallurgy_reforged.compat.disc.DiscIntegration.register(bus);
        NeoForge.EVENT_BUS.register(EffectEvents.class);
        NeoForge.EVENT_BUS.register(it.hurts.metallurgy_reforged.gadget.BlockGadgetEvents.class);
        NeoForge.EVENT_BUS.register(it.hurts.metallurgy_reforged.config.GeneralEvents.class);
        NeoForge.EVENT_BUS.register(it.hurts.metallurgy_reforged.world.RetrogenEvents.class);
        NeoForge.EVENT_BUS.register(it.hurts.metallurgy_reforged.advancement.AdvancementEvents.class);
        NeoForge.EVENT_BUS.register(it.hurts.metallurgy_reforged.effect.ItemAttributes.class);
        bus.addListener(this::capabilities);
        bus.addListener(it.hurts.metallurgy_reforged.network.ArmorNetwork::register);
        bus.addListener(it.hurts.metallurgy_reforged.network.VisualNetwork::register);
    }
    private void capabilities(RegisterCapabilitiesEvent event) {
        it.hurts.metallurgy_reforged.compat.ExternalHeat.register(event);
        if(Content.CHEST_ENTITY!=null) event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,Content.CHEST_ENTITY.get(),(chest,side)->new InvWrapper(chest));
        if(Content.MACHINE_ENTITY!=null) event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,Content.MACHINE_ENTITY.get(),(machine,side)->side==null?new InvWrapper(machine):new net.neoforged.neoforge.items.wrapper.SidedInvWrapper(machine,side));
        if(Content.CHAMBER_ENTITY!=null) event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,Content.CHAMBER_ENTITY.get(),(machine,side)->side==null?new InvWrapper(machine):new net.neoforged.neoforge.items.wrapper.SidedInvWrapper(machine,side));
    }
}
