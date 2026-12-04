package mchorse.mappet.api.morphs;

import net.neoforged.fml.ModList;

/**
 * Safe runtime bridge for optional GeckoLib integration.
 */
public class GeckoLibCompat {
    public static final String GECKOLIB_MOD_ID = "geckolib";

    public static boolean isLoaded() {
        return ModList.get().isLoaded(GECKOLIB_MOD_ID);
    }
}
