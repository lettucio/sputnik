package me.retucio.sputnik.module.setting.settings;

import me.retucio.sputnik.config.ConfigManager;
import me.retucio.sputnik.module.Module;
import me.retucio.sputnik.module.ModuleManager;
import me.retucio.sputnik.module.setting.Setting;
import me.retucio.sputnik.ui.widgets.panels.settings.ClientSettingsPanel;
import me.retucio.sputnik.util.ChatUtil;
import me.retucio.sputnik.util.KeyUtil;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public class KeySetting extends Setting<Integer> {

    public KeySetting(String name, String description, int defaultKey) {
        super(name, description, defaultKey);
        this.value = defaultKey;
        this.defaultValue = defaultKey;
    }

    @Override
    public void setValue(Integer value) {
        if (this.value.equals(value)) return;

        if (value == GLFW.GLFW_KEY_ESCAPE) {
            this.value = GLFW.GLFW_KEY_UNKNOWN;  // asignar la tecla ESC a deshabilitar la tecla
            fireUpdateEvent();
            // this.value y no value: lo que se ha guardado es UNKNOWN, no ESC. si no, al
            // listener se le decía que la tecla era ESC
            if (updateListener != null) updateListener.accept(this.value);
            return;
        }

        // con "teclas multimódulo" puesto se permite repetir tecla, que es justo lo que
        // dice el ajuste. antes se le quitaba la tecla al otro módulo igualmente, así que
        // el ajuste sólo servía para las teclas de vanilla.
        //
        // mientras se carga la config. no se toca nada: son las teclas que el usuario ya
        // tenía, y quitárselas aquí se las machacaba (y encima guardaba el -1).
        //
        // clientSettings puede ser null: el módulo de ajustes se construye en el
        // inicializador estático de ClientSettingsPanel, y su propia tecla por defecto pasa
        // por aquí antes de que el campo esté asignado
        if (ModuleManager.INSTANCE != null
                && ClientSettingsPanel.clientSettings != null
                && !ConfigManager.INSTANCE.isApplying()
                && !ClientSettingsPanel.clientSettings.multipleKeybinds.getValue()) {
            for (Module module : ModuleManager.INSTANCE.getModules())
                if (module.getKey() == value && value != -1) {
                    module.setKey(-1);
                    ChatUtil.info(Component.translatable("sputnik.setting.key.reset", module.getDisplayName()));
                }
        }

        super.setValue(value);
    }

    public boolean isDown() {
        return KeyUtil.isKeyDown(this.value);
    }

    public String getKeyName() {
        return KeyUtil.getKeyName(value);
    }
}
