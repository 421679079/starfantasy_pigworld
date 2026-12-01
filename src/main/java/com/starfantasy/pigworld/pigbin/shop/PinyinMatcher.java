package com.starfantasy.pigworld.pigbin.shop;

import com.ibm.icu.text.Transliterator;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class PinyinMatcher {
    private static final Method JECHARACTERS = findJecharacters();
    private static final Map<String, String[]> CACHE = new LinkedHashMap<>(128, 0.75F, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, String[]> entry) { return size() > 2048; }
    };
    private static Transliterator transliterator;

    private PinyinMatcher() { }

    public static synchronized boolean contains(String text, String query) {
        text = text.toLowerCase(Locale.ROOT);
        query = query.toLowerCase(Locale.ROOT);
        if (text.contains(query)) return true;
        if (JECHARACTERS != null) {
            try {
                if (Boolean.TRUE.equals(JECHARACTERS.invoke(null, text, query))) return true;
            } catch (ReflectiveOperationException | LinkageError ignored) {
                // Fall back to ICU when the JECharacters API is unavailable.
            }
        }
        if (!query.matches("[a-z]+")) return false;
        String[] spellings = CACHE.computeIfAbsent(text, PinyinMatcher::spellings);
        return spellings[0].contains(query) || spellings[1].contains(query);
    }

    private static String[] spellings(String text) {
        if (transliterator == null) transliterator = Transliterator.getInstance("Han-Latin; NFD; [:Nonspacing Mark:] Remove; NFC; Lower");
        String converted = transliterator.transliterate(text);
        StringBuilder initials = new StringBuilder();
        for (String syllable : converted.split("[^a-z0-9]+")) {
            if (!syllable.isEmpty()) initials.append(syllable.charAt(0));
        }
        return new String[]{converted.replaceAll("[^a-z0-9]", ""), initials.toString()};
    }

    private static Method findJecharacters() {
        try { return Class.forName("me.towdium.jecharacters.utils.Match").getMethod("contains", String.class, CharSequence.class); }
        catch (ReflectiveOperationException | LinkageError ignored) { return null; }
    }
}
