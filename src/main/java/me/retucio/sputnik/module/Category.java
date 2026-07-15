package me.retucio.sputnik.module;

import me.retucio.sputnik.util.I18nUtil;

public enum Category {

    COMBAT("combate"),
    PLAYER("jugador"),
    MOVEMENT("movimiento"),

    WORLD("mundo"),

    CAMERA("cámara"),
    RENDER("renderizado"),

    NETWORK("red"),
    INVENTORY("inventario"),

    CLIENT("cliente"),
    MISC("misc.");

    private final String name;
    Category(String name) { this.name = name; }

    // OJO: toString() es la clave de la config. (ConfigManager#applyExtendablePanel guarda los
    // marcos por categoría). no se traduce; para mostrarla usar getDisplayName()
    @Override public String toString() { return name; }

    public String getDisplayName() {
        return I18nUtil.orElse("sputnik.category." + I18nUtil.slug(name), name);
    }
}
