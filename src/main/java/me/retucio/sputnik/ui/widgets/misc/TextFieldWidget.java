package me.retucio.sputnik.ui.widgets.misc;

import me.retucio.sputnik.ui.widgets.Widget;
import me.retucio.sputnik.util.Colors;
import me.retucio.sputnik.util.KeyUtil;
import me.retucio.sputnik.util.MiscUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.platform.InputConstants;

import java.awt.Color;
import java.util.function.Consumer;
import java.util.function.Supplier;


public class TextFieldWidget extends Widget {

    private final StringBuilder buffer = new StringBuilder();
    private final Supplier<String> placeholder;

    private boolean focused;
    private int maxLength = 64;
    private Consumer<String> onSubmit;

    public TextFieldWidget(Supplier<String> placeholder, int x, int y, int w, int h) {
        super(x, y, w, h);
        this.placeholder = placeholder;
    }

    public TextFieldWidget maxLength(int maxLength) {
        this.maxLength = maxLength;
        return this;
    }

    public TextFieldWidget onSubmit(Consumer<String> onSubmit) {
        this.onSubmit = onSubmit;
        return this;
    }

    @Override
    public void render(GuiGraphicsExtractor gui, int mouseX, int mouseY, float delta) {
        Color bg = focused
                ? Colors.buttonColor.darker()
                : (isHovered(mouseX, mouseY) ? Colors.buttonColor.brighter() : Colors.buttonColor);
        gui.fill(x, y, x + w, y + h, bg.getRGB());

        boolean empty = buffer.isEmpty();
        Component label = (!focused && empty)
                ? Component.literal(ChatFormatting.ITALIC.toString()).append(Component.translatable(placeholderKey()))
                : Component.literal(focused ? buffer + "_" : buffer.toString());

        gui.text(mc.font, label,
                x + 5, y + h / 2 - mc.font.lineHeight / 2,
                (empty && !focused) ? Color.LIGHT_GRAY.getRGB() : -1, true);
    }

    private String placeholderKey() {
        return placeholder.get();
    }

    @Override
    public void mouseClicked(int mouseX, int mouseY, int button) {
        focused = button == 0 && isHovered(mouseX, mouseY);
    }

    @Override
    public void mouseReleased(int mouseX, int mouseY, int button) {}

    @Override
    public void onKey(int key, int action) {
        if (!focused || action == InputConstants.RELEASE) return;

        if (key == InputConstants.KEY_V && KeyUtil.isKeyDown(InputConstants.KEY_LCONTROL)) {
            buffer.append(MiscUtil.getPasteContent(maxLength - buffer.length()));
            return;
        }

        switch (key) {
            case InputConstants.KEY_RETURN -> submit();
            case InputConstants.KEY_ESCAPE -> {
                buffer.setLength(0);
                focused = false;
            }
            case InputConstants.KEY_BACKSPACE -> MiscUtil.backspace(buffer);
            case InputConstants.KEY_SPACE -> charTyped(' ');
            default -> {
                String c = KeyUtil.getKeyName(key);
                if (c.length() == 1)
                    charTyped(KeyUtil.isShiftDown() ? KeyUtil.shiftKey(c).charAt(0) : c.toLowerCase().charAt(0));
            }
        }
    }

    private void submit() {
        String text = buffer.toString().trim();
        if (!text.isEmpty() && onSubmit != null) onSubmit.accept(text);
        buffer.setLength(0);
        focused = false;
    }

    private void charTyped(char c) {
        if (buffer.length() >= maxLength) return;
        buffer.append(c);
        if (mc.font.width(buffer + "_") > w - 10) MiscUtil.backspace(buffer);
    }

    @Override
    public boolean isHovered(int mouseX, int mouseY) {
        return mouseX > x && mouseX < x + w && mouseY > y && mouseY < y + h;
    }

    public String getText() { return buffer.toString(); }
    public void setText(String text) {
        buffer.setLength(0);
        buffer.append(text.length() > maxLength ? text.substring(0, maxLength) : text);
    }

    public void clear() { buffer.setLength(0); }

    public boolean isFocused() { return focused; }
    public void setFocused(boolean focused) { this.focused = focused; }
}
