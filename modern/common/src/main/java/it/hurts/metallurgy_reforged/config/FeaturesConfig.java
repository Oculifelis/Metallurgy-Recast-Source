package it.hurts.metallurgy_reforged.config;

/** Feature families. A family that is off is never registered, so its items and blocks leave existing worlds too. */
@Config.LangKey("config.metallurgy.category.features")
@Config(modid = "metallurgy", name = "metallurgy_reforged/features")
public class FeaturesConfig {

    @Config.Comment("The Crusher, the Alloyer and the Sublimation Chamber. Turning off the Alloyer also turns off the usual way to make alloys")
    @Config.RequiresMcRestart
    public static Machines machines = new Machines();

    @Config.Name("Metal Chests")
    @Config.Comment("Set to false to remove the brass, silver, electrum, rubracium and platinum chests. Empty them first")
    @Config.RequiresMcRestart
    public static boolean metalChests = true;

    @Config.Comment("Gadgets, shields, lighters and utility blocks")
    @Config.RequiresMcRestart
    public static Gadgets gadgets = new Gadgets();

    @Config.Comment("Mobs added by the mod")
    @Config.RequiresMcRestart
    public static Mobs mobs = new Mobs();

    public static class Machines {
        @Config.Comment("Set to false to turn off every machine at once")
        public boolean enabled = true;
        public boolean crusher = true;
        public boolean alloyer = true;
        public boolean sublimationChamber = true;
    }

    public static class Gadgets {
        @Config.Comment("Set to false to turn off every gadget at once")
        public boolean enabled = true;
        public boolean oreDetector = true;
        public boolean electrumMagnet = true;
        public boolean etheriumGoggles = true;
        @Config.Comment("Brass Knuckles, Rubracium Gauntlet and the Thaumaturge versions")
        public boolean fistWeapons = true;
        @Config.Comment("Every shield and buckler, and the ice wall of the Ceruclase Shield")
        public boolean shields = true;
        public boolean lighters = true;
        public boolean phosphorusLamp = true;
        public boolean roadBlocks = true;
        public boolean vulcaniteTnt = true;
        public boolean potashFertilizer = true;
    }

    public static class Mobs {
        @Config.Comment("The knight that Damascus Steel armor calls for help")
        public boolean pierKnight = true;
    }

    /** Switch name behind an item, block, entity, menu or sound path; empty when no switch covers it. */
    public static String feature(String path) {
        return switch(path) {
            case "processing_machine"->"processing_machine";
            case "crusher","crusher_ambience","crusher_impact","crusher_windup"->"crusher";
            case "alloyer","alloyer_ambience","alloyer_impact","alloyer_windup"->"alloyer";
            case "sublimation_chamber","sublimation_chamber_ambience","sublimation_chamber_windup"->"sublimation_chamber";
            case "metal_chest","brass_chest","silver_chest","electrum_chest","rubracium_chest","platinum_chest"->"metal_chests";
            case "ore_detector","ore_detector_shapeless","metal_detector_beep_1","metal_detector_beep_2","metal_detector_beep_3","metal_detector_ping"->"ore_detector";
            case "electrum_magnet"->"electrum_magnet";
            case "etherium_goggles"->"etherium_goggles";
            case "brass_knuckles","rubracium_gauntlet","thaumium_knuckles","void_gauntlet"->"fist_weapons";
            case "lemurite_shield","ceruclase_shield","zinc_buckler","vulcanite_buckler","orichalcum_buckler","thaumium_buckler","void_buckler","ice_shield"->"shields";
            case "flint_and_ignatius","flint_and_vulcanite"->"lighters";
            case "phosphorus_lamp"->"phosphorus_lamp";
            case "road_block","striped_road_block"->"road_blocks";
            case "vulcanite_tnt","metallurgy_primed_tnt"->"vulcanite_tnt";
            case "potash_fertilizer"->"potash_fertilizer";
            case "pierknight"->"pier_knight";
            default->"";
        };
    }
    public static final java.util.List<String> FEATURES=java.util.List.of("crusher","alloyer","sublimation_chamber","metal_chests","ore_detector","electrum_magnet","etherium_goggles","fist_weapons","shields","lighters","phosphorus_lamp","road_blocks","vulcanite_tnt","potash_fertilizer","pier_knight");
    public static boolean on(String feature) {
        return switch(feature) {
            case "processing_machine"->on("crusher") || on("alloyer");
            case "crusher"->machines.enabled && machines.crusher;
            case "alloyer"->machines.enabled && machines.alloyer;
            case "sublimation_chamber"->machines.enabled && machines.sublimationChamber;
            case "metal_chests"->metalChests;
            case "ore_detector"->gadgets.enabled && gadgets.oreDetector;
            case "electrum_magnet"->gadgets.enabled && gadgets.electrumMagnet;
            case "etherium_goggles"->gadgets.enabled && gadgets.etheriumGoggles;
            case "fist_weapons"->gadgets.enabled && gadgets.fistWeapons;
            case "shields"->gadgets.enabled && gadgets.shields;
            case "lighters"->gadgets.enabled && gadgets.lighters;
            case "phosphorus_lamp"->gadgets.enabled && gadgets.phosphorusLamp;
            case "road_blocks"->gadgets.enabled && gadgets.roadBlocks;
            case "vulcanite_tnt"->gadgets.enabled && gadgets.vulcaniteTnt;
            case "potash_fertilizer"->gadgets.enabled && gadgets.potashFertilizer;
            case "pier_knight"->mobs.pierKnight;
            default->true;
        };
    }
}
