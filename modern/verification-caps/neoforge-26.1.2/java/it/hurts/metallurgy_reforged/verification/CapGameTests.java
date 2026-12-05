package it.hurts.metallurgy_reforged.verification;

import com.leclowndu93150.thaumaturge.api.spell.CastStyle;
import com.leclowndu93150.thaumaturge.api.spell.Spell;
import com.leclowndu93150.thaumaturge.api.spell.event.SpellCastEvent;
import com.leclowndu93150.thaumaturge.api.wands.WandCap;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.leclowndu93150.thaumaturge.content.wands.WandParts;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.Map;
import java.util.UUID;

/** Runtime check of the data-driven wand cap effects against the real Thaumaturge registries and cast event. */
@EventBusSubscriber(modid = "metallurgy")
public final class CapGameTests {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, helper ->
                helper.register(Identifier.fromNamespaceAndPath("metallurgy", "capeffects"), CapGameTests::capEffects));
    }

    record Cast(boolean canceled, float power, float vis) { }

    public static void capEffects(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        try {
            Class<?> fx = Class.forName("it.hurts.metallurgy_reforged.compat.thaumaturge.CapEffects");
            java.lang.reflect.Field f = fx.getDeclaredField("specs");
            f.setAccessible(true);
            Map<?, ?> specs = (Map<?, ?>) f.get(null);
            long ours = specs.keySet().stream().filter(k -> k.toString().startsWith("metallurgy:")).count();
            helper.assertTrue(ours == 45, "45 Metallurgy cap effect files load, got " + ours + " of " + specs.size());
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }

        Spell instant = Spell.empty().withStyle(CastStyle.INSTANT);
        Spell charged = Spell.empty().withStyle(CastStyle.CHARGED);

        Cast iron = post(player(level, "thaumaturge:iron"), instant);
        helper.assertTrue(!iron.canceled && near(iron.vis, 10) && near(iron.power, 1), "A cap with no effects file changes nothing: " + iron);

        Cast tartarite = post(player(level, "metallurgy:tartarite"), instant);
        helper.assertTrue(near(tartarite.vis, 7), "Tartarite cost x0.7: " + tartarite);
        Cast deep = post(player(level, "metallurgy:deep_iron"), instant);
        helper.assertTrue(near(deep.power, 2), "Deep iron power x2: " + deep);
        Cast vy = post(player(level, "metallurgy:vyroxeres"), instant);
        helper.assertTrue(near(vy.power, 0.3333F), "Vyroxeres power x0.3333: " + vy);

        helper.assertTrue(post(player(level, "metallurgy:ignatius"), instant).canceled, "Ignatius refuses a spell with no ignis");
        helper.assertTrue(post(player(level, "metallurgy:rubracium"), instant).canceled, "Rubracium refuses instant casts");
        Cast rub = post(player(level, "metallurgy:rubracium"), charged);
        helper.assertTrue(!rub.canceled && near(rub.power, 1.4F), "Rubracium charged cast power x1.4: " + rub);

        Cast mithril = post(player(level, "metallurgy:mithril"), instant);
        helper.assertTrue(near(mithril.vis, 8.5F), "Mithril with no armour x0.85: " + mithril);
        Player armored = player(level, "metallurgy:mithril");
        armored.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        helper.assertTrue(near(post(armored, instant).vis, 10), "Mithril with armour pays full price");

        Player bronze = player(level, "metallurgy:bronze");
        for (int i = 1; i < 20; i++) helper.assertTrue(near(post(bronze, instant).vis, 10), "Bronze cast " + i + " pays");
        helper.assertTrue(near(post(bronze, instant).vis, 0), "Bronze 20th cast is free");

        Player lutetium = player(level, "metallurgy:lutetium");
        lutetium.setShiftKeyDown(true);
        helper.assertTrue(post(lutetium, instant).canceled, "Lutetium sneak cast 1 is stored");
        helper.assertTrue(post(lutetium, instant).canceled, "Lutetium sneak cast 2 is stored");
        lutetium.setShiftKeyDown(false);
        Cast release = post(lutetium, instant);
        helper.assertTrue(!release.canceled && near(release.vis, 30), "Lutetium release pays for the 2 stored casts: " + release);

        Player kal = player(level, "metallurgy:kalendrite");
        post(kal, instant);
        helper.assertTrue(kal.hasEffect(MobEffects.REGENERATION), "Kalendrite gives the caster regeneration");

        Player prom = player(level, "metallurgy:prometheum");
        ItemStack helmet = new ItemStack(Items.IRON_HELMET);
        helmet.setDamageValue(5);
        prom.setItemSlot(EquipmentSlot.HEAD, helmet);
        post(prom, instant);
        helper.assertTrue(prom.getItemBySlot(EquipmentSlot.HEAD).getDamageValue() == 4, "Prometheum repairs worn armour by 1");

        Cast quick = post(player(level, "metallurgy:quicksilver"), instant);
        helper.assertTrue(quick.vis >= 5.99F && quick.vis <= 13.01F, "Quicksilver cost stays in 0.6..1.3: " + quick);

        helper.succeed();
    }

    private static boolean near(float a, float b) {
        return Math.abs(a - b) < 0.01F;
    }

    @SuppressWarnings("unchecked")
    private static Player player(ServerLevel level, String cap) {
        Registry<WandCap> caps = (Registry<WandCap>) BuiltInRegistries.REGISTRY.getValue(WandCap.REGISTRY_KEY.identifier());
        WandCap wandCap = caps.getValue(Identifier.parse(cap));
        if (wandCap == null) throw new IllegalStateException("No wand cap " + cap);
        ItemStack wand = ItemWand.create(BuiltInRegistries.ITEM.getValue(Identifier.parse("thaumaturge:wand")), wandCap, WandParts.starter().rod(), false);
        Player player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "CapTest"));
        player.setItemSlot(EquipmentSlot.MAINHAND, wand);
        return player;
    }

    private static Cast post(Player player, Spell spell) {
        SpellCastEvent.Pre event = new SpellCastEvent.Pre(player, ItemStack.EMPTY, spell, 1.0F, 10.0F);
        NeoForge.EVENT_BUS.post(event);
        return new Cast(event.isCanceled(), event.power(), event.visCost());
    }
}
