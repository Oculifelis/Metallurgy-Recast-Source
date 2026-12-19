package it.hurts.metallurgy_reforged.config;
/** Restart-scoped switches for native optional resource conditions. */
public final class IntegrationFlags {
    public static boolean enabled(String integration) {return switch(integration) {
        case "tetra"->GeneralConfig.tetraIntegration;case "silentgear"->GeneralConfig.silentGearIntegration&&GeneralConfig.silentGemsIntegration;
        case "tconstruct"->GeneralConfig.tiCIntegration;case "conarm"->GeneralConfig.conarmIntegration;
        case "industrialforegoing"->GeneralConfig.inForegoingIntegration;case "projecte"->GeneralConfig.projectEIntegration;
        case "spartanweaponry"->GeneralConfig.spartanWeaponryIntegration;
        case "throwing_disc"->GeneralConfig.throwingDiscIntegration;case "trulymodular"->GeneralConfig.trulyModularIntegration;
        case "thaumaturge"->GeneralConfig.thaumaturgeIntegration;
        case "thaumaturge_unify"->GeneralConfig.thaumaturgeIntegration&&GeneralConfig.thaumaturgeUnifyMetals;
        case "hephaestus"->GeneralConfig.hephaestusIntegration&&GeneralConfig.tiCIntegration;
        case "casters_gauntlet"->GeneralConfig.castersGauntletIntegration&&GeneralConfig.thaumaturgeIntegration;
        case "immersiveengineering"->GeneralConfig.immersiveEngineeringIntegration;
        case "enderio"->GeneralConfig.enderIOIntegration;case "mekanism"->GeneralConfig.mekanismIntegration;
        case "thermal_expansion"->GeneralConfig.thermalIntegration;case "jei"->GeneralConfig.jeiIntegration;
        case "chisel"->true;default->false;
    };}
    private IntegrationFlags() {}
}
