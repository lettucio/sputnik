package me.retucio.sputnik.module;

import com.github.retucio.neutrino.EventListener;
import me.retucio.sputnik.Sputnik;
import me.retucio.sputnik.config.ConfigManager;
import me.retucio.sputnik.event.sputnik.ToggleModuleEvent;
import me.retucio.sputnik.module.setting.SettingGroup;
import me.retucio.sputnik.module.setting.settings.BooleanSetting;
import me.retucio.sputnik.module.setting.settings.EnumSetting;
import me.retucio.sputnik.module.setting.settings.KeySetting;
import me.retucio.sputnik.module.setting.Setting;
import me.retucio.sputnik.ui.hud.HudRenderer;
import me.retucio.sputnik.util.ChatUtil;
import me.retucio.sputnik.util.I18nUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

// clase base para los módulos
public class Module {

    // atributos
    private String name;
    private String description;
    private Category category;

    private boolean enabled;
    private boolean saveSettings = true;
    private boolean searchMatch = true;


    // ajustes que están en todos los módulos

    // estos cuatro están en los 93 módulos, así que comparten clave en vez de derivar una por módulo

    protected KeySetting bind = new KeySetting(
            "tecla",
            "tecla asignada al módulo, ESC para desactivar",
            GLFW.GLFW_KEY_UNKNOWN
    ).translationKey("sputnik.setting.common.bind");

    // dejar al usuario elegir si el módulo debería apagarse tras soltar su tecla asignada, o si la tecla debería alternar su estado
    protected EnumSetting<KeyMode> keyMode = new EnumSetting<KeyMode>(
            "modo de tecla",
            "cómo interpretar la tecla configurada",
            KeyMode.class, KeyMode.TOGGLE
    ).translationKey("sputnik.setting.common.keymode");

    protected BooleanSetting notify = new BooleanSetting(
            "notificar",
            "notificar al activar / desactivar",
            true
    ).translationKey("sputnik.setting.common.notify");

    protected EnumSetting<NotifyMode> notifyMode = new EnumSetting<NotifyMode>(
            "modo de notificación",
            "cómo notificar cuando se activa / desactiva",
            NotifyMode.class, NotifyMode.WIDGET
    ).translationKey("sputnik.setting.common.notifymode");

    protected final List<SettingGroup> sgs = new ArrayList<>();
    protected final SettingGroup sgModule = addSg(new SettingGroup("módulo", false, "sputnik.group.common.module"));
    protected final SettingGroup sgGeneral = addSg(new SettingGroup("general", true, "sputnik.group.common.general"));

    protected static final Minecraft mc = Minecraft.getInstance();

    public Module(String name, String description, Category category) {
        this.name = name;
        this.description = description;
        this.category =  category;
        sgModule.addAll(bind, keyMode, notify, notifyMode);
    }

    public Module(String name, String description, Category category, int key) {
        this.name = name;
        this.description = description;
        this.category = category;
        sgModule.addAll(bind, keyMode, notify, notifyMode);
        this.bind.setDefaultValue(key);

        // puto marcos
        // la clave tiene que salir igual que en ConfigManager#getSettingKey, o sea con los
        // nombres internos: Module#getName ya lo es, pero en los ajustes el traducido es
        // getName() y el interno getTrueName(). si no cuadran no se encuentra la tecla
        // guardada y se le pisa al usuario con la de por defecto
        if (ConfigManager.INSTANCE.getConfig().settings
                .get(this.getName() + ":" + bind.getTrueName()) == null)
            this.bind.setValue(key);
    }


    // ajustes

    public SettingGroup addSg(SettingGroup sg) {
        sgs.add(sg);
        sg.setModule(this);
        return sg;
    }

    public void removeSg(SettingGroup sg) {
        sgs.remove(sg);
    }

    public List<SettingGroup> getSgs() {
        return sgs;
    }

    // por nombre interno, no por el traducido (igual que SettingGroup#getSetting)
    public SettingGroup getSg(String name) {
        for (SettingGroup sg : sgs) {
            if (sg.getTrueName().equals(name)) {
                return sg;
            }
        }
        return null;
    }

