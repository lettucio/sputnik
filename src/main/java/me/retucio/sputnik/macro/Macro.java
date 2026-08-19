package me.retucio.sputnik.macro;

import me.retucio.sputnik.util.ChatUtil;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;


public class Macro {

    private String name;
    private int key;
    private final List<String> lines = new ArrayList<>();

    private boolean searchMatch = true;

    public Macro(String name) {
        this(name, GLFW.GLFW_KEY_UNKNOWN, List.of());
    }

    public Macro(String name, int key, List<String> lines) {
        this.name = name;
        this.key = key;
        this.lines.addAll(lines);
    }

    // cada línea se manda como si el usuario la hubiera escrito en el chat, así que valen
    // comandos del mod, comandos del servidor y mensajes normales
    public void run() {
        if (Minecraft.getInstance().player == null) return;
        for (String line : lines) {
            if (!line.isBlank()) ChatUtil.simulateChatMessage(line);
        }
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public int getKey() { return key; }
    public void setKey(int key) { this.key = key; }

    public List<String> getLines() { return lines; }

    public void setLines(List<String> lines) {
        this.lines.clear();
        this.lines.addAll(lines);
    }

    public boolean isSearchMatch() { return searchMatch; }
    public void setSearchMatch(boolean searchMatch) { this.searchMatch = searchMatch; }
}
