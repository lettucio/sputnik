package me.retucio.sputnik.macro;

import me.retucio.sputnik.config.ConfigManager;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.InputConstants;

import java.util.ArrayList;
import java.util.List;


public class MacroManager {

    public static MacroManager INSTANCE;

    private final List<Macro> macros = new ArrayList<>();

    // para evitar disparar un macro que presiona su propia tecla infinitamente
    private boolean running = false;

    public boolean add(Macro macro) {
        if (getByName(macro.getName()) != null) return false;
        macros.add(macro);
        save();
        return true;
    }

    public void remove(Macro macro) {
        macros.remove(macro);
        save();
    }

    public Macro getByName(String name) {
        for (Macro macro : macros) {
            if (macro.getName().equalsIgnoreCase(name)) return macro;
        }
        return null;
    }

    public boolean onKeyPress(int key) {
        if (running || key == InputConstants.UNKNOWN.getValue() || Minecraft.getInstance().gui.screen() != null) return false;

        running = true;
        try {
            boolean ran = false;
            for (Macro macro : new ArrayList<>(macros)) {
                if (macro.getKey() != key) continue;
                macro.run();
                ran = true;
            }
            return ran;
        } finally {
            running = false;
        }
    }

    public void setMacros(List<Macro> macros) {
        this.macros.clear();
        this.macros.addAll(macros);
    }

    public void save() {
        if (ConfigManager.INSTANCE != null) ConfigManager.INSTANCE.setMacros(macros);
    }

    public List<Macro> getMacros() {
        return macros;
    }
}
