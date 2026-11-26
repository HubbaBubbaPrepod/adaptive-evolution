package dev.adaptiveevolution;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;
import java.util.Properties;

/** Installation defaults; explicit settings stored in a world take precedence. */
public final class EvolutionDefaults {
    private static final Path FILE = Path.of("config", "adaptive-evolution.properties");
    private static volatile Map<EvolutionState.Feature, Boolean> values = load();

    private EvolutionDefaults() {}

    public static boolean enabled(EvolutionState.Feature feature) {
        return values.getOrDefault(feature, true);
    }

    public static void save(Map<EvolutionState.Feature, Boolean> changes) throws IOException {
        Files.createDirectories(FILE.getParent());
        Properties settings = new Properties();
        changes.forEach((feature, enabled) -> settings.setProperty(feature.key(), enabled.toString()));
        Path temp = Files.createTempFile(FILE.getParent(), "adaptive-evolution-", ".tmp");
        try {
            try (var stream = Files.newOutputStream(temp)) {
                settings.store(stream, "Adaptive Evolution defaults");
            }
            Files.move(temp, FILE, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            values = Map.copyOf(changes);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private static Map<EvolutionState.Feature, Boolean> load() {
        Properties settings = new Properties();
        if (Files.isRegularFile(FILE)) {
            try (var stream = Files.newInputStream(FILE)) {
                settings.load(stream);
            } catch (IOException | IllegalArgumentException exception) {
                System.getLogger(EvolutionDefaults.class.getName()).log(System.Logger.Level.WARNING,
                        "Could not load Adaptive Evolution defaults", exception);
            }
        }
        Map<EvolutionState.Feature, Boolean> result = new EnumMap<>(EvolutionState.Feature.class);
        for (var feature : EvolutionState.Feature.values()) {
            result.put(feature, !"false".equalsIgnoreCase(settings.getProperty(feature.key())));
        }
        return Map.copyOf(result);
    }
}
