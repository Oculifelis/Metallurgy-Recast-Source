package it.hurts.metallurgy_reforged.compat.thaumaturge;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.spell.FocusTier;
import com.leclowndu93150.thaumaturge.api.spell.Spell;
import com.leclowndu93150.thaumaturge.api.spell.SpellNode;
import com.leclowndu93150.thaumaturge.api.spell.Spells;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.leclowndu93150.thaumaturge.api.spell.event.SpellCastEvent;
import com.leclowndu93150.thaumaturge.api.spell.event.SpellEffectEvent;
import com.leclowndu93150.thaumaturge.api.wands.WandCap;
import com.leclowndu93150.thaumaturge.content.spell.carrier.SpellProjectile;
import com.leclowndu93150.thaumaturge.content.warding.BlockWardedGlass;
import com.leclowndu93150.thaumaturge.content.warding.WardHandler;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Wand cap effects, read from {@code data/<namespace>/thaumaturge/cap_effects/<cap>.json}. The file name is the cap's
 * id in Thaumaturge's cap registry, so {@code metallurgy:zinc} reads {@code data/metallurgy/thaumaturge/cap_effects/zinc.json}
 * and a pack can give effects to any mod's cap the same way. Each file may restrict which spells the cap casts and
 * lists effects by type; every number is a field with a default. See {@code _toolkit/CAP-EFFECTS.md} for the format.
 */
public final class CapEffects implements ResourceManagerReloadListener {
    static final String DIR = "thaumaturge/cap_effects";
    /** Damage or a kill counts as the spell's when it lands this many ticks after the spell touched the mob. */
    private static final int HIT_WINDOW = 2;

    private record Spec(Set<String> requireAspects, Set<String> refuseAspects, Set<String> requireStyles, List<Fx> effects) {
        boolean has(String type) {
            for (Fx fx : effects) if (fx.type.equals(type)) return true;
            return false;
        }
    }

    private record Fx(String type, JsonObject p) {
        double d(String key, double fallback) {
            JsonElement e = p.get(key);
            return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber() ? e.getAsDouble() : fallback;
        }

        String s(String key, String fallback) {
            JsonElement e = p.get(key);
            return e != null && e.isJsonPrimitive() ? e.getAsString() : fallback;
        }
    }

    /** Per-caster memory between casts. Server thread only. */
    private static final class State {
        int casts;
        long lastStreakTick = Long.MIN_VALUE;
        int streak;
        /** Server tick of the last cast and ticks spent casting in a rush, for rest charge. */
        long lastRestTick = Long.MIN_VALUE;
        long rushTicks;
        int comboTarget = -1;
        int combo;
        float lastPower = 1;
        ItemStack lastFocus = ItemStack.EMPTY;
        Spell lastSpell;
        Map<ResourceKey<IAspect>, Integer> before = Map.of();
        Map<ResourceKey<IAspect>, Integer> lastPaid = Map.of();
        UUID starCast;
        /** Eye position at the last cast, for power by distance. */
        Vec3 castFrom;
        /** Cast id each once-per-cast effect last ran for. */
        final Map<String, UUID> once = new HashMap<>();
        final List<Stored> stored = new ArrayList<>();
        boolean releaseStored;
        final List<Spot> crystals = new ArrayList<>();
        final List<Spot> zones = new ArrayList<>();
    }

    /** A spell held back by a "store" cap. */
    private record Stored(ItemStack focus, Spell spell, float power, float visCost) {
    }

    /** A point in the world that lasts until a server tick. */
    private record Spot(ServerLevel level, Vec3 pos, long until) {
    }

    /** A mob a cap's spell touched: who cast it, with which cap, and when. */
    private static final class Mark {
        final UUID caster;
        final Identifier cap;
        long tick;
        boolean killedBySpell;

        Mark(UUID caster, Identifier cap, long tick) {
            this.caster = caster;
            this.cap = cap;
            this.tick = tick;
        }
    }

    private record Task(long due, Runnable run) {
    }

    private static volatile Map<Identifier, Spec> specs = Map.of();
    private static final Map<UUID, State> STATES = new HashMap<>();
    private static final Map<LivingEntity, Mark> MARKS = new WeakHashMap<>();
    private static final Map<Mob, Mark> LOST_TRACK = new WeakHashMap<>();
    private static final List<Task> TASKS = new ArrayList<>();
    private static long serverTicks;
    /** Above zero while a cap recasts a spell or deals its own follow-up damage, so those don't trigger caps again. */
    private static int recasting, echoing;

    static void register() {
        NeoForge.EVENT_BUS.addListener(CapEffects::preCast);
        NeoForge.EVENT_BUS.addListener(CapEffects::postCast);
        NeoForge.EVENT_BUS.addListener(CapEffects::spellEffect);
        NeoForge.EVENT_BUS.addListener(CapEffects::damaged);
        NeoForge.EVENT_BUS.addListener(CapEffects::died);
        NeoForge.EVENT_BUS.addListener(CapEffects::drops);
        NeoForge.EVENT_BUS.addListener(CapEffects::experience);
        NeoForge.EVENT_BUS.addListener(CapEffects::changeTarget);
        NeoForge.EVENT_BUS.addListener(CapEffects::serverTick);
        NeoForge.EVENT_BUS.addListener(CapEffects::projectileJoins);
        NeoForge.EVENT_BUS.addListener(CapEffects::projectileTick);
    }

