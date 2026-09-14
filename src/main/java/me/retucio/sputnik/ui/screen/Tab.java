package me.retucio.sputnik.ui.screen;

import me.retucio.sputnik.util.I18nUtil;


public enum Tab {

    MODULES("módulos"),
    HUD("hud"),
    PROFILES("perfiles"),
    MACROS("macros"),
    FRIENDS("amigos");

    private final String name;

    Tab(String name) {
        this.name = name;
    }

    public String getDisplayName() {
        return I18nUtil.orElse("sputnik.ui.tab." + name().toLowerCase(), name);
    }

    @Override
    public String toString() {
        return name;
    }
}
