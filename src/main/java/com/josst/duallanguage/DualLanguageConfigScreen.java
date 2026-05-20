package com.josst.duallanguage;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class DualLanguageConfigScreen extends Screen {
    private final Screen parent;
    private EditBox secondaryLanguage;
    private Button modeButton;
    private Button keyButton;
    private EditBox timerSeconds;
    private DualLanguageConfig.Mode selectedMode;
    private boolean waitingForKey;

    public DualLanguageConfigScreen(Screen parent) {
        super(Component.translatable("screen.dual_language.config"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int top = this.height / 2 - 125;
        this.selectedMode = DualLanguageConfig.getMode();

        this.addRenderableWidget(new StringWidget(
                centerX - 100,
                top,
                200,
                20,
                Component.translatable("screen.dual_language.config"),
                this.font
        ));

        this.addRenderableWidget(new StringWidget(
                centerX - 100,
                top + 32,
                200,
                20,
                Component.translatable("option.dual_language.secondary_language"),
                this.font
        ));

        this.secondaryLanguage = new EditBox(
                this.font,
                centerX - 100,
                top + 54,
                200,
                20,
                Component.translatable("option.dual_language.secondary_language")
        );
        this.secondaryLanguage.setMaxLength(16);
        this.secondaryLanguage.setValue(DualLanguageConfig.getSecondaryLanguage());
        this.secondaryLanguage.setHint(Component.literal("es_mx"));
        this.addRenderableWidget(this.secondaryLanguage);

        this.addRenderableWidget(new StringWidget(
                centerX - 100,
                top + 82,
                200,
                20,
                Component.translatable("option.dual_language.mode"),
                this.font
        ));

        this.modeButton = Button.builder(createModeMessage(), button -> {
            this.selectedMode = this.selectedMode == DualLanguageConfig.Mode.TOGGLE
                    ? DualLanguageConfig.Mode.TIMER
                    : DualLanguageConfig.Mode.TOGGLE;
            button.setMessage(createModeMessage());
        }).bounds(centerX - 100, top + 104, 200, 20).build();
        this.addRenderableWidget(this.modeButton);

        this.addRenderableWidget(new StringWidget(
                centerX - 100,
                top + 132,
                200,
                20,
                Component.translatable("option.dual_language.timer_seconds"),
                this.font
        ));

        this.timerSeconds = new EditBox(
                this.font,
                centerX - 100,
                top + 154,
                200,
                20,
                Component.translatable("option.dual_language.timer_seconds")
        );
        this.timerSeconds.setMaxLength(3);
        this.timerSeconds.setValue(Integer.toString(DualLanguageConfig.getTimerSeconds()));
        this.timerSeconds.setHint(Component.literal("1-300"));
        this.timerSeconds.setResponder(this::sanitizeTimerInput);
        this.addRenderableWidget(this.timerSeconds);

        this.addRenderableWidget(new StringWidget(
                centerX - 100,
                top + 182,
                200,
                20,
                Component.translatable("option.dual_language.key"),
                this.font
        ));

        this.keyButton = Button.builder(createKeyMessage(), button -> {
            this.waitingForKey = true;
            button.setMessage(Component.translatable("option.dual_language.key.waiting"));
        }).bounds(centerX - 100, top + 204, 98, 20).build();
        this.addRenderableWidget(this.keyButton);

        this.addRenderableWidget(Button.builder(Component.translatable("option.dual_language.controls"), button -> {
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.setScreen(new KeyBindsScreen(this, minecraft.options));
        }).bounds(centerX + 2, top + 204, 98, 20).build());

        this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> {
            DualLanguageConfig.setSecondaryLanguage(this.secondaryLanguage.getValue());
            DualLanguageConfig.setMode(this.selectedMode);
            DualLanguageConfig.setTimerSeconds(parseTimerSeconds());
            DualLanguageConfig.save();
            DualLanguageClient.reloadSecondaryLanguage();
            Minecraft.getInstance().setScreen(this.parent);
        }).bounds(centerX - 100, top + 240, 98, 20).build());

        this.addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), button -> {
            Minecraft.getInstance().setScreen(this.parent);
        }).bounds(centerX + 2, top + 240, 98, 20).build());

        this.setInitialFocus(this.secondaryLanguage);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.waitingForKey) {
            KeyMapping keyMapping = DualLanguageClient.getToggleSecondaryLanguageKey();

            if (keyMapping != null) {
                keyMapping.setKey(event.isEscape() ? InputConstants.UNKNOWN : InputConstants.getKey(event));
                saveKeyMappings();
            }

            this.waitingForKey = false;
            this.keyButton.setMessage(createKeyMessage());
            return true;
        }

        return super.keyPressed(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (this.waitingForKey) {
            KeyMapping keyMapping = DualLanguageClient.getToggleSecondaryLanguageKey();

            if (keyMapping != null) {
                keyMapping.setKey(InputConstants.Type.MOUSE.getOrCreate(event.button()));
                saveKeyMappings();
            }

            this.waitingForKey = false;
            this.keyButton.setMessage(createKeyMessage());
            return true;
        }

        return super.mouseClicked(event, doubleClick);
    }

    private Component createModeMessage() {
        return Component.translatable(
                "option.dual_language.mode.value",
                Component.translatable(this.selectedMode.label().translationKey())
        );
    }

    private Component createKeyMessage() {
        KeyMapping keyMapping = DualLanguageClient.getToggleSecondaryLanguageKey();

        if (keyMapping == null) {
            return Component.translatable("option.dual_language.key.unavailable");
        }

        return Component.translatable(
                "option.dual_language.key.value",
                keyMapping.getTranslatedKeyMessage()
        );
    }

    private static void saveKeyMappings() {
        KeyMapping.resetMapping();
        Minecraft.getInstance().options.save();
    }

    private void sanitizeTimerInput(String value) {
        String numbersOnly = value.replaceAll("[^0-9]", "");

        if (!numbersOnly.equals(value)) {
            this.timerSeconds.setValue(numbersOnly);
        }
    }

    private int parseTimerSeconds() {
        try {
            return Integer.parseInt(this.timerSeconds.getValue());
        } catch (NumberFormatException exception) {
            return DualLanguageConfig.getTimerSeconds();
        }
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(this.parent);
    }
}
