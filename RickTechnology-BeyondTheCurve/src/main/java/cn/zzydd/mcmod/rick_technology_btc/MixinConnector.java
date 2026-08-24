package cn.zzydd.mcmod.rick_technology_btc;

import org.spongepowered.asm.mixin.Mixins;
import org.spongepowered.asm.mixin.connect.IMixinConnector;

/**
 * Forge 1.20.1 registers mixin configs through the MixinConnector mechanism:
 * Mixin's platform agent reads the {@code MixinConnector} attribute from the
 * mod container's manifest during the modlauncher inject phase (long before the
 * game registry freeze), then invokes {@link #connect()}. Registering the config
 * in the @Mod constructor is too late: the registry freeze loads classes such as
 * ChunkStatus before mod construction, and Mixin refuses to target already
 * loaded classes.
 *
 * The manifest attribute is supplied both in the production jar
 * (build.gradle jar.manifest) and in the dev resources
 * (META-INF/MANIFEST.MF) so development runs register it identically.
 */
public final class MixinConnector implements IMixinConnector {
    @Override
    public void connect() {
        Mixins.addConfiguration("rick_technology_btc.mixins.json");
    }
}
