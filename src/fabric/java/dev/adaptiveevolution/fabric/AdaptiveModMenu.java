package dev.adaptiveevolution.fabric;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.adaptiveevolution.client.EvolutionConfigScreen;

public final class AdaptiveModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return EvolutionConfigScreen::new;
    }
}
