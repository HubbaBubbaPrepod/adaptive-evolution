package dev.adaptiveevolution.forge;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import dev.adaptiveevolution.client.EvolutionConfigScreen;
import net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory;

@Mod("adaptive_evolution")
public final class AdaptiveEvolutionForge {
    public AdaptiveEvolutionForge() {
        if (FMLEnvironment.dist.isClient()) {
            registerClientScreen();
        }
    }

    private static void registerClientScreen() {
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenFactory.class,
                () -> new ConfigScreenFactory(EvolutionConfigScreen::new));
    }
}
