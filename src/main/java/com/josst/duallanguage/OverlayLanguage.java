package com.josst.duallanguage;

import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;
import java.util.Map;

public final class OverlayLanguage extends Language {
    private final Language fallback;
    private final Map<String, String> translations;

    public OverlayLanguage(Language fallback, Map<String, String> translations) {
        this.fallback = fallback;
        this.translations = Map.copyOf(translations);
    }

    public static OverlayLanguage empty(Language fallback) {
        return new OverlayLanguage(fallback, Map.of());
    }

    public OverlayLanguage withFallback(Language newFallback) {
        return new OverlayLanguage(newFallback, this.translations);
    }

    @Override
    public String getOrDefault(String key, String fallbackValue) {
        String translation = this.translations.get(key);
        return translation != null ? translation : this.fallback.getOrDefault(key, fallbackValue);
    }

    @Override
    public boolean has(String key) {
        return this.translations.containsKey(key) || this.fallback.has(key);
    }

    @Override
    public boolean isDefaultRightToLeft() {
        return this.fallback.isDefaultRightToLeft();
    }

    @Override
    public FormattedCharSequence getVisualOrder(FormattedText text) {
        return this.fallback.getVisualOrder(text);
    }

    @Override
    public List<FormattedCharSequence> getVisualOrder(List<FormattedText> texts) {
        return this.fallback.getVisualOrder(texts);
    }
}