    // ---- loading ----

    @Override
    public void onResourceManagerReload(ResourceManager manager) {
        Map<Identifier, Spec> next = new LinkedHashMap<>();
        for (Map.Entry<Identifier, Resource> entry : manager.listResources(DIR, id -> id.getPath().endsWith(".json")).entrySet()) {
            Identifier file = entry.getKey();
            String path = file.getPath().substring(DIR.length() + 1, file.getPath().length() - 5);
            try (Reader reader = entry.getValue().openAsReader()) {
                next.put(Identifier.fromNamespaceAndPath(file.getNamespace(), path), parse(JsonParser.parseReader(reader).getAsJsonObject()));
            } catch (Exception e) {
                com.mojang.logging.LogUtils.getLogger().warn("Metallurgy: could not read cap effects {}", file, e);
            }
        }
        specs = Map.copyOf(next);
    }

    private static Spec parse(JsonObject json) {
        JsonObject restrict = json.has("restrict") ? json.getAsJsonObject("restrict") : new JsonObject();
        List<Fx> effects = new ArrayList<>();
        if (json.has("effects")) for (JsonElement e : json.getAsJsonArray("effects")) {
            JsonObject o = e.getAsJsonObject();
            effects.add(new Fx(o.get("type").getAsString(), o));
        }
        return new Spec(strings(restrict, "aspects"), strings(restrict, "refuse_aspects"), strings(restrict, "styles"), List.copyOf(effects));
    }

    private static Set<String> strings(JsonObject o, String key) {
        Set<String> out = new HashSet<>();
        if (o.has(key)) for (JsonElement e : o.getAsJsonArray(key)) out.add(e.getAsString());
        return Set.copyOf(out);
    }

    // ---- lookups ----

    private static ItemStack heldWand(LivingEntity caster) {
        for (ItemStack stack : List.of(caster.getMainHandItem(), caster.getOffhandItem()))
            if (stack.getItem() instanceof ItemWand) return stack;
        return ItemStack.EMPTY;
    }

    @SuppressWarnings("unchecked")
    private static Identifier capId(ItemStack wand) {
        if (wand.isEmpty()) return null;
        WandCap cap = WandVisHelper.partsOf(wand).cap();
        if (cap == null) return null;
        Registry<WandCap> registry = (Registry<WandCap>) BuiltInRegistries.REGISTRY.getValue(WandCap.REGISTRY_KEY.identifier());
        return registry == null ? null : registry.getKey(cap);
    }

    private static Spec specOf(Identifier cap) {
        if (cap == null) return null;
        // Caster's Gauntlet finger caps (metallurgy:finger_caps_<metal>) behave like the wand cap of the same metal.
        if (cap.getNamespace().equals("metallurgy") && cap.getPath().startsWith(CastersGauntletCompat.CAP_PREFIX))
            cap = Identifier.fromNamespaceAndPath("metallurgy", cap.getPath().substring(CastersGauntletCompat.CAP_PREFIX.length()));
        return specs.get(cap);
    }

    private static State state(LivingEntity caster) {
        return STATES.computeIfAbsent(caster.getUUID(), id -> new State());
    }

    private static boolean matches(Set<String> wanted, String id) {
        if (wanted.contains(id)) return true;
        int colon = id.indexOf(':');
        return colon >= 0 && wanted.contains(id.substring(colon + 1));
    }

    private static Set<String> aspectsOf(Spell spell) {
        Set<String> out = new HashSet<>();
        spell.root().forEach((SpellNode node) -> node.aspect().ifPresent(key -> out.add(key.identifier().toString())));
        return out;
    }

