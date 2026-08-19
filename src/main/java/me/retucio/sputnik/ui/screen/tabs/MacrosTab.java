package me.retucio.sputnik.ui.screen.tabs;

import me.retucio.sputnik.macro.Macro;
import me.retucio.sputnik.macro.MacroManager;
import me.retucio.sputnik.ui.widgets.misc.TextFieldWidget;
import me.retucio.sputnik.util.Colors;
import me.retucio.sputnik.util.KeyUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;


public class MacrosTab {

    private static final Minecraft mc = Minecraft.getInstance();

    private static final int LIST_WIDTH = 180;
    private static final int LINES_WIDTH = 280;
    private static final int GAP = 12;
    private static final int ROW_HEIGHT = 18;
    private static final int TOP = 46;

    private final TextFieldWidget nameField = new TextFieldWidget(
            () -> "sputnik.ui.macros.nameplaceholder", 0, 0, LIST_WIDTH - 24, ROW_HEIGHT)
            .maxLength(32)
            .onSubmit(this::create);

    private final TextFieldWidget lineField = new TextFieldWidget(
            () -> "sputnik.ui.macros.lineplaceholder", 0, 0, LINES_WIDTH - 24, ROW_HEIGHT)
            .maxLength(256)
            .onSubmit(this::addLine);

    @Nullable private Macro selected = null;
    @Nullable private Macro listening = null;

    public void render(GuiGraphicsExtractor gui, int mouseX, int mouseY, float delta) {
        List<Macro> macros = MacroManager.INSTANCE.getMacros();
        if (selected != null && !macros.contains(selected)) selected = null;

        int listX = listX();

        gui.text(mc.font, Component.translatable("sputnik.ui.macros.title"),
                listX, TOP - 14, Colors.mainColor.getRGB(), true);

        nameField.setX(listX);
        nameField.setY(TOP);
        nameField.render(gui, mouseX, mouseY, delta);

        int addX = listX + LIST_WIDTH - 20;
        gui.fill(addX, TOP, addX + 20, TOP + ROW_HEIGHT,
                isAddHovered(mouseX, mouseY) ? Colors.buttonColor.brighter().getRGB() : Colors.buttonColor.getRGB());
        gui.text(mc.font, "+", addX + 8, TOP + ROW_HEIGHT / 2 - mc.font.lineHeight / 2, -1, true);

        drawHint(gui, Component.translatable("sputnik.ui.macros.instructions"), listX, LIST_WIDTH);

        int rowY = listTop();
        if (macros.isEmpty())
            gui.text(mc.font, Component.translatable("sputnik.ui.macros.empty"),
                    listX, rowY + 4, Colors.instructionsTextColor.getRGB(), true);

        for (Macro macro : macros) {
            boolean hovered = isHovered(listX, rowY, LIST_WIDTH, mouseX, mouseY);
            int color = macro == selected ? Colors.mainColor.getRGB()
                    : (hovered ? Colors.buttonColor.brighter().getRGB() : Colors.buttonColor.getRGB());
            gui.fill(listX, rowY, listX + LIST_WIDTH, rowY + ROW_HEIGHT, color);

            String key = macro == listening
                    ? Component.translatable("sputnik.ui.macros.presskey").getString()
                    : KeyUtil.getKeyName(macro.getKey());

            gui.text(mc.font, trim(macro.getName(), LIST_WIDTH - mc.font.width(key) - 15), listX + 5,
                    rowY + ROW_HEIGHT / 2 - mc.font.lineHeight / 2, -1, true);
            gui.text(mc.font, key, listX + LIST_WIDTH - mc.font.width(key) - 5,
                    rowY + ROW_HEIGHT / 2 - mc.font.lineHeight / 2, Colors.instructionsTextColor.getRGB(), true);

            rowY += ROW_HEIGHT + 2;
        }

        renderLines(gui, mouseX, mouseY, delta);
    }

    private void renderLines(GuiGraphicsExtractor gui, int mouseX, int mouseY, float delta) {
        if (selected == null) return;

        int x = linesX();

        gui.text(mc.font, selected.getName(), x, TOP - 14, Colors.mainColor.getRGB(), true);

        lineField.setX(x);
        lineField.setY(TOP);
        lineField.render(gui, mouseX, mouseY, delta);

        int addX = x + LINES_WIDTH - 20;
        gui.fill(addX, TOP, addX + 20, TOP + ROW_HEIGHT,
                isAddLineHovered(mouseX, mouseY) ? Colors.buttonColor.brighter().getRGB() : Colors.buttonColor.getRGB());
        gui.text(mc.font, "+", addX + 8, TOP + ROW_HEIGHT / 2 - mc.font.lineHeight / 2, -1, true);

        drawHint(gui, Component.translatable("sputnik.ui.macros.lineinstructions"), x, LINES_WIDTH);

        int rowY = listTop();
        for (String line : selected.getLines()) {
            boolean hovered = isHovered(x, rowY, LINES_WIDTH, mouseX, mouseY);
            gui.fill(x, rowY, x + LINES_WIDTH, rowY + ROW_HEIGHT,
                    hovered ? Colors.buttonColor.brighter().getRGB() : Colors.buttonColor.getRGB());
            gui.text(mc.font, trim(line, LINES_WIDTH - 10), x + 5,
                    rowY + ROW_HEIGHT / 2 - mc.font.lineHeight / 2, -1, true);
            rowY += ROW_HEIGHT + 2;
        }
    }

