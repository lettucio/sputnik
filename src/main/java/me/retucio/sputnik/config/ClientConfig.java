package me.retucio.sputnik.config;

import com.github.retucio.neutrino.EventListener;
import me.retucio.sputnik.event.sputnik.*;
import me.retucio.sputnik.module.setting.settings.*;
import me.retucio.sputnik.ui.screen.ClickGui;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static me.retucio.sputnik.Sputnik.EVENT_BUS;
import static me.retucio.sputnik.Sputnik.mc;

// clase donde se guardan las configuraciones temporalmente hasta escribirlas en sputnik.dat
public class ClientConfig {

    // nombre del módulo -> estado del módulo
    public Map<String, Boolean> moduleStates = new HashMap<>();

    // nombre del ajuste -> valor
    public Map<String, Object> settings = new HashMap<>();

    // nombre del módulo -> posición (x, y)
    public Map<String, int[]> settingsPanels = new HashMap<>();

    // nombre del frame -> FrameData (que contiene extended, x & y)
    public Map<String, PanelData> extendablePanels = new HashMap<>();

    // id del elemento del hud -> posición (x, y)
    public Map<String, int[]> hudPositions = new HashMap<>();

    // id del elemento del hud -> true: visible / false: no visible
    public Map<String, Boolean> hudVisibilities = new HashMap<>();

    // id del elemento del hud -> ruta de la imagen
    public Map<String, String> hudImagePaths = new HashMap<>();

    // posición de la barra de búsqueda (x, y)
    public int[] searchBarPosition = new int[] { 340, 16 };

    // amigos: uuid -> FriendData (nombre, apodo, fecha)
    public Map<String, FriendData> friends = new HashMap<>();

    // macros, de cualquier tipo (ver MacroData)
    public List<MacroData> macros = new ArrayList<>();

    // perfil cargado actualmente, vacío si es la config. suelta
    public String currentProfile = "";

    // Set only when loading a config written with GLFW keycodes (pre-26.3).
    public transient boolean legacyKeyCodes;

    public ClientConfig() {
        EVENT_BUS.subscribe(this);
    }

    // mientras se aplica una config. los cambios vienen de ella, así que reescribirla es
    // como poco redundante, y al cambiar de perfil pisaba lo que aún no se había aplicado
    private static boolean isApplying() {
        return ConfigManager.INSTANCE != null && ConfigManager.INSTANCE.isApplying();
    }

    @EventListener
    public void onToggleModule(ToggleModuleEvent event) {
        if (isApplying()) return;
        ConfigManager.INSTANCE.setModuleState(event.getModule());
    }

    @SuppressWarnings("rawtypes")
    @EventListener
    public void onUpdateSetting(UpdateSettingEvent event) {
        if (mc == null || !event.shouldSave() || isApplying()) return;

        // guardar ajustes con su respectivo tipo de valor, en formato "nombreMódulo:nombreAjuste"
        Object value = null;
        switch (event.getSetting()) {
            case BooleanSetting b: value = b.getValue(); break;
            case EnumSetting e: value = e.getIndex(); break;
            case KeySetting k: value = k.getValue(); break;
            case NumberSetting n: value = n.getValue(); break;
            case StringSetting s: value = s.getValue(); break;
            case ListSetting l: value = l.getConfigValues(); break;
            case ColorSetting c: value = c.getConfigValue(); break;
            case OptionSetting o: value = o.getConfigName(); break;
            case FileSetting f: value = f.getValue(); break;
            default: break;
        }

        ConfigManager.INSTANCE.setSetting(event.getSetting(), value);
    }

    @EventListener
    public void onOpenSettingsPanel(SettingsPanelEvent.Open event) {
        ConfigManager.INSTANCE.setPanelPosition(event.getPanel());
    }

    @EventListener
    public void onCloseSettingsPanel(SettingsPanelEvent.Close event) {
        settingsPanels.remove(event.getPanel().getModule().getName());
        ConfigManager.INSTANCE.markDirty();
    }

