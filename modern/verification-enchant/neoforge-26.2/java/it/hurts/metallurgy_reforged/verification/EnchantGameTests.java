package it.hurts.metallurgy_reforged.verification;

import com.mojang.authlib.GameProfile;
import it.hurts.metallurgy_reforged.content.Content;
import it.hurts.metallurgy_reforged.effect.*;
import it.hurts.metallurgy_reforged.material.Materials;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.*;
import java.util.function.Function;

/** Enchantment support of every Metallurgy tool, weapon, armor piece and shield, checked against the matching iron item. */
@EventBusSubscriber(modid = "metallurgy_checks")
public final class EnchantGameTests {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, helper -> {
            helper.register(Identifier.fromNamespaceAndPath("metallurgy", "enchantsupport"), EnchantGameTests::enchantSupport);
            helper.register(Identifier.fromNamespaceAndPath("metallurgy", "enchanteffects"), EnchantGameTests::enchantEffects);
        });
    }

    static final Map<String, Item> IRON = new LinkedHashMap<>();
    static {
        IRON.put("sword", Items.IRON_SWORD); IRON.put("axe", Items.IRON_AXE); IRON.put("pickaxe", Items.IRON_PICKAXE);
        IRON.put("shovel", Items.IRON_SHOVEL); IRON.put("hoe", Items.IRON_HOE); IRON.put("helmet", Items.IRON_HELMET);
        IRON.put("chestplate", Items.IRON_CHESTPLATE); IRON.put("leggings", Items.IRON_LEGGINGS); IRON.put("boots", Items.IRON_BOOTS);
        IRON.put("shield", Items.SHIELD);
    }
    static final List<String> SHIELDS = List.of("lemurite_shield", "zinc_buckler", "vulcanite_buckler", "ceruclase_shield", "orichalcum_buckler");

    static void log(String line) { System.out.println("ENCHANTCHECK " + line); }

    /** group -> metallurgy item ids */
    static Map<String, List<String>> groups() {
        Map<String, List<String>> out = new LinkedHashMap<>();
        for (String g : IRON.keySet()) out.put(g, new ArrayList<>());
        for (String id : Content.ITEM_MAP.keySet()) {
            int cut = id.lastIndexOf('_');
            if (cut < 0) continue;
            String metal = id.substring(0, cut), form = id.substring(cut + 1);
            if (!Materials.BY_NAME.containsKey(metal) || !out.containsKey(form) || form.equals("shield")) continue;
            out.get(form).add(id);
        }
        for (String id : SHIELDS) if (Content.ITEM_MAP.containsKey(id)) out.get("shield").add(id);
        return out;
    }

    static Holder<Enchantment> ench(ServerLevel level, ResourceKey<Enchantment> key) {
        return level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }

    static ItemStack book(Holder<Enchantment> e, int lvl) {
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        EnchantmentHelper.updateEnchantments(book, m -> m.set(e, lvl));
        return book;
    }

    static Player player(ServerLevel level) { return FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "MetalTest")); }

    public static void enchantSupport(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var registry = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        List<Holder<Enchantment>> all = new ArrayList<>(registry.listElements().toList());
        List<Holder<Enchantment>> table = registry.get(EnchantmentTags.IN_ENCHANTING_TABLE).map(s -> s.stream().toList()).orElse(List.of());
        List<String> fails = new ArrayList<>();
        Map<String, ResourceKey<Enchantment>> anvilBook = Map.of("sword", Enchantments.SHARPNESS, "axe", Enchantments.EFFICIENCY,
                "pickaxe", Enchantments.EFFICIENCY, "shovel", Enchantments.EFFICIENCY, "hoe", Enchantments.EFFICIENCY,
                "helmet", Enchantments.PROTECTION, "chestplate", Enchantments.PROTECTION, "leggings", Enchantments.PROTECTION,
                "boots", Enchantments.FEATHER_FALLING, "shield", Enchantments.UNBREAKING);
        Player survivor = player(level);
        RandomSource random = RandomSource.create(42);
        for (var group : groups().entrySet()) {
            String form = group.getKey();
            ItemStack iron = new ItemStack(IRON.get(form));
            int missing = 0, extra = 0, primaryMissing = 0, anvilFail = 0, tableFail = 0, items = group.getValue().size();
            Set<String> example = new TreeSet<>();
            for (String id : group.getValue()) {
                ItemStack ours = Content.stack(id);
                for (Holder<Enchantment> e : all) {
                    boolean a = ours.supportsEnchantment(e), b = iron.supportsEnchantment(e);
                    if (b && !a) { missing++; if (example.size() < 6) example.add(id + " lacks " + e.getRegisteredName()); }
                    if (a && !b) extra++;
                    if (iron.isPrimaryItemFor(e) && !ours.isPrimaryItemFor(e)) primaryMissing++;
                }
                // Survival anvil with an enchanted book.
                AnvilMenu menu = new AnvilMenu(0, survivor.getInventory());
                Holder<Enchantment> e = ench(level, anvilBook.get(form));
                int lvl = form.equals("sword") || form.equals("axe") || form.equals("pickaxe") || form.equals("shovel") || form.equals("hoe") ? 5 : form.equals("shield") ? 3 : 4;
                menu.getSlot(0).set(ours.copy());
                menu.getSlot(1).set(book(e, lvl));
                menu.createResult();
                ItemStack result = menu.getSlot(2).getItem();
                if (result.isEmpty() || EnchantmentHelper.getItemEnchantmentLevel(e, result) != lvl) { anvilFail++; if (example.size() < 8) example.add(id + " anvil refuses " + e.getRegisteredName()); }
                // Enchanting table at level 30 (shields are anvil-only in vanilla as well).
                if (!form.equals("shield") && EnchantmentHelper.selectEnchantment(random, ours.copy(), 30, table.stream()).isEmpty()) tableFail++;
            }
            log("group=" + form + " items=" + items + " missingSupport=" + missing + " extraSupport=" + extra + " missingPrimary=" + primaryMissing
                    + " anvilRefused=" + anvilFail + " tableEmpty=" + tableFail + (example.isEmpty() ? "" : " e.g. " + example));
            if (items == 0) fails.add(form + ": no items found");
            if (missing + primaryMissing + anvilFail + tableFail > 0)
                fails.add(form + "(" + missing + " support, " + primaryMissing + " primary, " + anvilFail + " anvil, " + tableFail + " table)");
        }
        log("support " + (fails.isEmpty() ? "PASS" : "FAIL " + fails));
        helper.assertTrue(fails.isEmpty(), "Metallurgy gear accepts the same enchantments as iron gear: " + fails);
        helper.succeed();
    }

    static Zombie target(ServerLevel level, GameTestHelper helper) {
        Zombie z = new Zombie(level);
        z.setPos(net.minecraft.world.phys.Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 2, 2))));
        z.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        z.setHealth(1000);
        z.getAttribute(Attributes.ARMOR).setBaseValue(0);
        return z;
    }

    // Undead ignore poison, so the vyroxeres hit lands on a pig.
    static LivingEntity pig(ServerLevel level, GameTestHelper helper) {
        LivingEntity p = (LivingEntity) net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(net.minecraft.resources.Identifier.withDefaultNamespace("pig")).create(level, EntitySpawnReason.MOB_SUMMONED);
        p.setPos(net.minecraft.world.phys.Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 2, 2))));
        p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        p.setHealth(1000);
        return p;
    }

    static ItemStack weapon(String metal, String form) {
        if (metal.startsWith("tartarite+")) {
            ItemStack s = Content.stack("tartarite_" + form);
            try (State state = VersionBridge.stack(s)) { state.string("paragon", metal.substring(10)); }
            return s;
        }
        return Content.stack(metal + "_" + form);
    }

    public static void enchantEffects(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Holder<Enchantment> sharp = ench(level, Enchantments.SHARPNESS), eff = ench(level, Enchantments.EFFICIENCY),
                prot = ench(level, Enchantments.PROTECTION), unb = ench(level, Enchantments.UNBREAKING);
        List<String> fails = new ArrayList<>();

        // Sharpness on a mob attack, and the weapon ability still firing with it.
        for (String metal : List.of("copper", "bronze", "steel", "oureclase", "vyroxeres", "krik", "mithril", "tartarite+vyroxeres", "damascus_steel", "adamantine", "haderoth", "platinum")) {
            float[] loss = new float[2];
            LivingEntity[] hit = new LivingEntity[2];
            boolean poisonMetal = metal.endsWith("vyroxeres");
            for (int i = 0; i < 2; i++) {
                ItemStack sword = weapon(metal, "sword");
                if (i == 1) sword.enchant(sharp, 5);
                Zombie attacker = new Zombie(level);
                attacker.setPos(net.minecraft.world.phys.Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 2, 1))));
                attacker.setItemSlot(EquipmentSlot.MAINHAND, sword);
                LivingEntity t = poisonMetal ? pig(level, helper) : target(level, helper);
                attacker.doHurtTarget(level, t);
                loss[i] = 1000 - t.getHealth();
                hit[i] = t;
            }
            String ability = "";
            boolean abilityOk = true;
            switch (metal) {
                case "vyroxeres", "tartarite+vyroxeres" -> { abilityOk = hit[0].hasEffect(MobEffects.POISON) && hit[1].hasEffect(MobEffects.POISON); ability = " poison plain=" + hit[0].hasEffect(MobEffects.POISON) + " enchanted=" + hit[1].hasEffect(MobEffects.POISON); }
                case "krik" -> { abilityOk = hit[1].hasEffect(MobEffects.LEVITATION); ability = " levitation=" + abilityOk; }
                case "platinum" -> { abilityOk = hit[1].getRemainingFireTicks() > 0; ability = " undeadBurn=" + abilityOk; }
                default -> { }
            }
            boolean sharpOk = loss[1] >= loss[0] + 2.9F;
            log("sharpness " + metal + "_sword plain=" + loss[0] + " sharpnessV=" + loss[1] + ability);
            if (!sharpOk) fails.add(metal + " sharpness " + loss[0] + "->" + loss[1]);
            if (!abilityOk) fails.add(metal + " ability lost with enchant");
        }
        // Mithril arcane boost reads the enchantment count.
        ItemStack mithril = Content.stack("mithril_sword");
        mithril.enchant(sharp, 5);
        mithril.enchant(unb, 3);
        boolean arcane = EquipmentStats.modifiers(mithril).stream().anyMatch(e -> e.id().equals("mithril_attack") && e.amount() == 5);
        Player holder = player(level);
        holder.setItemInHand(InteractionHand.MAIN_HAND, mithril);
        AllEquipmentEffects.equipped(holder, EquipmentSlot.MAINHAND, mithril);
        int boost;
        try (State state = VersionBridge.stack(mithril)) { boost = state.integer("arcane_boost"); }
        log("mithril arcane attack bonus=" + arcane + " arcane_boost=" + boost);
        if (!arcane || boost != 2) fails.add("mithril arcane boost " + arcane + "/" + boost);
        // Damascus experience bonus with an enchanted sword.
        Player knight = player(level);
        ItemStack damascus = Content.stack("damascus_steel_sword");
        damascus.enchant(sharp, 5);
        knight.setItemInHand(InteractionHand.MAIN_HAND, damascus);
        int xp = WeaponDamage.experience(target(level, helper), knight, 10);
        log("damascus experience 10->" + xp);
        if (xp != 32) fails.add("damascus experience " + xp);

        // Efficiency V on every pickaxe, stone, player on the ground.
        BlockPos pos = helper.absolutePos(new BlockPos(3, 1, 3));
        int effBad = 0;
        StringBuilder effLine = new StringBuilder();
        for (String id : groups().get("pickaxe")) {
            float[] speed = new float[2];
            for (int i = 0; i < 2; i++) {
                Player miner = player(level);
                miner.setOnGround(true);
                ItemStack pick = Content.stack(id);
                if (i == 1) pick.enchant(eff, 5);
                miner.setItemInHand(InteractionHand.MAIN_HAND, pick);
                if (i == 1) EnchantmentHelper.forEachModifier(pick, EquipmentSlot.MAINHAND, (attr, mod) -> miner.getAttribute(attr).addTransientModifier(mod));
                speed[i] = miner.getDestroySpeed(Blocks.STONE.defaultBlockState(), pos);
            }
            boolean ok = speed[1] > speed[0] || speed[0] >= 100;
            if (!ok) { effBad++; fails.add(id + " efficiency " + speed[0] + "->" + speed[1]); }
            effLine.append(' ').append(id.replace("_pickaxe", "")).append('=').append(speed[0]).append("->").append(speed[1]);
        }
        log("efficiency bad=" + effBad + effLine);

        // Protection IV on a full set.
        for (String metal : List.of("copper", "bronze", "steel", "mithril", "kalendrite", "tartarite+vyroxeres")) {
            float[] loss = new float[2];
            for (int i = 0; i < 2; i++) {
                Zombie wearer = target(level, helper);
                String[] forms = {"helmet", "chestplate", "leggings", "boots"};
                EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
                for (int s = 0; s < 4; s++) {
                    ItemStack piece = weapon(metal, forms[s]);
                    if (i == 1) piece.enchant(prot, 4);
                    wearer.setItemSlot(slots[s], piece);
                }
                VersionBridge.hit(wearer, level.damageSources().generic(), 10);
                loss[i] = 1000 - wearer.getHealth();
            }
            log("protection " + metal + " plain=" + loss[0] + " protectionIV=" + loss[1]);
            if (!(loss[1] < loss[0] * 0.8F)) fails.add(metal + " protection " + loss[0] + "->" + loss[1]);
        }

        // Unbreaking III on tools (platinum is unbreakable by its own ability).
        Player worker = player(level);
        for (String id : List.of("copper_pickaxe", "bronze_sword", "steel_axe", "adamantine_shovel", "vyroxeres_hoe")) {
            int[] worn = new int[2];
            for (int i = 0; i < 2; i++) {
                ItemStack tool = Content.stack(id);
                if (i == 1) tool.enchant(unb, 3);
                for (int n = 0; n < 60; n++) tool.hurtAndBreak(1, worker, EquipmentSlot.MAINHAND);
                worn[i] = tool.getDamageValue();
            }
            log("unbreaking " + id + " plain=" + worn[0] + " unbreakingIII=" + worn[1]);
            if (!(worn[1] < worn[0] * 0.6F)) fails.add(id + " unbreaking " + worn[0] + "->" + worn[1]);
        }

        log("effects " + (fails.isEmpty() ? "PASS" : "FAIL " + fails));
        helper.assertTrue(fails.isEmpty(), "Enchantment effects work on Metallurgy gear and abilities still fire: " + fails);
        helper.succeed();
    }

    private EnchantGameTests() { }
}
