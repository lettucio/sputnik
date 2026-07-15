package me.retucio.sputnik.module.setting;

import me.retucio.sputnik.module.Module;
import me.retucio.sputnik.util.I18nUtil;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;


public class SettingGroup implements Iterable<Setting<?>> {

    private Module module;
    private String name;
    private boolean extended;

    // si es null se deriva del módulo + nombre; los grupos comunes la fijan para compartir texto
    private String translationKey = null;

    final List<Setting<?>> settings = new ArrayList<>(1);

    public SettingGroup(String name, boolean extended) {
        this.name = name;
        this.extended = extended;
    }

    public SettingGroup(String name, boolean extended, String translationKey) {
        this(name, extended);
        this.translationKey = translationKey;
    }

    @Override
    public @NotNull Iterator<Setting<?>> iterator() {
        return settings.iterator();
    }

    public <S extends Setting<?>> S add(S setting) {
        setting.setSg(this);
        settings.add(setting);
        return setting;
    }

    @SafeVarargs
    public final <S extends Setting<?>> void addAll(S... ss) {
        for (S s : ss) {
            add(s);
        }
    }

    // busca por nombre interno, no por el traducido
    public Setting<?> getSetting(String name) {
        for (Setting<?> setting : this)
            if (setting.getTrueName().equals(name))
                return setting;

        return null;
    }

    public List<Setting<?>> getSettings() {
        return settings;
    }

    // nombre visible, traducido. los grupos no se guardan en la config., pero la clave se
    // deriva igual que en Setting para que el lang siga un solo patrón
    public String getName() {
        return I18nUtil.orElse(getTranslationKey(), name);
    }

    public String getTranslationKey() {
        if (translationKey != null) return translationKey;
        return (module != null)
                ? "sputnik.group." + I18nUtil.slug(module.getName()) + "." + I18nUtil.slug(name)
                : "sputnik.group." + I18nUtil.slug(name);
    }

    public String getTrueName() { return name; }

    public void setName(String name) { this.name = name; }

    public boolean isExtended() {
        return extended;
    }

    public void setExtended(boolean extended) {
        this.extended = extended;
    }

    public Module getModule() {
        return module;
    }

    public void setModule(Module module) {
        this.module = module;
    }
}
