package com.josst.duallanguage;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

public final class DualLanguageConfig {
    private static final String FILE_NAME = "dual_language.properties";
    private static final String SECONDARY_LANGUAGE_KEY = "secondary_language";
    private static final String MODE_KEY = "mode";
    private static final String TIMER_SECONDS_KEY = "timer_seconds";
    private static final String DEFAULT_SECONDARY_LANGUAGE = "es_mx";
    private static final Mode DEFAULT_MODE = Mode.TOGGLE;
    private static final int DEFAULT_TIMER_SECONDS = 30;
    public static final int MAX_TIMER_SECONDS = 300;

    private static String secondaryLanguage = DEFAULT_SECONDARY_LANGUAGE;
    private static Mode mode = DEFAULT_MODE;
    private static int timerSeconds = DEFAULT_TIMER_SECONDS;

    private DualLanguageConfig() {
    }

    public static void load() {
        Path path = getPath();
        Properties properties = new Properties();

        if (Files.exists(path)) {
            try (InputStream stream = Files.newInputStream(path)) {
                properties.load(stream);
            } catch (IOException exception) {
                throw new IllegalStateException("Could not load Dual Language config", exception);
            }
        }

        secondaryLanguage = normalize(properties.getProperty(SECONDARY_LANGUAGE_KEY, DEFAULT_SECONDARY_LANGUAGE));
        mode = Mode.fromConfig(properties.getProperty(MODE_KEY, DEFAULT_MODE.configValue));
        timerSeconds = clampTimerSeconds(properties.getProperty(TIMER_SECONDS_KEY));
    }

    public static void save() {
        Path path = getPath();
        Properties properties = new Properties();
        properties.setProperty(SECONDARY_LANGUAGE_KEY, secondaryLanguage);
        properties.setProperty(MODE_KEY, mode.configValue);
        properties.setProperty(TIMER_SECONDS_KEY, Integer.toString(timerSeconds));

        try {
            Files.createDirectories(path.getParent());

            try (OutputStream stream = Files.newOutputStream(path)) {
                properties.store(stream, "Dual Language configuration");
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Could not save Dual Language config", exception);
        }
    }

    public static String getSecondaryLanguage() {
        return secondaryLanguage;
    }

    public static void setSecondaryLanguage(String language) {
        secondaryLanguage = normalize(language);
    }

    public static Mode getMode() {
        return mode;
    }

    public static void setMode(Mode selectedMode) {
        mode = selectedMode == null ? DEFAULT_MODE : selectedMode;
    }

    public static int getTimerSeconds() {
        return timerSeconds;
    }

    public static void setTimerSeconds(int seconds) {
        timerSeconds = clampTimerSeconds(seconds);
    }

    public static Mode nextMode() {
        mode = mode == Mode.TOGGLE ? Mode.TIMER : Mode.TOGGLE;
        return mode;
    }

    private static String normalize(String language) {
        String normalized = language == null ? "" : language.trim().toLowerCase(Locale.ROOT).replace('-', '_');
        return normalized.isBlank() ? DEFAULT_SECONDARY_LANGUAGE : normalized;
    }

    private static int clampTimerSeconds(String value) {
        try {
            return clampTimerSeconds(Integer.parseInt(value));
        } catch (NumberFormatException exception) {
            return DEFAULT_TIMER_SECONDS;
        }
    }

    private static int clampTimerSeconds(int seconds) {
        return Math.max(1, Math.min(MAX_TIMER_SECONDS, seconds));
    }

    private static Path getPath() {
        return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
    }

    public enum Mode {
        TOGGLE("toggle"),
        TIMER("timer");

        private final String configValue;

        Mode(String configValue) {
            this.configValue = configValue;
        }

        public ComponentLabel label() {
            return this == TOGGLE ? ComponentLabel.TOGGLE : ComponentLabel.TIMER;
        }

        private static Mode fromConfig(String value) {
            for (Mode candidate : values()) {
                if (candidate.configValue.equalsIgnoreCase(value)) {
                    return candidate;
                }
            }

            return DEFAULT_MODE;
        }
    }

    public enum ComponentLabel {
        TOGGLE("option.dual_language.mode.toggle"),
        TIMER("option.dual_language.mode.timer");

        private final String translationKey;

        ComponentLabel(String translationKey) {
            this.translationKey = translationKey;
        }

        public String translationKey() {
            return this.translationKey;
        }
    }
}
