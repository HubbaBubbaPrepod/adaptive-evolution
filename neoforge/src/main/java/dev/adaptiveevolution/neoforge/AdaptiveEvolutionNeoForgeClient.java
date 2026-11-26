package dev.adaptiveevolution.neoforge;

import dev.adaptiveevolution.client.EvolutionConfigScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = "adaptive_evolution", dist = Dist.CLIENT)
public final class AdaptiveEvolutionNeoForgeClient {
    public AdaptiveEvolutionNeoForgeClient(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> new EvolutionConfigScreen(parent));
    }
}
