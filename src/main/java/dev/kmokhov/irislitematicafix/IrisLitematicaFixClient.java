package dev.kmokhov.irislitematicafix;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class IrisLitematicaFixClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("iris_litematica_fix");

    @Override
    public void onInitializeClient() {
        LOGGER.info("Iris Litematica Shader Fix active: Iris level-render state is scoped to level extraction");
    }
}
