package me.retucio.sputnik.module.setting.settings;

import me.retucio.sputnik.module.setting.Setting;
import me.retucio.sputnik.util.I18nUtil;

import java.util.*;
import java.util.function.Supplier;

public class ListSetting<T> extends Setting<Map<T, Boolean>> {

    private List<T> options;
    private Map<T, String> displayNames = null;

    private final Supplier<List<T>> optionsSupplier;
    private final Supplier<Map<T, Boolean>> initialValuesSupplier;
    private final Supplier<Map<T, String>> displayNamesSupplier;
    private boolean resolved;

    public ListSetting(String name, String description, List<T> options, Map<T, Boolean> initialValues) {
        super(name, description, new HashMap<>());
        this.optionsSupplier = null;
        this.initialValuesSupplier = null;
        this.displayNamesSupplier = null;
        this.resolved = true;

        this.options = new ArrayList<>(options);
        this.defaultValue = new HashMap<>();
        for (T option : options) {
            boolean enabled = initialValues != null && initialValues.getOrDefault(option, false);
            defaultValue.put(option, enabled);
        }
        this.value = new HashMap<>(defaultValue);
    }

    public ListSetting(String name, String description, List<T> options, Map<T, Boolean> initialValues, Map<T, String> displayNames) {
        this(name, description, options, initialValues);
        this.displayNames = displayNames;
    }

    // constructor "lazy": para listas que no están listas (no pun intended) al momento de construirlas

    public ListSetting(String name, String description,
                       Supplier<List<T>> optionsSupplier,
                       Supplier<Map<T, Boolean>> initialValuesSupplier,
                       Supplier<Map<T, String>> displayNamesSupplier
    ) {
        super(name, description, new HashMap<>());
        this.optionsSupplier = optionsSupplier;
        this.initialValuesSupplier = initialValuesSupplier;
        this.displayNamesSupplier = displayNamesSupplier;
        this.resolved = false;

        this.options = new ArrayList<>();
        this.defaultValue = new HashMap<>();
        this.value = new HashMap<>();
    }

    // resuelve la lista real la primera vez que se necesita
    private void resolveIfNeeded() {
        if (resolved || optionsSupplier == null) return;
        resolved = true;

        List<T> resolvedOptions = optionsSupplier.get();
        if (resolvedOptions == null) resolvedOptions = new ArrayList<>();

        Map<T, Boolean> resolvedInitial = initialValuesSupplier != null ? initialValuesSupplier.get() : null;

        Map<T, Boolean> previousValue = this.value;

        this.options = new ArrayList<>(resolvedOptions);
        this.defaultValue = new HashMap<>();
        for (T option : resolvedOptions) {
            boolean enabled = resolvedInitial != null && resolvedInitial.getOrDefault(option, false);
            defaultValue.put(option, enabled);
        }

        this.value = new HashMap<>(defaultValue);
        // preservar cualquier valor ya aplicado (p. ej. por ConfigManager) antes del resolve
        if (previousValue != null) {
            for (Map.Entry<T, Boolean> entry : previousValue.entrySet()) {
                if (this.value.containsKey(entry.getKey())) {
                    this.value.put(entry.getKey(), entry.getValue());
                }
            }
        }

        if (displayNamesSupplier != null) {
            this.displayNames = displayNamesSupplier.get();
        }
    }

    public boolean isEnabled(T option) {
        resolveIfNeeded();
        return value.getOrDefault(option, false);
    }

    public void setEnabled(T option, boolean enabled) {
        resolveIfNeeded();
        if (value.containsKey(option) && value.get(option) != enabled) {
            value.put(option, enabled);
            fireUpdateEvent();
            if (updateListener != null) updateListener.accept(new HashMap<>(value));
        }
    }

    public void toggle(T option) {
        setEnabled(option, !isEnabled(option));
    }

    public Map<T, Boolean> getValues() {
        resolveIfNeeded();
        return new HashMap<>(value);
    }

    @Override
    public void setValue(Map<T, Boolean> values) {
        resolveIfNeeded();
        if (!this.value.equals(values)) {
            super.setValue(values);
        }
    }

    public void setDefaultValue(Map<T, Boolean> values) {
        resolveIfNeeded();
        defaultValue.clear();
        defaultValue.putAll(values);
    }

    public Map<String, Boolean> getConfigValues() {
        resolveIfNeeded();
        Map<String, Boolean> configValues = new HashMap<>();
        for (T option : options) {
            configValues.put(getConfigName(option), value.getOrDefault(option, false));
        }
        return configValues;
    }

    public void addOption(T option, boolean isDefault, String displayName) {
        resolveIfNeeded();
        options.add(option);
        defaultValue.put(option, isDefault);
        value.put(option, isDefault);
        if (this.displayNames != null) {
            this.displayNames.put(option, displayName);
        }
    }

    public void setAll(boolean enabled) {
        resolveIfNeeded();
        for (T option : options) {
            value.put(option, enabled);
        }
        fireUpdateEvent();
        if (updateListener != null) updateListener.accept(new HashMap<>(value));
    }

    public List<T> getOptions() {
        resolveIfNeeded();
        return Collections.unmodifiableList(options);
    }

    public List<T> getEnabledOptions() {
        resolveIfNeeded();
        List<T> enabledOptions = new ArrayList<>();
        for (T option : options) {
            if (isEnabled(option)) {
                enabledOptions.add(option);
            }
        }
        return enabledOptions;
    }

    public Map<T, String> getDisplayNames() {
        resolveIfNeeded();
        return displayNames != null ? new HashMap<>(displayNames) : null;
    }

    public String getConfigName(T key) {
        resolveIfNeeded();
        if (displayNames != null && displayNames.containsKey(key)) {
            return displayNames.get(key);
        }
        return key != null ? key.toString() : "?";
    }

    public String getDisplayName(T key) {
        String name = getConfigName(key);
        // la etiqueta se guarda en la config., así que no cambia: la clave se deriva de ella
        return I18nUtil.orElse(getTranslationKey() + ".option." + I18nUtil.slug(name), I18nUtil.orElse(name, name));
    }
}