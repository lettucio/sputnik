package me.retucio.sputnik.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import me.retucio.sputnik.Sputnik;
import me.retucio.sputnik.friend.Friend;
import me.retucio.sputnik.friend.FriendManager;
import me.retucio.sputnik.module.Module;
import me.retucio.sputnik.module.ModuleManager;
import me.retucio.sputnik.module.modules.client.ClientSettingsModule;
import me.retucio.sputnik.macro.Macro;
import me.retucio.sputnik.macro.MacroManager;
import me.retucio.sputnik.module.setting.*;
import me.retucio.sputnik.module.setting.settings.*;
import me.retucio.sputnik.ui.hud.HudElement;
import me.retucio.sputnik.ui.hud.HudRenderer;
import me.retucio.sputnik.ui.widgets.Panel;
import me.retucio.sputnik.ui.widgets.panels.ExtendablePanel;
import me.retucio.sputnik.ui.widgets.panels.ModulePanel;
import me.retucio.sputnik.ui.screen.ClickGui;
import me.retucio.sputnik.ui.widgets.panels.settings.ClientSettingsPanel;
import me.retucio.sputnik.ui.widgets.panels.SettingsPanel;
import me.retucio.sputnik.util.I18nUtil;
import me.retucio.sputnik.util.KeyUtil;
import net.minecraft.network.chat.Component;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

// se ocupa de guardar, cargar y aplicar ajustes
public class ConfigManager {

    private static final File CONFIG_FILE = new File("sputnik.dat");
    private static final File LEGACY_JSON_FILE = new File("sputnik.json");

    public static ConfigManager INSTANCE;

    private boolean loaded = false;
    private boolean applying = false;
    private boolean dirty = false;
    private long lastSaveTime = System.currentTimeMillis();
    private ClientConfig config = null;

