package me.retucio.sputnik.macro;

import me.retucio.sputnik.util.ChatUtil;
import me.retucio.sputnik.util.KeyUtil;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.InputConstants;

import java.util.ArrayList;
import java.util.List;


public abstract class Macro {

    protected String name;
    protected int key;

    protected Macro(String name, int key) {
        this.name = name;
        this.key = key;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public int getKey() { return key; }
    public void setKey(int key) { this.key = key; }

    private boolean searchMatch = true;
    public boolean isSearchMatch() { return searchMatch; }
    public void setSearchMatch(boolean searchMatch) { this.searchMatch = searchMatch; }

    public abstract void run();


    // cada línea se manda como si el usuario la hubiera escrito en el chat, así que valen
    // comandos del mod, comandos del servidor y mensajes normales
    public static class Chat extends Macro {

        private final List<String> lines = new ArrayList<>();

        public Chat(String name) {
            this(name, InputConstants.UNKNOWN.getValue(), List.of());
        }

        public Chat(String name, int key, List<String> lines) {
            super(name, key);
            this.lines.addAll(lines);
        }

        @Override
        public void run() {
            if (Minecraft.getInstance().player == null) return;
            for (String line : lines) {
                if (!line.isBlank()) ChatUtil.simulateChatMessage(line);
            }
        }

        public List<String> getLines() {
            return lines;
        }

        public void setLines(List<String> lines) {
            this.lines.clear();
            this.lines.addAll(lines);
        }
    }


    public static class Keybind extends Macro {

        private final List<Key> keys = new ArrayList<>();

        public Keybind(String name) {
            this(name, InputConstants.UNKNOWN.getValue(), List.of());
        }

        public Keybind(String name, int key, List<Key> keys) {
            super(name, key);
            this.keys.addAll(keys);
        }

        @Override
        public void run() {
            for (Key k : keys) {
                k.use();
            }
        }

        public List<Key> getKeys() {
            return keys;
        }

        public void setKeys(List<Key> keys) {
            this.keys.clear();
            this.keys.addAll(keys);
        }

        public record Key(int key, int action) {
            public void use() {
                KeyUtil.pressKey(key, action);
            }
        }
    }
}