    /** Conditions an effect may name in "when". */
    private static boolean when(Fx fx, LivingEntity caster) {
        return switch (fx.s("when", "always")) {
            case "no_armor" -> {
                for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET))
                    if (!caster.getItemBySlot(slot).isEmpty()) yield false;
                yield true;
            }
            case "still" -> caster.getKnownMovement().horizontalDistanceSqr() < 1.0E-4;
            case "airborne" -> !caster.onGround() && !caster.isInWater() && !caster.isPassenger();
            case "falling" -> !caster.onGround() && !caster.isInWater() && caster.getDeltaMovement().y < 0;
            case "sneaking" -> caster.isShiftKeyDown();
            case "dark" -> caster.level().getMaxLocalRawBrightness(caster.blockPosition()) < 8;
            case "sunlit" -> !caster.level().isDarkOutside() && caster.level().canSeeSky(caster.blockPosition().above());
            default -> true;
        };
    }

    /** True the first time an effect asks for a given cast; spells that hit several things still run it once. */
    private static boolean first(State st, String key, UUID castId) {
        return !castId.equals(st.once.put(key, castId));
    }

    private static void schedule(int delay, Runnable run) {
        TASKS.add(new Task(serverTicks + Math.max(0, delay), run));
    }

    /** Casts a spell again without the caster paying for it and without caps reacting to the cast itself. */
    private static void recast(LivingEntity caster, ItemStack focus, Spell spell, SpellTarget from, float power) {
        if (spell == null || !caster.isAlive() || caster.isRemoved()) return;
        recasting++;
        try {
            Spells.cast(caster, focus, spell, List.of(from), power);
        } finally {
            recasting--;
        }
    }

    /** A spell start point at {@code pos} heading along {@code dir}. */
    private static SpellTarget from(Vec3 pos, Vec3 dir) {
        return new SpellTarget(BlockHitResult.miss(pos, Direction.UP, BlockPos.containing(pos)), pos, dir.normalize());
    }

    /** Keeps the caster from taking fall damage for a while after a cap throws them. */
    private static void safeFall(LivingEntity caster, int ticks) {
        caster.resetFallDistance();
        for (int i = 1; i <= ticks; i++) schedule(i, caster::resetFallDistance);
    }

    private static void serverTick(ServerTickEvent.Post event) {
        serverTicks++;
        if (serverTicks % 5 == 0) for (State st : STATES.values()) {
            st.crystals.removeIf(c -> c.until < serverTicks);
            st.zones.removeIf(z -> z.until < serverTicks);
            for (Spot c : st.crystals) c.level.sendParticles(ParticleTypes.END_ROD, c.pos.x, c.pos.y, c.pos.z, 2, 0.08, 0.08, 0.08, 0.005);
        }
        if (TASKS.isEmpty()) return;
        List<Task> due = new ArrayList<>();
        for (Iterator<Task> it = TASKS.iterator(); it.hasNext(); ) {
            Task task = it.next();
            if (task.due <= serverTicks) {
                due.add(task);
                it.remove();
            }
        }
        for (Task task : due) {
            try {
                task.run.run();
            } catch (Exception e) {
                com.mojang.logging.LogUtils.getLogger().warn("Metallurgy: cap effect failed", e);
            }
        }
    }

    // ---- casting ----

    private static void preCast(SpellCastEvent.Pre event) {
        LivingEntity caster = event.caster();
        if (recasting > 0 || !(caster.level() instanceof ServerLevel level)) return;
        ItemStack wand = heldWand(caster);
        Spec spec = specOf(capId(wand));
        if (spec == null) return;

        Spell spell = event.spell();
        Set<String> aspects = aspectsOf(spell);
        boolean refused = false;
        if (!spec.requireAspects.isEmpty()) {
            refused = aspects.isEmpty();
            for (String aspect : aspects) if (!matches(spec.requireAspects, aspect)) refused = true;
        }
        for (String aspect : aspects) if (matches(spec.refuseAspects, aspect)) refused = true;
        if (!spec.requireStyles.isEmpty() && !spec.requireStyles.contains(event.style().getSerializedName())) refused = true;
        if (refused) {
            event.setCanceled(true);
            if (caster instanceof Player player)
                player.sendOverlayMessage(Component.translatableWithFallback("message.metallurgy.cap_refuses", "This cap won't cast that spell."));
            return;
        }

        State st = state(caster);
        float storedVis = 0;
        for (Fx fx : spec.effects) {
            if (!fx.type.equals("store")) continue;
            if (caster.isShiftKeyDown() && st.stored.size() < Math.max(1, (int) fx.d("max", 5))) {
                st.stored.add(new Stored(event.focus().copy(), spell, event.power(), event.visCost()));
                event.setCanceled(true);
                if (caster instanceof Player player)
                    player.sendOverlayMessage(Component.translatableWithFallback("message.metallurgy.cap_stored", "Spell stored (%s)", st.stored.size()));
                return;
            }
            for (Stored s : st.stored) storedVis += s.visCost;
        }
        st.releaseStored = !st.stored.isEmpty();

        RandomSource random = caster.getRandom();
        double cost = 1, power = 1;
        boolean free = false;
        for (Fx fx : spec.effects) {
            switch (fx.type) {
                case "cost_complexity" -> {
                    int complexity = complexity(spell, event.focus(), level, caster);
                    if (complexity >= 0) {
                        double low = fx.d("low", 5), high = Math.max(low + 1, fx.d("high", 20));
                        double t = Mth.clamp((complexity - low) / (high - low), 0, 1);
                        cost *= Mth.lerp(t, fx.d("min", 0.5), fx.d("max", 1.5));
                    }
                }
                case "free_every" -> {
                    if (++st.casts % Math.max(1, (int) fx.d("casts", 20)) == 0) free = true;
                }
                case "cost" -> {
                    if (when(fx, caster)) cost *= fx.d("multiplier", 1);
                }
                case "cost_random" -> {
                    double low = fx.d("min", 0.6), high = fx.d("max", 1.3);
                    cost *= low + random.nextDouble() * (high - low);
                }
                case "cost_streak" -> {
                    double step = fx.d("step", 0.05);
                    int maxSteps = (int) Math.round(fx.d("max", 0.25) / Math.max(1.0E-6, step));
                    st.streak = serverTicks - st.lastStreakTick <= fx.d("window_ticks", 40) ? Math.min(st.streak + 1, maxSteps) : 0;
                    st.lastStreakTick = serverTicks;
                    cost *= 1 - step * st.streak;
                }
                case "rest_charge" -> {
                    long gap = st.lastRestTick == Long.MIN_VALUE ? Long.MAX_VALUE / 2 : serverTicks - st.lastRestTick;
                    st.lastRestTick = serverTicks;
                    if (gap >= fx.d("quick_ticks", 30)) {
                        st.rushTicks = 0;
                        power *= 1 + Math.min(fx.d("max_bonus", 2), fx.d("bonus_per_second", 0.1) * gap / 20.0);
                    } else {
                        st.rushTicks += gap;
                        power *= Math.max(fx.d("min", 0.5), 1 - fx.d("loss_per_second", 0.0125) * st.rushTicks / 20.0);
                    }
                }
                case "power" -> {
                    if (when(fx, caster)) power *= fx.d("multiplier", 1);
                }
                case "power_xp" -> {
                    if (caster instanceof Player player)
                        power *= 1 + (fx.d("max", 1.25) - 1) * Math.min(1, player.experienceLevel / Math.max(1, fx.d("level", 30)));
                }
                case "power_crowd" -> {
                    double r = fx.d("radius", 8);
                    int mobs = level.getEntitiesOfClass(Mob.class, caster.getBoundingBox().inflate(r), m -> m.isAlive() && m.distanceToSqr(caster) <= r * r).size();
                    power *= 1 + Math.min(fx.d("max", 0.4), fx.d("per_mob", 0.05) * mobs);
                }
                case "damage_self" -> {
                    if (when(fx, caster)) caster.hurtServer(level, caster.damageSources().magic(), (float) fx.d("amount", 1));
                }
                case "potion_self" -> {
                    if (when(fx, caster)) potion(caster, fx);
                }
                case "repair_armor" -> {
                    int amount = (int) fx.d("amount", 1);
                    for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
                        ItemStack armor = caster.getItemBySlot(slot);
                        if (armor.isDamaged()) armor.setDamageValue(Math.max(0, armor.getDamageValue() - amount));
                    }
                }
                default -> { }
            }
        }
        event.setVisCost((free ? 0 : (float) (event.visCost() * Math.max(0, cost))) + storedVis);
        event.setPower((float) (event.power() * power));

        st.castFrom = caster.getEyePosition();
        st.lastPower = event.power();
        st.lastFocus = event.focus().copy();
        st.lastSpell = spell;
        Map<ResourceKey<IAspect>, Integer> before = new HashMap<>();
        if (!wand.isEmpty()) for (ResourceKey<IAspect> primal : TTAspects.PRIMALS) before.put(primal, WandVisHelper.storedIn(wand, primal));
        st.before = before;
    }

    private static void postCast(SpellCastEvent.Post event) {
        LivingEntity caster = event.caster();
        if (recasting > 0 || !(caster.level() instanceof ServerLevel level)) return;
        ItemStack wand = heldWand(caster);
        Spec spec = specOf(capId(wand));
        if (spec == null) return;
        State st = state(caster);

        Map<ResourceKey<IAspect>, Integer> paid = new HashMap<>();
        if (!wand.isEmpty()) st.before.forEach((primal, had) -> {
            int spent = had - WandVisHelper.storedIn(wand, primal);
            if (spent > 0) paid.put(primal, spent);
        });
        st.lastPaid = paid;

        for (Fx fx : spec.effects) {
            switch (fx.type) {
                case "blink" -> blink(level, caster, fx.d("distance", 4));
                case "recast" -> {
                    if (caster.getRandom().nextDouble() < fx.d("chance", 0.2)) {
                        ItemStack focus = event.focus().copy();
                        Spell spell = event.spell();
                        float power = st.lastPower;
                        schedule((int) fx.d("delay_ticks", 10), () -> {
                            if (!caster.isAlive() || caster.isRemoved()) return;
                            recasting++;
                            try {
                                Spells.cast(caster, focus, spell, List.of(SpellTarget.origin(caster)), power);
                            } finally {
                                recasting--;
                            }
                        });
                    }
                }
                case "store" -> {
                    if (st.releaseStored) {
                        List<Stored> release = List.copyOf(st.stored);
                        st.stored.clear();
                        st.releaseStored = false;
                        int gap = (int) fx.d("gap_ticks", 3);
                        for (int i = 0; i < release.size(); i++) {
                            Stored s = release.get(i);
                            schedule((i + 1) * gap, () -> recast(caster, s.focus, s.spell, SpellTarget.origin(caster), s.power));
                        }
                    }
                }
                case "split" -> {
                    int count = Math.max(1, (int) fx.d("count", 3));
                    double angle = Math.toRadians(fx.d("angle", 15));
                    Vec3 eye = caster.getEyePosition(), look = caster.getLookAngle();
                    for (int i = 1; i < count; i++) {
                        double turn = angle * ((i + 1) / 2) * (i % 2 == 1 ? 1 : -1);
                        Vec3 aim = eye.add(look.yRot((float) turn).scale(16));
                        recast(caster, event.focus().copy(), event.spell(), SpellTarget.originTowards(caster, aim), st.lastPower);
                    }
                }
                case "crystals" -> {
                    Vec3 eye = caster.getEyePosition();
                    HitResult aim = level.clip(new ClipContext(eye, eye.add(caster.getLookAngle().scale(64)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
                    Vec3 point = aim.getLocation();
                    st.crystals.removeIf(c -> c.until < serverTicks || c.level != level);
                    for (Spot c : List.copyOf(st.crystals)) {
                        Vec3 dir = point.subtract(c.pos);
                        if (dir.lengthSqr() > 1.0E-4) recast(caster, event.focus().copy(), event.spell(), from(c.pos, dir), st.lastPower);
                    }
                    st.crystals.add(new Spot(level, eye, serverTicks + (long) (fx.d("seconds", 20) * 20)));
                    while (st.crystals.size() > Math.max(1, (int) fx.d("max", 2))) st.crystals.remove(0);
                }
                case "kickback" -> {
                    Vec3 look = caster.getLookAngle();
                    Vec3 push = look.scale(-fx.d("strength", 0.9));
                    if (look.y < -0.6) push = new Vec3(push.x, Math.max(push.y, fx.d("launch", 1.3)), push.z);
                    caster.setDeltaMovement(caster.getDeltaMovement().add(push));
                    caster.hurtMarked = true;
                    safeFall(caster, (int) fx.d("safe_ticks", 40));
                }
                default -> { }
            }
        }
    }

    /** The spell's complexity as the focal table counts it, or -1 if it can't be worked out. */
    private static int complexity(Spell spell, ItemStack focus, ServerLevel level, LivingEntity caster) {
        try {
            FocusTier tier = Spells.tierOf(focus).orElse(new FocusTier(999, 99, 99, 99));
            return Spells.analyze(spell, tier, level.registryAccess(), caster instanceof Player player ? player : null).complexity();
        } catch (RuntimeException e) {
            return -1;
        }
    }

    private static void blink(ServerLevel level, LivingEntity caster, double distance) {
        Vec3 look = caster.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        if (flat.lengthSqr() < 1.0E-4) return;
        flat = flat.normalize();
        Vec3 eye = caster.getEyePosition();
        HitResult wall = level.clip(new ClipContext(eye, eye.add(flat.scale(distance)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        double reach = wall.getType() == HitResult.Type.MISS ? distance : wall.getLocation().distanceTo(eye) - 0.6;
        for (double d = reach; d >= 1; d -= 0.5) {
            Vec3 offset = flat.scale(d);
            AABB box = caster.getBoundingBox().move(offset);
            if (!level.noCollision(caster, box)) continue;
            Vec3 from = caster.position();
            caster.teleportTo(from.x + offset.x, from.y, from.z + offset.z);
            caster.resetFallDistance();
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, from.x, from.y + 1, from.z, 16, 0.3, 0.5, 0.3, 0.02);
            return;
        }
    }

    // ---- hits ----

    private static void spellEffect(SpellEffectEvent event) {
        CastContext ctx = event.context();
        LivingEntity caster = ctx.caster();
        if (caster == null) return;
        ServerLevel level = ctx.level();
        Identifier cap = capId(heldWand(caster));
        Spec spec = specOf(cap);
        if (spec == null) return;
        SpellTarget target = event.target();
        Entity hit = target.entity().orElse(null);
        LivingEntity mob = hit instanceof LivingEntity living && living != caster ? living : null;
        State st = state(caster);

        for (Fx fx : spec.effects) {
            switch (fx.type) {
                case "self_immune" -> {
                    if (hit == caster) event.setCanceled(true);
                }
                case "spare" -> {
                    if (mob instanceof Player || mob instanceof TamableAnimal pet && pet.isTame() || mob instanceof AbstractHorse horse && horse.isTamed())
                        event.setCanceled(true);
                }
                case "pass_blocks" -> {
                    UUID castId = ctx.castId();
                    if (castId.equals(st.once.get("pass_blocks"))) {
                        event.setCanceled(true);
                    } else if (hit == null && target.block().isPresent() && st.lastSpell != null) {
                        BlockHitResult wall = target.block().get();
                        Vec3 dir = travel(target, wall, st);
                        Vec3 exit = passThrough(level, target.position(), dir, (int) fx.d("blocks", 3));
                        if (exit != null) {
                            st.once.put("pass_blocks", castId);
                            event.setCanceled(true);
                            ItemStack focus = st.lastFocus.copy();
                            Spell spell = st.lastSpell;
                            float power = st.lastPower;
                            schedule(0, () -> recast(caster, focus, spell, from(exit, dir), power));
                        }
                    }
                }
                default -> { }
            }
        }
        if (event.isCanceled()) return;

        if (mob != null) {
            Mark mark = MARKS.get(mob);
            if (mark == null || !mark.caster.equals(caster.getUUID()) || !mark.cap.equals(cap)) MARKS.put(mob, mark = new Mark(caster.getUUID(), cap, level.getGameTime()));
            mark.tick = level.getGameTime();
        }

        for (Fx fx : spec.effects) {
            switch (fx.type) {
                case "power_target" -> {
                    if (mob != null && targetIs(fx.s("target", "any"), mob)) event.setPower((float) (event.power() * fx.d("multiplier", 1)));
                }
                case "power_combo" -> {
                    if (mob != null) {
                        st.combo = st.comboTarget == mob.getId() ? st.combo + 1 : 1;
                        st.comboTarget = mob.getId();
                        if (st.combo % Math.max(1, (int) fx.d("every", 3)) == 0) event.setPower((float) (event.power() * fx.d("multiplier", 2)));
                    }
                }
                case "knockback" -> {
                    if (mob != null) {
                        double strength = fx.d("strength", 0.6);
                        schedule(0, () -> {
                            mob.knockback(strength, caster.getX() - mob.getX(), caster.getZ() - mob.getZ());
                            mob.hurtMarked = true;
                        });
                    }
                }
                case "potion_target" -> {
                    if (mob != null) potion(mob, fx);
                }
                case "strip_effects" -> {
                    if (mob != null) mob.removeAllEffects();
                }
                case "lose_track" -> {
                    if (mob instanceof Mob m) {
                        if (m.getTarget() == caster) m.setTarget(null);
                        LOST_TRACK.put(m, new Mark(caster.getUUID(), cap, level.getGameTime() + (long) (fx.d("seconds", 5) * 20)));
                    }
                }
                case "teleport_target" -> {
                    if (mob != null) {
                        double range = fx.d("range", 6);
                        schedule(0, () -> {
                            if (!mob.isAlive()) return;
                            RandomSource r = mob.getRandom();
                            for (int i = 0; i < 16; i++) {
                                double x = mob.getX() + (r.nextDouble() - 0.5) * 2 * range;
                                double y = mob.getY() + (r.nextInt((int) range * 2 + 1) - range);
                                double z = mob.getZ() + (r.nextDouble() - 0.5) * 2 * range;
                                if (mob.randomTeleport(x, y, z, true)) break;
                            }
                        });
                    }
                }
                case "douse" -> douse(level, target.position(), (int) fx.d("radius", 2), mob);
                case "star" -> {
                    if (!ctx.castId().equals(st.starCast)) {
                        st.starCast = ctx.castId();
                        if (caster.getRandom().nextDouble() < fx.d("chance", 0.05)) {
                            Vec3 at = target.position();
                            for (int y = 0; y < 24; y += 2) level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + y, at.z, 2, 0.1, 0.4, 0.1, 0);
                            float blast = (float) fx.d("power", 2);
                            schedule((int) fx.d("delay_ticks", 10), () -> blast(level, caster, at, blast));
                        }
                    }
                }
                case "power_distance" -> {
                    if (st.castFrom != null) {
                        double steps = Math.floor(target.position().distanceTo(st.castFrom) / Math.max(0.1, fx.d("per_blocks", 4)));
                        event.setPower((float) (event.power() * Math.min(fx.d("max", 2), 1 + fx.d("step", 0.1) * steps)));
                    }
                }
                case "magnet" -> {
                    if (first(st, "magnet", ctx.castId())) {
                        double r = fx.d("radius", 5);
                        AABB box = new AABB(target.position(), target.position()).inflate(r);
                        Vec3 to = caster.position();
                        for (Entity loot : level.getEntitiesOfClass(Entity.class, box, e -> (e instanceof ItemEntity || e instanceof ExperienceOrb) && e.isAlive())) {
                            level.sendParticles(ParticleTypes.PORTAL, loot.getX(), loot.getY() + 0.2, loot.getZ(), 6, 0.1, 0.1, 0.1, 0.2);
                            loot.teleportTo(to.x, to.y + 0.2, to.z);
                            loot.setDeltaMovement(Vec3.ZERO);
                        }
                    }
                }
                case "grapple" -> {
                    if (hit == null && target.block().isPresent() && first(st, "grapple", ctx.castId())) {
                        Vec3 pull = target.position().subtract(caster.position()).scale(fx.d("scale", 0.25));
                        double max = fx.d("max_speed", 2.5);
                        if (pull.length() > max) pull = pull.normalize().scale(max);
                        caster.setDeltaMovement(pull.add(0, fx.d("lift", 0.3), 0));
                        caster.hurtMarked = true;
                        safeFall(caster, (int) fx.d("safe_ticks", 40));
                    }
                }
                case "linger" -> {
                    if (hit == null && target.block().isPresent() && st.lastSpell != null && first(st, "linger", ctx.castId())) {
                        Vec3 at = target.position();
                        st.zones.removeIf(z -> z.until < serverTicks);
                        boolean inZone = false;
                        for (Spot z : st.zones) if (z.level == level && z.pos.distanceToSqr(at) < 2.25) inZone = true;
                        if (!inZone) {
                            Direction face = target.block().get().getDirection();
                            Vec3 normal = new Vec3(face.getStepX(), face.getStepY(), face.getStepZ());
                            Vec3 start = at.add(normal.scale(0.6));
                            int times = (int) fx.d("times", 5), every = Math.max(1, (int) fx.d("every_ticks", 20));
                            st.zones.add(new Spot(level, at, serverTicks + (long) times * every + 10));
                            ItemStack focus = st.lastFocus.copy();
                            Spell spell = st.lastSpell;
                            float power = event.power();
                            for (int i = 1; i <= times; i++)
                                schedule(i * every, () -> recast(caster, focus, spell, from(start, normal.scale(-1)), power));
                        }
                    }
                }
                default -> { }
            }
        }
    }

    /** Which way a spell was heading when it hit a wall. */
    private static Vec3 travel(SpellTarget target, BlockHitResult wall, State st) {
        Direction face = wall.getDirection();
        Vec3 into = new Vec3(-face.getStepX(), -face.getStepY(), -face.getStepZ());
        Vec3 dir = target.direction();
        if (dir != null && dir.lengthSqr() > 1.0E-6 && dir.normalize().dot(into) > 0.05) return dir.normalize();
        if (st.castFrom != null) {
            Vec3 seen = target.position().subtract(st.castFrom);
            if (seen.lengthSqr() > 1.0E-6 && seen.normalize().dot(into) > 0.05) return seen.normalize();
        }
        return into;
    }

    /**
     * The first open spot past a wall at most {@code blocks} blocks thick, or null if the wall is thicker or warded.
     */
    private static Vec3 passThrough(ServerLevel level, Vec3 hitAt, Vec3 dir, int blocks) {
        Set<BlockPos> crossed = new HashSet<>();
        for (double d = 0.05; d <= blocks + 1.5; d += 0.1) {
            Vec3 p = hitAt.add(dir.scale(d));
            BlockPos pos = BlockPos.containing(p);
            BlockState state = level.getBlockState(pos);
            boolean solid = !state.getCollisionShape(level, pos).isEmpty();
            if (solid) {
                if (WardHandler.isWarded(level, pos) || state.getBlock() instanceof BlockWardedGlass) return null;
                crossed.add(pos.immutable());
                if (crossed.size() > blocks) return null;
            } else if (!crossed.isEmpty()) {
                return p.add(dir.scale(0.3));
            }
        }
        return null;
    }

    // ---- spell projectiles ----

    private static Spec ownerSpec(Entity projectile) {
        if (!(projectile instanceof SpellProjectile spell) || !(spell.getOwner() instanceof LivingEntity owner)) return null;
        return specOf(capId(heldWand(owner)));
    }

    private static void projectileJoins(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || event.loadedFromDisk()) return;
        Spec spec = ownerSpec(event.getEntity());
        if (spec == null) return;
        for (Fx fx : spec.effects)
            if (fx.type.equals("projectile_speed")) event.getEntity().setDeltaMovement(event.getEntity().getDeltaMovement().scale(fx.d("multiplier", 0.5)));
    }

    private static void projectileTick(EntityTickEvent.Post event) {
        Entity projectile = event.getEntity();
        if (!(projectile instanceof SpellProjectile spell) || projectile.level().isClientSide()) return;
        Spec spec = ownerSpec(projectile);
        if (spec == null || !(spell.getOwner() instanceof LivingEntity owner)) return;
        for (Fx fx : spec.effects) {
            if (!fx.type.equals("steer")) continue;
            Vec3 v = projectile.getDeltaMovement();
            double speed = v.length();
            if (speed < 1.0E-3) continue;
            Vec3 eye = owner.getEyePosition();
            Vec3 aim = eye.add(owner.getLookAngle().scale(eye.distanceTo(projectile.position()) + fx.d("lead", 4)));
            Vec3 want = aim.subtract(projectile.position());
            if (want.lengthSqr() < 1.0E-4) continue;
            Vec3 turned = v.normalize().lerp(want.normalize(), Mth.clamp(fx.d("strength", 0.15), 0, 1));
            if (turned.lengthSqr() < 1.0E-6) continue;
            projectile.setDeltaMovement(turned.normalize().scale(speed));
            projectile.hurtMarked = true;
        }
    }

    private static boolean targetIs(String kind, LivingEntity mob) {
        return switch (kind) {
            case "undead" -> mob.typeHolder().is(EntityTypeTags.UNDEAD);
            case "armored" -> mob.getArmorValue() > 0;
            default -> true;
        };
    }

    private static void potion(LivingEntity entity, Fx fx) {
        Identifier id = Identifier.tryParse(fx.s("effect", ""));
        if (id == null) return;
        BuiltInRegistries.MOB_EFFECT.get(id).ifPresent(effect -> entity.addEffect(new MobEffectInstance(effect,
                (int) (fx.d("seconds", 3) * 20), (int) fx.d("amplifier", 0))));
    }

    private static void douse(ServerLevel level, Vec3 at, int radius, LivingEntity mob) {
        if (mob != null) mob.clearFire();
        BlockPos centre = BlockPos.containing(at);
        RandomSource random = level.getRandom();
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-radius, -radius, -radius), centre.offset(radius, radius, radius))) {
            BlockState state = level.getBlockState(pos);
            if (state.is(BlockTags.FIRE)) {
                level.removeBlock(pos, false);
            } else if (state.is(Blocks.WATER) && state.getFluidState().isSource() && level.getBlockState(pos.above()).isAir()) {
                level.setBlockAndUpdate(pos, Blocks.FROSTED_ICE.defaultBlockState());
                level.scheduleTick(pos, Blocks.FROSTED_ICE, Mth.nextInt(random, 60, 120));
            }
        }
    }

    /** An explosion that hurts mobs but breaks no blocks and spares the caster. */
    private static void blast(ServerLevel level, LivingEntity caster, Vec3 at, float power) {
        ExplosionDamageCalculator spareCaster = new ExplosionDamageCalculator() {
            @Override
            public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
                return entity != caster && super.shouldDamageEntity(explosion, entity);
            }
        };
        level.explode(caster, null, spareCaster, at, power, false, Level.ExplosionInteraction.NONE);
    }

    // ---- damage and kills ----

    /** The mark on a mob if the caster's spell touched it just now. */
    private static Mark spellMark(LivingEntity mob, Entity attacker) {
        Mark mark = MARKS.get(mob);
        if (mark == null || attacker == null || !mark.caster.equals(attacker.getUUID())) return null;
        return mob.level().getGameTime() - mark.tick <= HIT_WINDOW ? mark : null;
    }

    private static void damaged(LivingDamageEvent.Post event) {
        if (echoing > 0) return;
        LivingEntity mob = event.getEntity();
        if (!(mob.level() instanceof ServerLevel level) || !(event.getSource().getEntity() instanceof LivingEntity caster)) return;
        Mark mark = spellMark(mob, caster);
        Spec spec = mark == null ? null : specOf(mark.cap);
        if (spec == null) return;
        float dealt = event.getHealthDamage();
        if (dealt <= 0) return;
        for (Fx fx : spec.effects) {
            switch (fx.type) {
                case "lifesteal" -> caster.heal((float) (dealt * fx.d("fraction", 0.2)));
                case "echo" -> {
                    float amount = (float) (dealt * fx.d("fraction", 0.5));
                    schedule((int) fx.d("delay_ticks", 20), () -> {
                        if (!mob.isAlive() || !caster.isAlive()) return;
                        level.sendParticles(ParticleTypes.SONIC_BOOM, mob.getX(), mob.getY(0.5), mob.getZ(), 1, 0, 0, 0, 0);
                        followUp(level, caster, mob, amount);
                    });
                }
                case "chain" -> {
                    double r = fx.d("radius", 6);
                    int count = (int) fx.d("count", 1);
                    float amount = (float) (dealt * fx.d("fraction", 0.5));
                    List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(r), e -> e != mob && e != caster
                            && e instanceof Enemy && e.isAlive() && !e.isAlliedTo(caster) && e.distanceToSqr(mob) <= r * r);
                    near.sort((a, b) -> Double.compare(a.distanceToSqr(mob), b.distanceToSqr(mob)));
                    for (LivingEntity next : near.subList(0, Math.min(count, near.size()))) {
                        Vec3 from = mob.position().add(0, mob.getBbHeight() / 2, 0), to = next.position().add(0, next.getBbHeight() / 2, 0);
                        for (int i = 0; i <= 8; i++) {
                            Vec3 p = from.lerp(to, i / 8.0);
                            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 1, 0, 0, 0, 0);
                        }
                        followUp(level, caster, next, amount);
                    }
                }
                default -> { }
            }
        }
    }

    private static void followUp(ServerLevel level, LivingEntity caster, LivingEntity mob, float amount) {
        echoing++;
        try {
            mob.invulnerableTime = 0;
            mob.hurtServer(level, level.damageSources().indirectMagic(caster, caster), amount);
        } finally {
            echoing--;
        }
    }

    private static void died(LivingDeathEvent event) {
        LivingEntity mob = event.getEntity();
        if (!(mob.level() instanceof ServerLevel level) || !(event.getSource().getEntity() instanceof LivingEntity caster)) return;
        Mark mark = spellMark(mob, caster);
        Spec spec = mark == null ? null : specOf(mark.cap);
        if (spec == null) return;
        mark.killedBySpell = true;
        for (Fx fx : spec.effects) {
            switch (fx.type) {
                case "refund" -> {
                    ItemStack wand = heldWand(caster);
                    if (wand.isEmpty()) break;
                    double fraction = fx.d("fraction", 0.5);
                    // One refund for each cast, so a spell that kills a group never pays back more than it cost.
                    State st = state(caster);
                    st.lastPaid.forEach((primal, spent) -> WandVisHelper.topUpCentivis(wand, primal, (int) Math.round(spent * fraction), true));
                    st.lastPaid = Map.of();
                }
                case "explode" -> blast(level, caster, mob.position().add(0, mob.getBbHeight() / 2, 0), (float) fx.d("power", 2));
                default -> { }
            }
        }
    }

    private static Spec killSpec(LivingEntity mob, Entity killer) {
        Mark mark = MARKS.get(mob);
        if (mark == null || !mark.killedBySpell || killer == null || !mark.caster.equals(killer.getUUID())) return null;
        return specOf(mark.cap);
    }

    private static void drops(LivingDropsEvent event) {
        Spec spec = killSpec(event.getEntity(), event.getSource().getEntity());
        if (spec == null) return;
        RandomSource random = event.getEntity().getRandom();
        for (Fx fx : spec.effects) {
            if (!fx.type.equals("looting")) continue;
            int extra = (int) fx.d("level", 2);
            it.hurts.metallurgy_reforged.effect.ExtraLoot.grow(event.getEntity(), event.getDrops(), () -> random.nextInt(extra + 1));
        }
    }

    private static void experience(LivingExperienceDropEvent event) {
        Spec spec = killSpec(event.getEntity(), event.getAttackingPlayer());
        if (spec == null) return;
        for (Fx fx : spec.effects)
            if (fx.type.equals("experience")) event.setDroppedExperience((int) Math.round(event.getDroppedExperience() * fx.d("multiplier", 2)));
    }

    private static void changeTarget(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob mob)) return;
        Mark lost = LOST_TRACK.get(mob);
        LivingEntity next = event.getNewAboutToBeSetTarget();
        if (lost == null || next == null) return;
        if (mob.level().getGameTime() > lost.tick) {
            LOST_TRACK.remove(mob);
            return;
        }
        if (lost.caster.equals(next.getUUID())) event.setCanceled(true);
    }

    private CapEffects() {
    }

    /** Reload listener instance. */
    static CapEffects listener() {
        return new CapEffects();
    }
}
