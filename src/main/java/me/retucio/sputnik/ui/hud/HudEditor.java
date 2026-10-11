package me.retucio.sputnik.ui.hud;

import me.retucio.sputnik.config.ConfigManager;
import me.retucio.sputnik.module.ModuleManager;
import me.retucio.sputnik.module.modules.client.Hud;
import me.retucio.sputnik.util.Colors;
import me.retucio.sputnik.util.KeyUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import com.mojang.blaze3d.platform.InputConstants;

import java.util.ArrayList;
import java.util.List;


// editor de elementos del hud, compartido entre su propia pantalla y la pestaña de la interfaz
public class HudEditor {

    public static HudEditor INSTANCE;

    private static final Minecraft mc = Minecraft.getInstance();

    private final List<HudElement> elements = new ArrayList<>();
    @Nullable private HudElement selected = null;

    private boolean dragging = false;
    private int dragX, dragY;

    public void setElements(List<HudElement> elements) {
        this.elements.clear();
        this.elements.addAll(elements);
    }

    public void render(GuiGraphicsExtractor gui, int mouseX, int mouseY) {
        Hud hud = ModuleManager.INSTANCE.getModuleByClass(Hud.class);

        if (hud.axialMovement.getValue() && dragging && selected != null) {
            int centerX = mc.getWindow().getGuiScaledWidth() / 2;
            if (Math.abs(centerX - mouseX) < hud.axisOffset.getValue()) {
                dragX = mouseX - centerX + selected.getW() / 2;
                gui.verticalLine(centerX, 0, mc.getWindow().getGuiScaledHeight(), Colors.CELESTE.getRGB());
            }

            int centerY = mc.getWindow().getGuiScaledHeight() / 2;
            if (Math.abs(centerY - mouseY) < hud.axisOffset.getValue()) {
                dragY = mouseY - centerY + selected.getH() / 2;
                gui.horizontalLine(0, mc.getWindow().getGuiScaledWidth(), centerY, Colors.CELESTE.getRGB());
            }
        }

        for (HudElement element : elements) element.renderInEditor(gui, hud);

        if (dragging) return;

        for (HudElement element : elements) {
            if (!element.isVisible() || !element.isHovered(mouseX, mouseY)) continue;

            List<Component> tooltip = element.getTooltip();
            if (!tooltip.isEmpty())
                gui.setComponentTooltipForNextFrame(mc.font, tooltip, mouseX + 7, mouseY + 20);
            break;
        }
    }

    public boolean mouseClicked(int mouseX, int mouseY, int button) {
        for (HudElement element : elements) {
            if (!element.isHovered(mouseX, mouseY)) continue;
            selected = element;

            if (button == 0) {
                dragging = true;
                dragX = mouseX - element.getX();
                dragY = mouseY - element.getY();

                elements.remove(element);
                elements.add(element);
                return true;
            }

            if (button == 1) {
                if (KeyUtil.isShiftDown()) selected.resetPosition();
                else selected.setVisible(!selected.isVisible());

                saveElement(selected);
                return true;
            }
        }

        return false;
    }

    public boolean mouseDragged(int mouseX, int mouseY, int button) {
        if (!dragging || selected == null || button != 0) return false;

        int width = mc.getWindow().getGuiScaledWidth();
        int height = mc.getWindow().getGuiScaledHeight();

        selected.setPosition(
                Math.clamp(mouseX - dragX, 1, width - selected.getW() - 1),
                Math.clamp(mouseY - dragY, 1, height - selected.getH() - 1));
        return true;
    }

    public boolean mouseReleased(int button) {
        if (dragging && button == 0) {
            dragging = false;
            if (selected != null) saveElement(selected);
            return true;
        }

        selected = null;
        return false;
    }

    public void onKey(int key) {
        Hud hud = ModuleManager.INSTANCE.getModuleByClass(Hud.class);
        if (!hud.arrowMovement.getValue() || selected == null) return;

        int offset = hud.arrowOffset.getIntValue();
        switch (key) {
            case InputConstants.KEY_UP -> selected.setY(Math.max(1, selected.getY() - offset));
            case InputConstants.KEY_DOWN -> selected.setY(Math.min(
                    mc.getWindow().getGuiScaledHeight() - selected.getH() + 1, selected.getY() + offset));
            case InputConstants.KEY_LEFT -> selected.setX(Math.max(1, selected.getX() - offset));
            case InputConstants.KEY_RIGHT -> selected.setX(Math.min(
                    mc.getWindow().getGuiScaledWidth() - selected.getW() + 1, selected.getX() + offset));
        }
    }

    public void saveAll() {
        for (HudElement element : elements) writeElement(element);
        ConfigManager.INSTANCE.save();
    }

    private void saveElement(HudElement element) {
        writeElement(element);
        ConfigManager.INSTANCE.save();
    }

    private static void writeElement(HudElement element) {
        ConfigManager.INSTANCE.setHudPosition(element.getId(), element.getX(), element.getY());
        ConfigManager.INSTANCE.setHudVisibility(element.getId(), element.isVisible());
    }

    public boolean isSelected(HudElement element) {
        return selected == element;
    }

    public void unselect() {
        selected = null;
        dragging = false;
    }
}
