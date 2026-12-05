package it.hurts.metallurgy_reforged.compat.tconstruct;

import it.hurts.metallurgy_reforged.config.GeneralConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import slimeknights.tconstruct.common.TinkerTags;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.modifiers.modules.ModifierModule;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

/** Loaded only after NeoForge confirms Tinkers' Construct (mod id tconstruct) is installed. */
public final class TinkerIntegration {
    private static final ResourceLocation UNDERWATER=ResourceLocation.fromNamespaceAndPath("metallurgy","tinker_opistognathus");
    private static final ModifierId OPISTOGNATHUS=new ModifierId("metallurgy","opistognathus");
    public static void register(IEventBus bus) {
        bus.addListener(TinkerIntegration::setup);NeoForge.EVENT_BUS.addListener(TinkerIntegration::tick);
        NeoForge.EVENT_BUS.addListener(TinkerArmorEvents::tick);NeoForge.EVENT_BUS.addListener(TinkerArmorEvents::using);
        it.hurts.metallurgy_reforged.compat.OptionalArmorGuard.register(TinkerArmorEvents::locked);
    }
    private static void setup(FMLCommonSetupEvent event) {event.enqueueWork(()->{
        ModifierModule.LOADER.register(ResourceLocation.fromNamespaceAndPath("metallurgy","legacy_trait"),LegacyTraitModule.LOADER);
        slimeknights.tconstruct.common.recipe.RecipeCacheInvalidator.addReloadListener(client->{if(!client) LegacyTraitModule.clearRecipes();});
    });}
    private static void tick(PlayerTickEvent.Post event) {
        var player=event.getEntity();if(player.level().isClientSide) return;
        var attribute=player.getAttribute(Attributes.ATTACK_SPEED);if(attribute==null) return;
        var stack=player.getMainHandItem();boolean active=false;
        if(GeneralConfig.tiCIntegration && player.isAlive() && player.isUnderWater() && stack.is(TinkerTags.Items.MODIFIABLE)) {
            var tool=ToolStack.from(stack);active=!tool.isBroken() && tool.getModifierLevel(OPISTOGNATHUS)>0;
        }
        if(active && attribute.getModifier(UNDERWATER)==null) attribute.addTransientModifier(new AttributeModifier(UNDERWATER,2.7,AttributeModifier.Operation.ADD_VALUE));
        else if(!active && attribute.getModifier(UNDERWATER)!=null) attribute.removeModifier(UNDERWATER);
    }
    private TinkerIntegration() {}
}
