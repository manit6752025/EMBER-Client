package dev.emberclient.fabric;

import net.fabricmc.api.ClientModInitializer;

/**
 * Version-native entrypoint for Minecraft 1.21.10.
 *
 * The full client UI/HUD/module layer is not yet ported from the 1.21.8 adapter.
 * This independent build proves the Fabric loader and Minecraft target without
 * packaging source code that does not compile or run on this version.
 */
public final class EmberFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        System.getLogger("EMBER").log(
                System.Logger.Level.INFO,
                "EMBER Client 1.21.10 compatibility adapter loaded; advanced modules are being ported."
        );
    }
}
