package me.retucio.sputnik.ui.hud.elements;

import me.retucio.sputnik.module.Module;
import me.retucio.sputnik.module.ModuleManager;
import me.retucio.sputnik.module.modules.client.Hud;
import me.retucio.sputnik.ui.hud.HudElement;
import me.retucio.sputnik.ui.hud.HudEditor;
import me.retucio.sputnik.ui.hud.HudRenderer;
import me.retucio.sputnik.util.Colors;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class ArrayListElement extends HudElement {

    public ArrayListElement() {
        super("arraylist", 2, 2);
    }

    private List<Module> getSortedModules() {
        List<Module> sorted = ModuleManager.INSTANCE.getModules().stream()
                .filter(Module::isEnabled)
                .sorted(Comparator.comparingInt((Module m) -> mc.font.width(m.getName())))
                .collect(Collectors.toList());

        return isLowerHalf()
                ? sorted
                : sorted.reversed();
    }

    private boolean isRightHalf() {
        return x > mc.getWindow().getGuiScaledWidth() / 2;
    }

    private boolean isLowerHalf() {
        return y > mc.getWindow().getGuiScaledHeight() / 2;
    }

    @Override
    public void renderInGame(GuiGraphicsExtractor gui, float delta, Hud hud) {
        List<Module> modules = getSortedModules();
        boolean shadow = hud != null && hud.shadow.getValue();
        int lineHeight = mc.font.lineHeight + 1;

        if (modules.isEmpty()) {
            w = 0;
            h = 0;
            return;
        }

        boolean rightAlign = isRightHalf();
        int maxWidth = mc.font.width(modules.getFirst().getDisplayName());  // widest = first
        int currY = y;

        for (Module module : modules) {
            if (!module.isVisible()) continue;

            String name = module.getDisplayName();
            int textWidth = mc.font.width(name);
            int drawX = rightAlign
                    ? x + (maxWidth - textWidth)
                    : x;

            int color = module.getArraylistColor().getRGB();
            HudRenderer.INSTANCE.drawSnappedText(gui, name, drawX, currY, color, shadow);

            currY += lineHeight;
        }

        w = maxWidth;
        h = currY - y - 1;
    }

    @Override
    public void renderInEditor(GuiGraphicsExtractor gui, Hud hud) {
        drawEditorBackground(gui);
        renderInGame(gui, 0, hud);
    }

    protected void drawEditorBackground(GuiGraphicsExtractor gui) {
        int bgColor = visible ? Colors.visibleHudElementColor.getRGB() : Colors.disabledHudElementColor.getRGB();
        int outlineColor = HudEditor.INSTANCE != null && HudEditor.INSTANCE.isSelected(this)
                ? Colors.selectedHudElementOutlineColor.getRGB()
                : Colors.unselectedHudElementOutlineColor.getRGB();

        gui.fill(x - 1, y - 1, x + w + 1, y + h + 1, bgColor);
        gui.fill(x - 1, y - 1, x + w + 1, y, outlineColor);
        gui.fill(x - 1, y + h, x + w + 1, y + h + 1, outlineColor);
        gui.fill(x - 1, y, x, y + h, outlineColor);
        gui.fill(x + w, y, x + w + 1, y + h, outlineColor);
    }

    @Override
    public List<Component> getTooltip() {
        return List.of(
                Component.translatable("sputnik.hud.element.arraylist.name"),
                Component.translatable("sputnik.hud.element.arraylist.desc")
        );
    }
}