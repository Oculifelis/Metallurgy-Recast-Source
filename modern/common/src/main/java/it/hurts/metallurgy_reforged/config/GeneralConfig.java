/*==============================================================================
 = Class: GeneralConfig
 = This class is part of Metallurgy 4: Reforged
 = Complete source code is available at https://github.com/Davoleo/Metallurgy-4-Reforged
 = This code is licensed under GNU GPLv3
 = Authors: Davoleo, ItHurtsLikeHell, PierKnight100
 = Copyright (c) 2018-2021.
 =============================================================================*/

package it.hurts.metallurgy_reforged.config;

import it.hurts.metallurgy_reforged.Metallurgy;

@Config.LangKey("config.metallurgy.category.general")
@Config(modid = "metallurgy", name = "metallurgy_reforged/general")
public class GeneralConfig {

    @Config.Name("Tetra Integration")
    @Config.Comment("Enable native Tetra materials when a supported Tetra version is installed")
    @Config.RequiresMcRestart
    public static boolean tetraIntegration = true;

    @Config.Name("Thaumaturge Integration")
    @Config.Comment("Enable aspects, wand caps, clusters and other Thaumaturge content when Thaumaturge is installed")
    @Config.RequiresMcRestart
    public static boolean thaumaturgeIntegration = true;

    @Config.Name("Unify Metals Shared With Thaumaturge")
    @Config.Comment("When Thaumaturge is installed, metals both mods have (brass, quicksilver) are made only Thaumaturge's way, so there is one item, not two")
    @Config.RequiresMcRestart
    public static boolean thaumaturgeUnifyMetals = true;

    @Config.Name("Thaumaturge Recipe Swap: Fancy Amulet")
    @Config.Comment("When Thaumaturge is installed, the Fancy Amulet takes Midasium instead of a diamond")
    @Config.RequiresMcRestart
    public static boolean thaumaturgeSwapFancyAmulet = true;

    @Config.Name("Thaumaturge Recipe Swap: Fancy Ring")
    @Config.Comment("When Thaumaturge is installed, the Fancy Ring takes Platinum instead of a diamond")
    @Config.RequiresMcRestart
    public static boolean thaumaturgeSwapFancyRing = true;

    @Config.Name("Thaumaturge Recipe Swap: Fancy Girdle")
    @Config.Comment("When Thaumaturge is installed, the Fancy Girdle takes Midasium instead of a diamond")
    @Config.RequiresMcRestart
    public static boolean thaumaturgeSwapFancyGirdle = true;

    @Config.Name("Thaumaturge Recipe Swap: Recharge Pedestal")
    @Config.Comment("When Thaumaturge is installed, the Recharge Pedestal takes Orichalcum instead of a diamond")
    @Config.RequiresMcRestart
    public static boolean thaumaturgeSwapRechargePedestal = true;

    @Config.Name("Thaumaturge Recipe Swap: Bellows")
    @Config.Comment("When Thaumaturge is installed, Thaumaturge's Bellows take Steel instead of iron")
    @Config.RequiresMcRestart
    public static boolean thaumaturgeSwapBellows = true;

    @Config.Name("Thaumaturge Recipe Swap: Golem Fetter")
    @Config.Comment("When Thaumaturge is installed, the Golem Fetter takes Steel instead of iron")
    @Config.RequiresMcRestart
    public static boolean thaumaturgeSwapGolemFetter = true;

	@Config.Name("Road Speed Multiplier")
	@Config.Comment("Set the road speed multiplier")
	@Config.RangeDouble(min = 1)
	public static double roadSpeed = 1.50D;

	@Config.Name("Tinkers' Construct integration")
	@Config.Comment("Set to false to disable Tinkers' Construct Integration")
	public static boolean tiCIntegration = true;

	@Config.Name("Tinkers' Materials Blacklist")
	@Config.Comment("Add a material in this array to blacklist it during game boot - material name format is \"snake_case\" (e.g. 'osmium' or 'damascus_steel')")
	@Config.RequiresMcRestart
	public static String[] tinkerMaterialsBlacklist = new String[]{ };

	@Config.Name("Disable Construct's Armory integration")
	@Config.Comment("Set to false to disable Construct's Armory Integration")
	public static boolean conarmIntegration = true;

	@Config.Name("Industrial Foregoing integration")
	@Config.Comment("Set to false to disable Industrial Foregoing integration")
	public static boolean inForegoingIntegration = true;

	@Config.Name("ProjectE Integration")
	@Config.Comment("Set to false to disable default EMC values (ProjectE)")
	public static boolean projectEIntegration = true;

	@Config.Name("Enable Duplication Trait")
	@Config.Comment("When set to true the duplication trait from tinker integration is enabled")
	public static boolean enableDuplicationTrait = true;

	@Config.Name("Should Tool be repairable in Anvil")
	@Config.Comment("Set this to true to be able to repair tools in Vanilla Anvil")
	public static boolean enableAnvilToolRepair = true;

	@Config.Name("Should Armor be repairable in Anvil")
	@Config.Comment("Set this to true to enable the possibility to repair armors in Vanilla Anvil")
	public static boolean enableAnvilArmorRepair = true;

	@Config.Name("Enable Ore Particles")
	@Config.Comment("Set this to true to enable ore particles (Particles that are bigger depending on the harvest tier of the ore) [default: false]")
	public static boolean enableOreParticles = true;

	@Config.Name("Should High Tier Ore emit light")
	@Config.Comment("Ore blocks with a harvest level of 5 or more give off light level 5")
	@Config.RequiresWorldRestart
	public static boolean enableOreLight = true;

