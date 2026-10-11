package me.retucio.sputnik.ui.widgets.buttons.settings;

import me.retucio.sputnik.module.setting.settings.FileSetting;
import me.retucio.sputnik.ui.screen.ClickGui;
import me.retucio.sputnik.ui.widgets.buttons.SettingButton;
import me.retucio.sputnik.ui.widgets.panels.SettingsPanel;
import me.retucio.sputnik.util.Colors;
import me.retucio.sputnik.util.KeyUtil;
import me.retucio.sputnik.util.MiscUtil;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.language.I18n;

import org.jetbrains.annotations.Nullable;

import com.mojang.blaze3d.platform.InputConstants;
import java.awt.FileDialog;
import java.awt.Frame;

import java.awt.*;
import java.nio.file.Path;


public class FileButton extends SettingButton<FileSetting> {

    private boolean typing;
    private final FileSetting setting;
    private final StringBuilder buffer = new StringBuilder();

    public FileButton(FileSetting setting, SettingsPanel parent, int offset) {
        super(setting, parent, offset);
        this.setting = setting;
    }

    @Override
    public void render(GuiGraphicsExtractor gui, int mouseX, int mouseY, float delta) {
        // fondo
        int bgColor = isHovered(mouseX, mouseY)
                ? Colors.buttonColor.brighter().getRGB()
                : Colors.buttonColor.getRGB();
        gui.fill(x, y, x + w - 20, y + h, bgColor);

        // botón de navegar
        int browseButtonColor = isBrowseButtonHovered(mouseX, mouseY)
                ? Colors.buttonColor.brighter().getRGB()
                : Colors.buttonColor.getRGB();
        gui.fill(x + w - 20, y, x + w, y + h, browseButtonColor);
        gui.text(mc.font, "...", x + w - 20 + (20 - mc.font.width("...")) / 2, y + 3, -1, true);

        // texto
        String label = setting.getName() + ": " + (typing ? buffer + "_" : setting.getValue());
        gui.text(mc.font, label, x + 5, y + 3, -1, true);
    }

    @Override
    public void mouseClicked(int mouseX, int mouseY, int button) {
        if (isHovered(mouseX, mouseY) && ClickGui.INSTANCE.trySelect(this)) {
            if (button == 0) {
                typing = true;
                buffer.setLength(0);
                buffer.append(setting.getValue());  // precargar valor anterior
            } else if (button == 1 && KeyUtil.isShiftDown()) {
                typing = false;
                setting.reset();
            }
        } else {
            typing = false;
            if (isBrowseButtonHovered(mouseX, mouseY)) {
                Path path = pickFile();
                if (path != null) {
                    setting.setValue(path.toString());
                }
            }
        }
    }

    @Override
    public void onKey(int key, int action) {
        if (!typing || action == InputConstants.RELEASE) return;

        // pegar con ctrl + v
        if (key == InputConstants.KEY_V && KeyUtil.isKeyDown(InputConstants.KEY_LCONTROL)) {
            paste();
            return;
        }

        switch (key) {  // casos para teclas especiales como enter, escape o borrar
            case InputConstants.KEY_RETURN -> {
                setting.setValue(buffer.toString());
                typing = false;
            } case InputConstants.KEY_BACKSPACE -> {
                onBackspace();
            } case InputConstants.KEY_ESCAPE -> {
                typing = false;
            } case InputConstants.KEY_SPACE -> {
                charTyped(' ');
            } default -> {
                String c = KeyUtil.getKeyName(key);
                if (c.length() == 1) {
                    if (KeyUtil.isShiftDown())
                        charTyped(KeyUtil.shiftKey(c).charAt(0));
                    else
                        charTyped(c.toLowerCase().charAt(0));
                }
            }
        }
    }

    private void charTyped(char c) {
        if (!typing) return;
        buffer.append(c);

        if (mc.font.width(setting.getName() + ": " + buffer + "_") > w - 8) {
            onBackspace();
        }
    }

    public boolean isFocused() {
        return typing;
    }

    public void onBackspace() {
        MiscUtil.backspace(buffer);
    }

    public void paste() {
        buffer.append(MiscUtil.getPasteContent(100));
    }

    private boolean isBrowseButtonHovered(int mx, int my) {
        return mx >= x + w - 20 && mx <= x + w
            && my >= y && my <= y + h;
    }

    @Override
    public boolean isHovered(int mx, int my) {
        return mx > x && mx < x + w - 20
            && my > y && my <= y + h;
    }

    @Nullable
    public Path pickFile() {
        FileDialog dialog = new FileDialog((Frame) null,
                I18n.get("sputnik.filesetting.choose"), FileDialog.LOAD);
        String initial = setting.isDirectory()
                ? setting.getValue()
                : setting.getPath().getParent().toString();
        dialog.setDirectory(initial);
        dialog.setVisible(true);
        String file = dialog.getFile();
        return file == null ? null : Path.of(dialog.getDirectory(), file);
    }
}
