package me.retucio.sputnik.module.setting;

import me.retucio.sputnik.Sputnik;
import me.retucio.sputnik.event.sputnik.UpdateSettingEvent;
import me.retucio.sputnik.module.Module;
import me.retucio.sputnik.util.I18nUtil;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

// base para los tipos de ajustes
public abstract class Setting<T> {

    // OJO: `name` es la clave de la config. (ver ConfigManager#getSettingKey). nunca se muestra
    // ni se traduce; cambiarlo resetea el ajuste a todos los usuarios. lo que se ve es getName().
    protected final String name;
    protected final String description;

    // si es null se deriva del módulo + nombre. los ajustes comunes a todos los módulos
    // la fijan a mano para compartir una sola entrada en el lang.
    protected String translationKey = null;
    private String derivedKey = null;

    protected T value;
    protected T defaultValue;

    protected Consumer<T> updateListener;

    protected BooleanSupplier visibilityCondition = null;
    protected boolean visible = true;
    protected boolean searchMatch = true;

    protected SettingGroup sg;

    protected Setting(String name, String description, T defaultValue) {
        this.name = name;
        this.description = description;
        this.value = defaultValue;
        this.defaultValue = defaultValue;
    }

    public boolean isVisible() {
        if (visibilityCondition != null) {
            return visibilityCondition.getAsBoolean();
        }
        return visible;
    }

    public void visibility(boolean visible) {
        this.visible = visible;
        this.visibilityCondition = null;
    }

    @SuppressWarnings("unchecked")
    public <S extends Setting<T>> S visibility(BooleanSupplier condition) {
        this.visibilityCondition = condition;
        return (S) this;
    }

    // fija la clave a mano en vez de derivarla, para compartir texto entre módulos
    @SuppressWarnings("unchecked")
    public <S extends Setting<T>> S translationKey(String key) {
        this.translationKey = key;
        return (S) this;
    }

    public boolean isSearchMatch() {
        return searchMatch;
    }

    public void setSearchMatch(boolean searchMatch) {
        this.searchMatch = searchMatch;
    }

    public String getTranslationKey() {
        if (translationKey != null) return translationKey;
        if (derivedKey != null) return derivedKey;

        // sg se asigna después de construir, así que se deriva tarde y solo se cachea cuando ya hay módulo
        Module module = (sg != null) ? sg.getModule() : null;
        if (module == null) return "sputnik.setting." + I18nUtil.slug(name);

        // getTrueName() en el grupo para que la clave no dependa del idioma.
        // paddedSlug conserva los espacios del final, que aquí distinguen ajustes distintos
        derivedKey = "sputnik.setting." + I18nUtil.slug(module.getName())
                + "." + I18nUtil.slug(sg.getTrueName())
                + "." + I18nUtil.paddedSlug(name);
        return derivedKey;
    }

    // nombre visible, traducido. para la clave de la config. usar getTrueName()
    public String getName() {
        return I18nUtil.orElse(getTranslationKey() + ".name", name.strip());
    }

    // nombre interno: clave de la config. no traducir
    public String getTrueName() { return name; }

    public String getDescription() {
        return I18nUtil.orElse(getTranslationKey() + ".desc", description);
    }

    public T getValue() {
        return value;
    }

    public void setValue(T value) {
        if (!this.value.equals(value)) {
            this.value = value;

            fireUpdateEvent();
            if (updateListener != null) {
                updateListener.accept(value);
            }
        }
    }

    public T getDefaultValue() {
        return defaultValue;
    }

    public void setDefaultValue(T value) {
        if (this.defaultValue != value) {
            this.defaultValue = value;
        }
    }

    public void reset() {
        setValue(defaultValue);
    }

    public SettingGroup getSg() {
        return sg;
    }

    public void setSg(SettingGroup sg) {
        this.sg = sg;
    }

    public Module getModule() {
        return this.sg.getModule();
    }

    public void fireUpdateEvent() {
        Sputnik.EVENT_BUS.post(
                new UpdateSettingEvent(this, getModule().shouldSaveSettings())
        );
    }

    public void onUpdate(Consumer<T> listener) {
        this.updateListener = listener;
        if (updateListener != null) updateListener.accept(value);  // actualizar por primera vez
    }
}