    public void mouseClicked(int mouseX, int mouseY, int button) {
        nameField.mouseClicked(mouseX, mouseY, button);
        lineField.mouseClicked(mouseX, mouseY, button);

        if (button == 0 && isAddHovered(mouseX, mouseY)) {
            create(nameField.getText().trim());
            nameField.clear();
            return;
        }

        if (button == 0 && selected != null && isAddLineHovered(mouseX, mouseY)) {
            addLine(lineField.getText().trim());
            lineField.clear();
            return;
        }

        int rowY = listTop();
        for (Macro macro : new ArrayList<>(MacroManager.INSTANCE.getMacros())) {
            if (isHovered(listX(), rowY, LIST_WIDTH, mouseX, mouseY)) {
                onMacroClicked(macro, button);
                return;
            }
            rowY += ROW_HEIGHT + 2;
        }

        if (selected == null) return;

        rowY = listTop();
        for (String line : new ArrayList<>(selected.getLines())) {
            if (isHovered(linesX(), rowY, LINES_WIDTH, mouseX, mouseY)) {
                if (button == 1 && KeyUtil.isShiftDown()) {
                    selected.getLines().remove(line);
                    MacroManager.INSTANCE.save();
                }
                return;
            }
            rowY += ROW_HEIGHT + 2;
        }
    }

    private void onMacroClicked(Macro macro, int button) {
        switch (button) {
            case 0 -> selected = macro;
            case 1 -> {
                if (KeyUtil.isShiftDown()) {
                    MacroManager.INSTANCE.remove(macro);
                    if (selected == macro) selected = null;
                    if (listening == macro) listening = null;
                } else {
                    listening = macro;
                }
            }
        }
    }

    private void create(String name) {
        if (name.isEmpty()) return;

        Macro macro = new Macro(name);
        if (MacroManager.INSTANCE.add(macro)) selected = macro;
    }

    private void addLine(String line) {
        if (selected == null || line.isEmpty()) return;
        selected.getLines().add(line);
        MacroManager.INSTANCE.save();
    }

    public void onKey(int key, int action) {
        if (listening != null && action != GLFW.GLFW_RELEASE) {
            listening.setKey(key == GLFW.GLFW_KEY_ESCAPE ? GLFW.GLFW_KEY_UNKNOWN : key);
            listening = null;
            MacroManager.INSTANCE.save();
            return;
        }

        nameField.onKey(key, action);
        lineField.onKey(key, action);
    }

    public boolean isCapturingInput() {
        return listening != null || nameField.isFocused() || lineField.isFocused();
    }

    private static int listX() {
        return (mc.getWindow().getGuiScaledWidth() - (LIST_WIDTH + GAP + LINES_WIDTH)) / 2;
    }

    private static int linesX() {
        return listX() + LIST_WIDTH + GAP;
    }

    private static void drawHint(GuiGraphicsExtractor gui, Component hint, int x, int width) {
        int y = hintTop();
        for (FormattedCharSequence line : mc.font.split(hint, width)) {
            gui.text(mc.font, line, x, y, Colors.instructionsTextColor.getRGB(), true);
            y += mc.font.lineHeight;
        }
    }

    private static String trim(String text, int maxWidth) {
        if (mc.font.width(text) <= maxWidth) return text;
        return mc.font.plainSubstrByWidth(text, maxWidth - mc.font.width("...")) + "...";
    }

    private static int hintTop() {
        return TOP + ROW_HEIGHT + 6;
    }

    // las dos columnas arrancan bajo la pista más alta, para que ninguna se le meta encima
    private static int listTop() {
        int lines = Math.max(
                mc.font.split(Component.translatable("sputnik.ui.macros.instructions"), LIST_WIDTH).size(),
                mc.font.split(Component.translatable("sputnik.ui.macros.lineinstructions"), LINES_WIDTH).size());
        return hintTop() + lines * mc.font.lineHeight + 6;
    }

    private static boolean isHovered(int x, int rowY, int width, int mouseX, int mouseY) {
        return mouseX >= x && mouseX < x + width && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT;
    }

    private static boolean isAddHovered(int mouseX, int mouseY) {
        int addX = listX() + LIST_WIDTH - 20;
        return mouseX >= addX && mouseX < addX + 20 && mouseY >= TOP && mouseY < TOP + ROW_HEIGHT;
    }

    private static boolean isAddLineHovered(int mouseX, int mouseY) {
        int addX = linesX() + LINES_WIDTH - 20;
        return mouseX >= addX && mouseX < addX + 20 && mouseY >= TOP && mouseY < TOP + ROW_HEIGHT;
    }
}
