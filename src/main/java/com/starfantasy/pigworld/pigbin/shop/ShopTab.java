package com.starfantasy.pigworld.pigbin.shop;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.network.chat.Component;

public final class ShopTab {
    private final String id;
    private final String name;
    private final Component label;
    private final List<ShopEntry> entries;

    public ShopTab(String id, String name, List<ShopEntry> entries) {
        this.id = id;
        this.name = name;
        this.label = ShopLabel.display(name);
        this.entries = Collections.unmodifiableList(new ArrayList<>(entries));
    }

    public String id() {
        return id;
    }

    public String name() {
        return name;
    }

    public Component label() {
        return label;
    }

    public List<ShopEntry> entries() {
        return entries;
    }
}
