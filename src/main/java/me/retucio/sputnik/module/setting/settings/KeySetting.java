package me.retucio.sputnik.module.setting.settings;

import com.mojang.blaze3d.platform.InputConstants;
import me.retucio.sputnik.config.ConfigManager;
import me.retucio.sputnik.module.Module;
import me.retucio.sputnik.module.ModuleManager;
import me.retucio.sputnik.module.setting.Setting;
import me.retucio.sputnik.ui.widgets.panels.settings.ClientSettingsPanel;
import me.retucio.sputnik.util.ChatUtil;
import me.retucio.sputnik.util.KeyUtil;
import net.minecraft.network.chat.Component;


public class KeySetting extends Setting<Integer> {

    public KeySetting(String name, String description, int defaultKey) {
        super(name, description, defaultKey);
        this.value = defaultKey;
        this.defaultValue = defaultKey;
    }

    @Override
    public void setValue(Integer value) {
        if (this.value.equals(value)) return;

        if (value == InputConstants.KEY_ESCAPE) {
            this.value = InputConstants.UNKNOWN.getValue();  // asignar la tecla ESC a deshabilitar la tecla
            fireUpdateEvent();
            if (updateListener != null) updateListener.accept(this.value);
            return;
        }

        if (ModuleManager.INSTANCE != null && !ConfigManager.INSTANCE.isApplying()
                && !ClientSettingsPanel.clientSettings.multipleKeybinds.getValue()
        ) {
            for (Module module : ModuleManager.INSTANCE.getModules())
                if (module.getKey() == value && value != InputConstants.UNKNOWN.getValue()) {
                    module.setKey(InputConstants.UNKNOWN.getValue());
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
