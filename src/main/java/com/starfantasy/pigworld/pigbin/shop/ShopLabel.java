package com.starfantasy.pigworld.pigbin.shop;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.network.chat.Component;

/** Stores optional JSON text components in the catalog's existing string fields. */
public final class ShopLabel {
    private static final String COMPONENT_PREFIX = "\u0000";

    private ShopLabel() { }

    public static String read(JsonObject object, String key, String fallback) {
        JsonElement value = object.get(key);
        if (value == null || value.isJsonNull()) return fallback;
        if (value.isJsonPrimitive()) return literal(value.getAsString());
        Component component = Component.Serializer.fromJson(value);
        if (component == null) throw new IllegalArgumentException("Expected text component for " + key);
        return COMPONENT_PREFIX + Component.Serializer.toJson(component);
    }

    static String literal(String text) {
        if (text != null && text.startsWith(COMPONENT_PREFIX)) return COMPONENT_PREFIX + text;
        return text;
    }

    static Component display(String stored) {
        if (!stored.startsWith(COMPONENT_PREFIX)) return Component.literal(stored);
        String value = stored.substring(COMPONENT_PREFIX.length());
        return value.startsWith(COMPONENT_PREFIX) ? Component.literal(value) : Component.Serializer.fromJson(value);
    }
}
