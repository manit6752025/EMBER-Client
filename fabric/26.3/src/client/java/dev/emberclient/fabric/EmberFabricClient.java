package dev.emberclient.fabric;

import net.fabricmc.api.ClientModInitializer;

/**
 * Minimal, version-native entrypoint for the Minecraft 26.3 port.
 *
 * The 26.x line uses Mojang's unobfuscated client classes and is being ported
 * independently from the Yarn-based 1.21.x adapters. This entrypoint proves
 * the loader/game compatibility without shipping the old, incompatible code.
 */
public final class EmberFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        System.getLogger("EMBER").log(
                System.Logger.Level.INFO,
                "EMBER Client 26.3 compatibility adapter loaded"
        );
    }
}
