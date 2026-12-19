package it.hurts.metallurgy_reforged.compat;

import it.hurts.metallurgy_reforged.config.FeaturesConfig;

/** Tells Patchouli which features are on, so the handbook leaves out pages about the ones that are off. */
public final class HandbookFlags {
    /** Call only when Patchouli is loaded. */
    public static void apply() {
        try {
            Object api=Class.forName("vazkii.patchouli.api.PatchouliAPI").getMethod("get").invoke(null);
            var set=Class.forName("vazkii.patchouli.api.PatchouliAPI$IPatchouliAPI").getMethod("setConfigFlag",String.class,boolean.class);
            for(String feature:FeaturesConfig.FEATURES) set.invoke(api,"metallurgy:"+feature,FeaturesConfig.on(feature));
        } catch(ReflectiveOperationException error) {
            org.apache.logging.log4j.LogManager.getLogger("metallurgy").warn("Could not set the handbook page flags",error);
        }
    }
    private HandbookFlags() {}
}