    private final ExecutorService saveExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "sputnik-config-save");
        t.setDaemon(true);  // no bloquear el cierre de la JVM
        return t;
    });

    // instantánea pendiente de escribir. si llega otra antes de que el hilo de fondo escriba,
    // sustituye a la anterior en vez de descartarse (que era lo que pasaba con un simple
    // "ya hay uno en cola": se tiraba justo la más reciente y se perdían esos cambios)
    private final AtomicReference<byte[]> pending = new AtomicReference<>();


    // ------------------ MÉTODOS PRINCIPALES ------------------

    // guardar configuraciones
    public void save() {
        if (!loaded) return;
        writeSnapshot(false);
    }

    public void saveOnShutdown() {
        // no aceptar más tareas y esperar a que termine el guardado en curso
        saveExecutor.shutdown();
        try {
            // dar hasta 5 segundos para que termine el guardado en curso
            if (!saveExecutor.awaitTermination(5, TimeUnit.SECONDS)) {
                Sputnik.LOGGER.warn(I18nUtil.fmt("sputnik.config.warn.thread",
                        "el hilo de guardado no terminó a tiempo"));
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // el guardado final va en este mismo hilo: el executor ya está cerrado, así que
        // encolar la escritura lanzaba RejectedExecutionException y no se guardaba NADA al
        // cerrar el juego. o sea que se perdía todo lo hecho desde el último autoguardado
        if (!loaded) return;
        writeSnapshot(true);
    }

    // serializa en el hilo actual (instantánea inmediata, evita race conditions) y escribe
    // en el de fondo, salvo que se pida síncrono (al cerrar)
    private void writeSnapshot(boolean sync) {
        ensureConfig();

        final byte[] snapshot;
        try {
            snapshot = BinarySerializer.toBytes(config);
        } catch (IOException e) {
            Sputnik.LOGGER.error(I18nUtil.fmt("sputnik.config.error.serialization",
                    "error al serializar ajustes"), e);
            return;
        }

        dirty = false;
        lastSaveTime = System.currentTimeMillis();

        if (sync) {
            writeToDisk(snapshot);
            return;
        }

        // si ya había una instantánea esperando, la tarea encolada recogerá ésta
        if (pending.getAndSet(snapshot) != null) return;

        saveExecutor.execute(() -> {
            byte[] bytes = pending.getAndSet(null);
            if (bytes != null) writeToDisk(bytes);
        });
    }

    private static void writeToDisk(byte[] bytes) {
        try {
            BinarySerializer.writeBytes(bytes, CONFIG_FILE);
            Sputnik.LOGGER.info(I18nUtil.fmt("sputnik.config.info.saved", "ajustes guardados"));
        } catch (IOException e) {
            Sputnik.LOGGER.error(I18nUtil.fmt("sputnik.config.error.saving",
                    "error al guardar ajustes"), e);
        }
    }

    public void load() {
        Sputnik.LOGGER.info(I18nUtil.fmt("sputnik.config.info.loading", "cargando ajustes..."));

        if (CONFIG_FILE.exists()) {
            try {
                setConfig(BinarySerializer.readConfig(CONFIG_FILE));
                Sputnik.LOGGER.info(I18nUtil.fmt("sputnik.config.info.loaded", "ajustes cargados"));
                return;
            } catch (IOException e) {
                Sputnik.LOGGER.error(I18nUtil.fmt("sputnik.config.error.loading",
                        "error cargando ajustes, intentando json"), e);
            }
        }

        // fallback to legacy JSON
        if (LEGACY_JSON_FILE.exists()) {
            try (FileReader reader = new FileReader(LEGACY_JSON_FILE)) {
                Gson gson = new GsonBuilder().setPrettyPrinting().create();
                setConfig(gson.fromJson(reader, ClientConfig.class));
                config.legacyKeyCodes = true;
                Sputnik.LOGGER.info(I18nUtil.fmt("sputnik.config.info.json",
                        "ajustes json cargados (migración)"));

                // aquí `loaded` todavía es false (se pone al aplicar), así que save() no
                // haría nada: la migración se escribe directamente
                writeSnapshot(true);
                return;
            } catch (IOException e) {
                Sputnik.LOGGER.error(I18nUtil.fmt("sputnik.config.error.json",
                        "error cargando json, usando defaults"), e);
            }
        }

        // crear nuevo config
        ensureConfig();
        writeSnapshot(true);
    }

    // aplicar configuraciones cargadas. devuelve false si todavía no se puede (falta algo por
    // construir), para que se reintente en el siguiente tick en vez de quedarse sin aplicar
    public boolean applyConfig() {
        if (!shouldApply()) return false;

        applying = true;
        boolean migratedKeys = config.legacyKeyCodes;
        try {
            migrateLegacyKeyCodes();
            // los del mod primero: entre ellos está "teclas multimódulo", que decide si al
            // asignar una tecla se le quita a los demás módulos. aplicándolos los últimos,
            // las teclas de los módulos se cargaban con el valor por defecto de ese ajuste
            applyClientSettings();
            applyModuleStates();
            applyModuleSettings();
            applySettingsPanels();
            applySearchBarPosition();
            applyExtendablePanels();
            applyFriends();
            applyMacros();
            applyHudElements();

            Sputnik.LOGGER.info(I18nUtil.fmt("sputnik.config.info.applied", "ajustes aplicados"));
        } catch (Exception e) {
            // si algo peta a medio aplicar no se puede dejar `loaded` en false: save() no
            // haría nada en toda la sesión y se perdería la config. entera al cerrar
            Sputnik.LOGGER.error(I18nUtil.fmt("sputnik.config.error.applying",
                    "error aplicando ajustes"), e);
        } finally {
            applying = false;
            loaded = true;
        }

        if (migratedKeys) writeSnapshot(true);

        return true;
    }

    private void migrateLegacyKeyCodes() {
        if (!config.legacyKeyCodes) return;

        ClientSettingsPanel.clientSettings.getSettings().forEach(this::migrateLegacyKeySetting);
        ModuleManager.INSTANCE.getModules().forEach(module ->
                module.getSettings().forEach(this::migrateLegacyKeySetting));
        BinarySerializer.migrateLegacyKeyCodes(config);
        config.legacyKeyCodes = false;
    }

    private void migrateLegacyKeySetting(Setting<?> setting) {
        if (!(setting instanceof KeySetting)) return;
        String key = getSettingKey(setting);
        Object value = config.settings.get(key);
        if (value instanceof Integer code) {
            config.settings.put(key, KeyUtil.fromLegacyGlfwKey(code));
        } else if (value instanceof Double code) {
            config.settings.put(key, KeyUtil.fromLegacyGlfwKey(code.intValue()));
        }
    }

    // true mientras se está cargando la config. sobre los ajustes. lo mira KeySetting para no
    // tratar las teclas guardadas como si el usuario las acabara de asignar, y ClientConfig
    // para no reescribir en la config. lo que se le está aplicando
    public boolean isApplying() {
        return applying;
    }

    // sustituye la config. viva por otra y la vuelca sobre el estado actual del cliente
    public void replaceConfig(ClientConfig newConfig) {
        applying = true;
        try {
            resetLiveState();
        } finally {
            applying = false;
        }

        setConfig(newConfig);
        loaded = false;
        applyConfig();
        save();
    }

    // lo que no venga en la config. nueva tiene que quedarse en su valor por defecto, no en
    // el que tuviera el perfil anterior
    private void resetLiveState() {
        if (ClickGui.INSTANCE != null) ClickGui.INSTANCE.closeAllSettingsPanels();

        for (Module module : ModuleManager.INSTANCE.getModules()) {
            module.setEnabled(false);
            module.getSettings().forEach(Setting::reset);
        }
        ClientSettingsPanel.clientSettings.getSettings().forEach(Setting::reset);

        for (Friend friend : new ArrayList<>(FriendManager.INSTANCE.getFriends()))
            FriendManager.INSTANCE.remove(friend);

        MacroManager.INSTANCE.setMacros(List.of());
    }

    // obtener configuración actual
    public ClientConfig getConfig() {
        ensureConfig();
        return config;
    }


    // ------------------ GUARDAR VALORES INDIVIDUALES EN LA CONFIG. ------------------

    public void setModuleState(Module module) {
        ensureConfig();
        config.moduleStates.put(module.getName(), module.isEnabled());
        markDirty();
    }

    public void setSetting(Setting<?> setting, Object value) {
        ensureConfig();
        config.settings.put(getSettingKey(setting), value);
        markDirty();
    }

    public void setPanelPosition(SettingsPanel panel) {
        ensureConfig();
        if (!config.settingsPanels.containsKey(panel.getModule().getName()))
            config.settingsPanels.put(panel.getModule().getName(), new int[] {panel.getX(), panel.getY()});
        else
            config.settingsPanels.replace(panel.getModule().getName(), new int[] {panel.getX(), panel.getY()});
        markDirty();
    }

    public void setExtendablePanel(String key, ClientConfig.PanelData data) {
        ensureConfig();
        config.extendablePanels.put(key, data);
        markDirty();
    }

    public void setHudPosition(String id, int x, int y) {
        ensureConfig();
        config.hudPositions.put(id, new int[] {x, y});
        markDirty();
    }

    public void setHudVisibility(String id, Boolean visible) {
        ensureConfig();
        config.hudVisibilities.put(id, visible);
        markDirty();
    }

    public void setSearchBarPosition(int x, int y) {
        ensureConfig();
        config.searchBarPosition = new int[] {x, y};
        markDirty();
    }

    public void setMacros(List<Macro> macros) {
        ensureConfig();
        config.macros = macros.stream()
                .map(ConfigManager::toMacroData)
                .toList();
        markDirty();
    }

    public void setCurrentProfile(String name) {
        ensureConfig();
        config.currentProfile = name;
        markDirty();
    }


    // ------------------ APLICAR AJUSTES ------------------

    public void applyFriends() {
        config.friends.forEach((uuid, data) -> {
            Friend friend = new Friend(UUID.fromString(uuid), data.befriendedAt());
            friend.setName(data.name());
            friend.setNick(data.nick());
            FriendManager.INSTANCE.add(friend);
        });
        Sputnik.LOGGER.info(I18nUtil.fmt("sputnik.config.info.friends",
                "amigos aplicados"));
    }

    public void applyMacros() {
        MacroManager.INSTANCE.setMacros(config.macros.stream()
                .map(ConfigManager::fromMacroData)
                .toList());
    }

    private static ClientConfig.MacroData toMacroData(Macro macro) {
        return switch (macro) {
            case Macro.Chat chat -> ClientConfig.MacroData.chat(
                    chat.getName(), chat.getKey(), chat.getLines());

            case Macro.Keybind keybind -> ClientConfig.MacroData.keybind(
                    keybind.getName(), keybind.getKey(),
                    keybind.getKeys().stream()
                            .map(k -> new ClientConfig.KeyData(k.key(), k.action()))
                            .toList());

            default -> throw new IllegalArgumentException(
                    "tipo de macro sin serializar: " + macro.getClass().getName());
        };
    }

    private static Macro fromMacroData(ClientConfig.MacroData data) {
        if (data.type() == ClientConfig.MacroType.KEYBIND) {
            List<Macro.Keybind.Key> keys = data.keys() == null ? List.of() : data.keys().stream()
                    .map(k -> new Macro.Keybind.Key(k.key(), k.action()))
                    .toList();
            return new Macro.Keybind(data.name(), data.key(), keys);
        }

        return new Macro.Chat(data.name(), data.key(), data.lines() == null ? List.of() : data.lines());
    }

    // el HudRenderer coloca sus elementos al construirse, pero al cambiar de perfil ya existen
    public void applyHudElements() {
        if (HudRenderer.INSTANCE == null) return;

        for (HudElement element : HudRenderer.INSTANCE.getElements()) {
            int[] position = config.hudPositions.get(element.getId());
            if (position != null && position.length == 2) element.setPosition(position[0], position[1]);
            else element.resetPosition();

            Boolean visible = config.hudVisibilities.get(element.getId());
            element.setVisible(visible == null || visible);
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public void applySetting(Setting<?> setting) {
        String key = getSettingKey(setting);

        if (!config.settings.containsKey(key)) return;

        Object value = config.settings.get(key);

        switch (setting) {
            case BooleanSetting booleanSetting -> applyBooleanSetting(booleanSetting, value);
            case EnumSetting enumSetting -> applyEnumSetting(enumSetting, value);
            case NumberSetting numberSetting -> applyNumberSetting(numberSetting, value);
            case StringSetting stringSetting -> applyStringSetting(stringSetting, value);
            case KeySetting keySetting -> applyKeySetting(keySetting, value);
            case ListSetting listSetting -> applyListSetting(listSetting, value);
            case ColorSetting colorSetting -> applyColorSetting(colorSetting, value);
            case OptionSetting optionSetting -> applyOptionSetting(optionSetting, value);
            case FileSetting fileSetting -> applyFileSetting(fileSetting, value);
            default -> Sputnik.LOGGER.warn(I18nUtil.fmt("sputnik.config.warn.unknownsetting",
                    "watafac queseso: %s", setting.getClass().getSimpleName()));
        }
    }

    private void applyModuleStates() {
        ModuleManager.INSTANCE.getModules().forEach(module -> {
            if (config.moduleStates.containsKey(module.getName())) {
                module.setEnabled(config.moduleStates.get(module.getName()));
            }
        });
        Sputnik.LOGGER.info(I18nUtil.fmt("sputnik.config.info.modulestates",
                "estados de módulos aplicados"));
    }

    private void applyModuleSettings() {
        ModuleManager.INSTANCE.getModules().forEach(module -> {
            module.getSettings().forEach(this::applySetting);
        });
        Sputnik.LOGGER.info(I18nUtil.fmt("sputnik.config.info.modulesettings",
                "ajustes de módulos aplicados"));
    }

    private void applySettingsPanels() {
        config.settingsPanels.forEach((moduleName, position) -> {
            Module module = ModuleManager.INSTANCE.getModuleByName(moduleName);

            if (module == null) {
                Sputnik.LOGGER.warn(I18nUtil.fmt("sputnik.config.warn.nullmodule",
                        "\"null\" como módulo (\"%s\")", moduleName));
                return;
            }

            ClickGui.INSTANCE.openSettingsPanel(module, position[0], position[1]);
        });

        Sputnik.LOGGER.info(I18nUtil.fmt("sputnik.config.info.settingspanels",
                "estados de marcos de ajustes aplicados"));
    }

    private void applySearchBarPosition() {
        if (config.searchBarPosition != null && config.searchBarPosition.length == 2) {
            ClickGui.INSTANCE.getSearchBar().setX(config.searchBarPosition[0]);
            ClickGui.INSTANCE.getSearchBar().setY(config.searchBarPosition[1]);
        }
        Sputnik.LOGGER.info(I18nUtil.fmt("sputnik.config.info.searchbar",
                "posición de la barra de búsqueda aplicada"));
    }

    private void applyClientSettings() {
        ClientSettingsPanel.clientSettings.setEnabled(true);
        ClientSettingsPanel.clientSettings.getSettings().forEach(this::applySetting);
        Sputnik.LOGGER.info(I18nUtil.fmt("sputnik.config.info.clientsettings",
                "ajustes del cliente aplicados"));
    }

    private void applyExtendablePanels() {
        for (ModulePanel panel : ClickGui.INSTANCE.getModulePanels()) {
            applyExtendablePanel(panel);
        }
        applyExtendablePanel(ClickGui.INSTANCE.getClientSettingsPanel());

        Sputnik.LOGGER.info(I18nUtil.fmt("sputnik.config.info.extendablepanels",
                "posiciones de marcos extendibles aplicadas"));
        ClickGui.INSTANCE.refreshListButtons();
    }

    private void applyExtendablePanel(Panel<?> panel) {
        ClientConfig.PanelData panelData = null;

        if (panel instanceof ModulePanel mp) {
            panelData = config.extendablePanels.get(mp.category.toString());
        }
        if (panel instanceof ClientSettingsPanel) {
            panelData = config.extendablePanels.get("ajustes");
        }

        if (panelData != null) {
            panel.setX(panelData.x());
            panel.setY(panelData.y());

            if (panel instanceof ExtendablePanel<?> ePanel) {
                ePanel.setExtended(panelData.extended());
            }
        }
    }


    // ajustes de módulos

    private static void applyBooleanSetting(BooleanSetting setting, Object value) {
        if (value instanceof Boolean) {
            setting.setValue((Boolean) value);
        }
    }

    private static <T extends Enum<T>> void applyEnumSetting(EnumSetting<T> setting, Object value) {
        if (value instanceof Double) {
            setting.setIndex(((Double) value).intValue());
        } else if (value instanceof Integer) {
            setting.setIndex((Integer) value);
        }
    }

    private static void applyNumberSetting(NumberSetting setting, Object value) {
        if (value instanceof Double) {
            setting.setValue((Double) value);
        }
    }

    private static void applyStringSetting(StringSetting setting, Object value) {
        if (value instanceof String v) {
            setting.setValue(v);
        }
    }

    private static void applyKeySetting(KeySetting setting, Object value) {
        if (value instanceof Double) {
            setting.setValue(((Double) value).intValue());
        } else if (value instanceof Integer) {
            setting.setValue((Integer) value);
        }
    }

    private static <T> void applyListSetting(ListSetting<T> setting, Object value) {
        if (value instanceof Map<?, ?> map) {
            Map<T, Boolean> convertedValues = new HashMap<>();

            for (T option : setting.getOptions()) {
                String key = setting.getConfigName(option);
                Object booleanValue = map.get(key);

                // compatibilidad con configs. de antes, cuando la clave era el nombre ya
                // traducido (el de vanilla en inglés). sin esto la lista entera se quedaba
                // en false, o sea que al usuario se le borraba lo que tuviera marcado
                if (booleanValue == null) booleanValue = map.get(I18nUtil.vanillaName(key));

                convertedValues.put(option, booleanValue instanceof Boolean && (Boolean) booleanValue);
            }

            setting.setValue(convertedValues);
        }
    }

    private static void applyColorSetting(ColorSetting setting, Object value) {
        if (!(value instanceof Map<?, ?> map)) return;

        Number r = (Number) map.get("r");
        Number g = (Number) map.get("g");
        Number b = (Number) map.get("b");
        Number a = (Number) map.get("a");

        if (r != null && g != null && b != null && a != null) {
            setting.setRGB(
                    r.intValue(),
                    g.intValue(),
                    b.intValue(),
                    a.intValue()
            );
        }

        applyOptionalProperty(map, "rb", Boolean.class, setting::setRainbow);
        applyOptionalProperty(map, "rs", Number.class, val -> setting.setRainbowSpeed(val.intValue()));
        applyOptionalProperty(map, "sat", Number.class, val -> setting.setSaturation(val.floatValue()));
        applyOptionalProperty(map, "bri", Number.class, val -> setting.setBrightness(val.floatValue()));
    }

    private static <T> void applyOptionSetting(OptionSetting<T> setting, Object value) {
        if (value instanceof String name) {
            setting.setValueByName(name);
        }
    }

    private static void applyFileSetting(FileSetting setting, Object value) {
        if (value instanceof String v) {
            setting.setValue(v);
        }
    }

    private static <T> void applyOptionalProperty(Map<?, ?> map, String key, Class<T> type, Consumer<T> setter) {
        Object value = map.get(key);
        if (type.isInstance(value)) {
            setter.accept(type.cast(value));
        }
    }


    // ------------------ MÉTODOS DE AYUDA ------------------

    private static String getSettingKey(Setting<?> setting) {
        return setting.getSg().getModule().getName() + ":" + setting.getTrueName();
    }

    // ClickGui incluida: los marcos y la barra de búsqueda se aplican sobre ella, y se
    // construye en una tarea aparte. si todavía no está, mejor esperar al siguiente tick
    private boolean shouldApply() {
        return Sputnik.mc != null && ModuleManager.INSTANCE != null
                && ClickGui.INSTANCE != null && config != null;
    }

    private void ensureConfig() {
        if (config == null) setConfig(new ClientConfig());
    }

    // ClientConfig se suscribe al bus en su constructor, así que al reemplazarla hay que
    // dar de baja a la anterior: si no, la vieja seguía escuchando y escribiendo en un
    // mapa que ya no era el que se guarda
    private void setConfig(ClientConfig newConfig) {
        if (config == newConfig) return;
        if (config != null) Sputnik.EVENT_BUS.unsubscribe(config);
        config = newConfig;
    }

    public boolean hasLoaded() {
        return loaded;
    }

    public void markDirty() {
        this.dirty = true;
    }

    public boolean isDirty() {
        return dirty;
    }

    public void tickAutosave() {
        if (!loaded || !dirty) return;

        ClientSettingsModule settings = ClientSettingsPanel.clientSettings;
        if (!settings.autosave.getValue()) return;

        long intervalMs = (long) (settings.autosaveInterval.getValue() * 1000);
        if (System.currentTimeMillis() - lastSaveTime < intervalMs) return;

        HudRenderer.INSTANCE.pushNotification(
                Component.translatable("sputnik.config.autosaving.title").getString(),
                Component.translatable("sputnik.config.autosaving.desc").getString());
        save();
    }
}