    @EventListener
    public void onMoveSettingsPanel(SettingsPanelEvent.Move event) {
        settingsPanels.replace(event.getPanel().getModule().getName(), new int[]{event.getPanel().getX(), event.getPanel().getY()});
        ConfigManager.INSTANCE.markDirty();
    }

    @EventListener
    public void onExtendModulePanel(ModulePanelEvent.Extend event) {
        extendablePanels.put(event.getPanel().category.toString(), new PanelData(
                event.getPanel().getX(),
                event.getPanel().getY(),
                event.getPanel().isExtended()));
        ConfigManager.INSTANCE.markDirty();
    }

    // put y no replace: replace no hace nada si la clave no está todavía, así que mover un
    // marco sin haberlo plegado antes (que es lo que crea la entrada) no se guardaba
    @EventListener
    public void onMoveModulePanel(ModulePanelEvent.Move event) {
        extendablePanels.put(event.getPanel().category.toString(), new PanelData(
                event.getPanel().getX(),
                event.getPanel().getY(),
                event.getPanel().isExtended()));
        ConfigManager.INSTANCE.markDirty();
    }

    @EventListener
    public void onExtendClientSettingsPanel(ClientSettingsPanelEvent.Extend event) {
        extendablePanels.put("ajustes", new PanelData(
                ClickGui.INSTANCE.getClientSettingsPanel().getX(),
                ClickGui.INSTANCE.getClientSettingsPanel().getY(),
                ClickGui.INSTANCE.getClientSettingsPanel().isExtended()));
        ConfigManager.INSTANCE.markDirty();
    }

    @EventListener
    public void onMoveClientSettingsPanel(ClientSettingsPanelEvent.Move event) {
        extendablePanels.put("ajustes", new PanelData(
                ClickGui.INSTANCE.getClientSettingsPanel().getX(),
                ClickGui.INSTANCE.getClientSettingsPanel().getY(),
                ClickGui.INSTANCE.getClientSettingsPanel().isExtended()));
        ConfigManager.INSTANCE.markDirty();
    }

    @EventListener
    public void onAddFriend(FriendEvent.Add event) {
        if (isApplying()) return;
        String uuid = event.getFriend().getUuid().toString();
        if (!friends.containsKey(uuid)) {
            friends.put(uuid, new FriendData(
                    event.getFriend().getName(),
                    event.getFriend().getNick(),
                    event.getFriend().getBefriendedAt()));
        }
        ConfigManager.INSTANCE.markDirty();
    }

    @EventListener
    public void onRemoveFriend(FriendEvent.Remove event) {
        if (isApplying()) return;
        friends.remove(event.getFriend().getUuid().toString());
        ConfigManager.INSTANCE.markDirty();
    }

    @EventListener
    public void onRenameFriend(FriendEvent.Rename event) {
        if (isApplying()) return;
        String uuid = event.getFriend().getUuid().toString();
        FriendData existing = friends.get(uuid);
        if (existing == null) return;  // no debería pasar, pero porsiaca

        friends.put(uuid, new FriendData(existing.name(), event.getFriend().getNick(), existing.befriendedAt()));
        ConfigManager.INSTANCE.markDirty();
    }

    public record PanelData(int x, int y, boolean extended) implements Serializable {
        @Serial private static final long serialVersionUID = 1L;
    }

    public record FriendData(String name, String nick, long befriendedAt) implements Serializable {
        @Serial private static final long serialVersionUID = 1L;
    }

    public enum MacroType { CHAT, KEYBIND }

    public record KeyData(int key, int action) implements Serializable {
        @Serial private static final long serialVersionUID = 1L;
    }

    public record MacroData(MacroType type, String name, int key,
                            List<String> lines, List<KeyData> keys
    ) implements Serializable {
        @Serial private static final long serialVersionUID = 2L;

        public static MacroData chat(String name, int key, List<String> lines) {
            return new MacroData(MacroType.CHAT, name, key, List.copyOf(lines), List.of());
        }

        public static MacroData keybind(String name, int key, List<KeyData> keys) {
            return new MacroData(MacroType.KEYBIND, name, key, List.of(), List.copyOf(keys));
        }
    }
}
