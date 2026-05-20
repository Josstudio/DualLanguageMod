package com.josst.duallanguage;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import com.josst.duallanguage.mixin.I18nInvoker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.client.resources.language.LanguageInfo;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DualLanguageClient implements ClientModInitializer {
    public static final String MOD_ID = "dual_language";

    private static KeyMapping toggleSecondaryLanguage;
    private static boolean secondaryActive = false;
    private static int secondaryTicksRemaining = 0;
    private static int secondaryTranslationCount = 0;
    private static Language primaryLanguage = Language.getInstance();
    private static Language secondaryLanguage = Language.getInstance();

    @Override
    public void onInitializeClient() {
        DualLanguageConfig.load();
        DualLanguageConfig.save();

        toggleSecondaryLanguage = KeyMappingHelper.registerKeyMapping(
                new KeyMapping(
                        "key.dual_language.toggle_secondary",
                        InputConstants.Type.KEYSYM,
                        GLFW.GLFW_KEY_K,
                        KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"))
                )
        );

        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new SecondaryLanguageReloadListener());

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleSecondaryLanguage.consumeClick()) {
                handleLanguageKeyPress();

                if (client.player != null) {
                    Component message = secondaryActive
                            ? createSecondaryEnabledMessage()
                            : Component.translatable("message.dual_language.secondary_off");
                    client.player.sendSystemMessage(message);
                }
            }

            if (secondaryActive && DualLanguageConfig.getMode() == DualLanguageConfig.Mode.TIMER) {
                secondaryTicksRemaining--;

                if (secondaryTicksRemaining <= 0) {
                    setSecondaryActive(false);

                    if (client.player != null) {
                        client.player.sendSystemMessage(Component.translatable("message.dual_language.timer_done"));
                    }
                }
            }
        });
    }

    public static KeyMapping getToggleSecondaryLanguageKey() {
        return toggleSecondaryLanguage;
    }

    private static void handleLanguageKeyPress() {
        if (DualLanguageConfig.getMode() == DualLanguageConfig.Mode.TOGGLE) {
            setSecondaryActive(!secondaryActive);
            return;
        }

        secondaryTicksRemaining = DualLanguageConfig.getTimerSeconds() * 20;

        if (!secondaryActive) {
            setSecondaryActive(true);
        }
    }

    private static Component createSecondaryEnabledMessage() {
        if (DualLanguageConfig.getMode() == DualLanguageConfig.Mode.TIMER) {
            return Component.translatable(
                    "message.dual_language.secondary_on_timer",
                    DualLanguageConfig.getSecondaryLanguage(),
                    secondaryTranslationCount,
                    DualLanguageConfig.getTimerSeconds()
            );
        }

        return Component.translatable(
                "message.dual_language.secondary_on",
                DualLanguageConfig.getSecondaryLanguage(),
                secondaryTranslationCount
        );
    }

    private static void setSecondaryActive(boolean active) {
        if (active == secondaryActive) {
            return;
        }

        if (active) {
            primaryLanguage = Language.getInstance();
            applyLanguage(secondaryLanguage);
        } else {
            secondaryTicksRemaining = 0;
            applyLanguage(primaryLanguage);
        }

        secondaryActive = active;
    }

    private static void applyLanguage(Language language) {
        I18nInvoker.dual_language$setLanguage(language);
        Language.inject(language);
    }

    public static void reloadSecondaryLanguage() {
        Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.getResourceManager() != null) {
            new SecondaryLanguageReloadListener().onResourceManagerReload(minecraft.getResourceManager());
        }
    }

    private static final class SecondaryLanguageReloadListener implements SimpleSynchronousResourceReloadListener {
        @Override
        public Identifier getFabricId() {
            return Identifier.fromNamespaceAndPath(MOD_ID, "secondary_language");
        }

        @Override
        public void onResourceManagerReload(ResourceManager manager) {
            Map<String, String> translations = new LinkedHashMap<>();
            String configuredLanguage = DualLanguageConfig.getSecondaryLanguage();
            String fileSuffix = "/" + configuredLanguage + ".json";

            for (Resource resource : manager.listResources("lang", id -> id.getPath().endsWith(fileSuffix)).values()) {
                try (InputStream stream = resource.open()) {
                    Language.loadFromJson(stream, translations::put);
                } catch (IOException exception) {
                    throw new IllegalStateException("Could not load secondary language file for " + configuredLanguage, exception);
                }
            }

            secondaryTranslationCount = translations.size();
            secondaryLanguage = buildSecondaryLanguage(manager, configuredLanguage);

            if (secondaryActive) {
                applyLanguage(secondaryLanguage);
            }
        }

        private static ClientLanguage buildSecondaryLanguage(ResourceManager manager, String configuredLanguage) {
            Minecraft minecraft = Minecraft.getInstance();
            List<String> languageChain = new ArrayList<>();
            String primaryCode = minecraft.getLanguageManager().getSelected();

            languageChain.add(Language.DEFAULT);

            if (!Language.DEFAULT.equals(primaryCode)) {
                languageChain.add(primaryCode);
            }

            if (!languageChain.contains(configuredLanguage)) {
                languageChain.add(configuredLanguage);
            }

            LanguageInfo configuredInfo = minecraft.getLanguageManager().getLanguage(configuredLanguage);
            boolean rightToLeft = configuredInfo != null && configuredInfo.bidirectional();
            return ClientLanguage.loadFrom(manager, languageChain, rightToLeft);
        }
    }
}
