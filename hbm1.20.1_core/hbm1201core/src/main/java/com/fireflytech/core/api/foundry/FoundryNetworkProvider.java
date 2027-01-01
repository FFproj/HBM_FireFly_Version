package com.fireflytech.core.api.foundry;

/**
 * Creates foundry networks, ported from {@code FoundryNetworkProvider}. The old provider is a
 * singleton ({@code THE_PROVIDER}); addons that need a specialised network can install their own
 * provider on the {@code FoundryNetworkManager}.
 */
@FunctionalInterface
public interface FoundryNetworkProvider {

    /** The default provider from the old mod. */
    FoundryNetworkProvider DEFAULT = FoundryNetwork::new;

    FoundryNetwork create();
}
