package xyz.sirsnaryo.fancyhologramsfabric;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class FancyHologramsFabric implements ModInitializer {
    public static final String MOD_ID = "fancyhologramsfabric";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register(HologramCommands::register);
        HologramPages.register();
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> LOGGER.info("FancyHolograms (Fabric) disabled"));
        LOGGER.info("FancyHolograms (Fabric) enabled");
    }
}