    public SettingGroup getSgGeneral() {
        return sgGeneral;
    }

    public SettingGroup getSgModule() {
        return sgModule;
    }

    public List<Setting<?>> getSettings() {
        List<Setting<?>> settings = new ArrayList<>();
        sgs.forEach(sg -> sg.forEach(settings::add));
        return settings;
    }


    // encendido y apagado del módulo
    public void toggle() {
        enabled = !enabled;
        if (enabled) onEnable();
        else onDisable();
        Sputnik.EVENT_BUS.post(new ToggleModuleEvent(this));
    }

    public void onEnable() {
        notifyToggle(true);
        for (Method method : getClass().getDeclaredMethods()) {
            if (method.isAnnotationPresent(EventListener.class)) {
                Sputnik.EVENT_BUS.subscribe(this);
                break;
            }
        }
    }

    public void onDisable() {
        notifyToggle(false);
        if (Sputnik.EVENT_BUS.isSubscribed(this)) {
            Sputnik.EVENT_BUS.unsubscribe(this);
        }
    }

    // onDisable no miraba notify.getValue(), así que avisaba aunque estuviera desactivado
    private void notifyToggle(boolean on) {
        if (!notify.getValue()) return;

        String key = on ? "sputnik.module.toggled.on" : "sputnik.module.toggled.off";
        Component message = Component.translatable(key, getDisplayName());

        if (notifyMode.is(NotifyMode.CHAT)) ChatUtil.info(message);
        else HudRenderer.INSTANCE.pushNotification(message.getString(), message.getString());
    }


    // tick (ejecutado 20 veces por segundo)
    public void onTick() {}


    // getters y setters

    // OJO: nombre interno. es la clave de la config. (moduleStates, getSettingKey, settingsPanels)
    // y no se traduce nunca. para mostrarlo al usuario usar getDisplayName()
    public String getName() {
        return name;
    }
    public void setName(String name) {
        this.name = name;
    }

    public String getTranslationKey() {
        return "sputnik.module." + I18nUtil.slug(name);
    }

    // nombre visible, traducido
    public String getDisplayName() {
        return I18nUtil.orElse(getTranslationKey() + ".name", name);
    }

    public String getDisplayDescription() {
        return I18nUtil.orElse(getTranslationKey() + ".desc", description);
    }

    public String getDescription() {
        return description;
    }
    public void setDescription(String description) {
        this.description = description;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public boolean isEnabled() {
        return enabled;
    }
    public void setEnabled(boolean enabled) {
        if (this.enabled == enabled) return;  // para evitar NPEs al cargar ajustes porque soy imbécil
        this.enabled = enabled;
        if (enabled) onEnable();
        else onDisable();
    }

    public boolean shouldToggleOnBindRelease() {
        return keyMode.is(KeyMode.HOLD);
    }

    public boolean shouldSaveSettings() {
        return saveSettings;
    }

    public void shouldSaveSettings(boolean value) {
        this.saveSettings = value;
    }

    public int getKey() {
        return bind.getValue();
    }

    public void setKey(int key) {
        bind.setValue(key);
    }

    public void assignKey(int key) {
        bind.setDefaultValue(key);
        bind.setValue(key);
    }

    public KeySetting getBind() {
        return bind;
    }

    public boolean isSearchMatch() {
        return searchMatch;
    }

    public void setSearchMatch(boolean searchMatch) {
        this.searchMatch = searchMatch;
    }

    public enum KeyMode {
        HOLD("mantener"),
        TOGGLE("alternar");

        // ojalá hubiera una manera de evitar repetirse con esto pero no la hay (creo) ...
        private final String name;
        KeyMode(String name) { this.name = name; }
        @Override public String toString() { return name; }
    }

    public enum NotifyMode {
        CHAT("por chat"),
        WIDGET("por widget");

        private final String name;
        NotifyMode(String name) { this.name = name; }
        @Override public String toString() { return name; }
    }
}