	@Config.Name("OreDict Crusher Recipes")
	@Config.Comment("When set to true the mod will load new recipes from the OreDictionary (this could cause some incompatibility issues when removing recipes with CraftTweaker disable this if you see that some recipes are not being removed)")
	@Config.RequiresMcRestart
	public static boolean enableOreDictCrusherRecipes = true;

	@Config.Name("Enable Custom Materials Stats Configuration file")
	@Config.Comment("Loads the `material.json` file in the config folder that allows players to edit any material stat in the mod and to disable specific metals")
	@Config.RequiresMcRestart
	public static boolean enableCustomMaterialStatsConfig = false;

	@Config.Name("Enable EnderIO alloying recipes xml file")
	@Config.Comment("Loads the `metallurgy_enderio_alloys.xml` file in the config folder that allows players to edit alloy recipes that you can make in the Alloy Smelter from EnderIO")
	@Config.RequiresMcRestart
	public static boolean enableEnderIOAlloyConfig = false;

	@Deprecated
	@Config.Ignore
	@Config.Name("Enable Metallurgy Tweaks Scripts replacing")
	@Config.Comment("Loads the scripts from the jar and copies them into CraftTweakers scripts folder, this option should be enabled to receive updates for Metallurgy Tweaks, but may be disabled if you want to tweak Metallurgy Tweaks config file without it getting replaced")
	public static boolean enableMetallurgyTweaksUpdateReplace = true;

	@Config.Name("Mob that can spawn equipped")
	@Config.Comment("A list of mob ids that can spawn with metallurgy armor and/or tools")
	public static String[] mobsThatCanHaveEquipment = {
			"minecraft:zombie",
			"minecraft:skeleton",
			"minecraft:wither_skeleton",
			"minecraft:stray",
			"minecraft:husk"
	};

	@Config.Name("Metal equipment spawn blacklist")
	@Config.Comment("A list of metals which cannot be equipped by mobs. \n Metal names must be written in snake case.")
	public static String[] metalsThatCannotBeEquipped = {};

	@Config.Name("Hide Stats Tooltip [Tools & Armor]")
	@Config.Comment("Hides extra stats information that is usually displayed when you hold the shift key down when hovering over armor and tools")
	public static boolean hideStatsTooltip = false;

	@Config.Name("Metal Colored Tooltip Borders for metal items")
	@Config.Comment("Disabling this option will prevent modification to tooltip borders for metal items (useful when the modpack has another system to modify tooltips that conflicts with Metallurgy or hinders the consistency of modpack tooltips).")
	public static boolean metalColoredTooltipBorders = true;

	@Config.Name("Silent's Gems Integration")
	@Config.Comment("Set to false to disable Silent's Gems integration")
	public static boolean silentGemsIntegration = true;

	@Config.Name("Spartan Weaponry Integration")
	@Config.Comment("Set to false to disable Spartan Weaponry integration (WARNING: integration items use up a lot of IDs!)")
	public static boolean spartanWeaponryIntegration = true;

	@Config.Name("Silent Gear Integration")
	@Config.Comment("Set to false to disable the Silent Gear materials. The older Silent's Gems switch also turns them off")
	@Config.RequiresMcRestart
	public static boolean silentGearIntegration = true;

	@Config.Name("Hephaestus Integration")
	@Config.Comment("Set to false to disable the Hephaestus materials and casting. The Tinkers' Construct switch also turns them off")
	@Config.RequiresMcRestart
	public static boolean hephaestusIntegration = true;

	@Config.Name("Caster's Gauntlet Integration")
	@Config.Comment("Set to false to disable the Caster's Gauntlet parts. The Thaumaturge switch also turns them off")
	@Config.RequiresMcRestart
	public static boolean castersGauntletIntegration = true;

	@Config.Name("Immersive Engineering Integration")
	@Config.Comment("Set to false to stop the External Heater from heating Metallurgy machines")
	@Config.RequiresMcRestart
	public static boolean immersiveEngineeringIntegration = true;

	@Config.Name("Ender IO Integration")
	@Config.Comment("Set to false to disable the Ender IO alloy smelting and grinding recipes")
	@Config.RequiresMcRestart
	public static boolean enderIOIntegration = true;

	@Config.Name("Mekanism Integration")
	@Config.Comment("Set to false to disable the Mekanism recipes")
	@Config.RequiresMcRestart
	public static boolean mekanismIntegration = true;

	@Config.Name("Thermal Integration")
	@Config.Comment("Set to false to disable the Thermal machine recipes")
	@Config.RequiresMcRestart
	public static boolean thermalIntegration = true;

	@Config.Name("JEI Integration")
	@Config.Comment("Set to false to hide the machine recipe pages in Just Enough Items")
	@Config.RequiresMcRestart
	public static boolean jeiIntegration = true;

	@Config.Name("Throwing Disc Integration")
	@Config.Comment("Set to false to disable the Metallurgy discs for Throwing Disc")
	@Config.RequiresMcRestart
	public static boolean throwingDiscIntegration = true;

	@Config.Name("Truly Modular Integration")
	@Config.Comment("Set to false to disable the Metallurgy materials for Truly Modular")
	@Config.RequiresMcRestart
	public static boolean trulyModularIntegration = true;

	@Config.Name("Vanilla Copper Textures")
	@Config.Comment("Minecraft 26 and newer only: gives vanilla copper tools and armor the Metallurgy copper look")
	@Config.RequiresMcRestart
	public static boolean vanillaCopperTextures = true;

	// Runtime loading is handled by ConfigFiles; original field names remain stable.
	

}
