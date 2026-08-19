package me.retucio.sputnik.ui.widgets.misc;

import me.retucio.sputnik.ui.screen.Tab;
import me.retucio.sputnik.ui.widgets.Widget;
import me.retucio.sputnik.util.Colors;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.function.Consumer;


public class TabBarWidget extends Widget {

    private static final int PADDING = 14;

    private Tab selected = Tab.MODULES;
    private final Consumer<Tab> onLeave;

    public TabBarWidget(Consumer<Tab> onLeave) {
        super(0, 0, 0, 20);
        this.onLeave = onLeave;
    }

    @Override
    public void render(GuiGraphicsExtractor gui, int mouseX, int mouseY, float delta) {
        w = totalWidth();
        x = (mc.getWindow().getGuiScaledWidth() - w) / 2;
        y = 0;

        gui.fill(x, 0, x + w, h, Colors.panelBgColor.getRGB());

        int tabX = x;
        for (Tab tab : Tab.values()) {
            int tabW = widthOf(tab);
            boolean hovered = isTabHovered(tabX, tabW, mouseX, mouseY);

            if (tab == selected) gui.fill(tabX, 0, tabX + tabW, h, Colors.mainColor.getRGB());
            else if (hovered) gui.fill(tabX, 0, tabX + tabW, h, Colors.buttonColor.brighter().getRGB());

            gui.text(mc.font, tab.getDisplayName(),
                    tabX + (tabW - mc.font.width(tab.getDisplayName())) / 2,
                    h / 2 - mc.font.lineHeight / 2,
                    -1, true);

            tabX += tabW;
        }
    }

    // devuelve si el clic era para la barra, para que no llegue también al contenido
    public boolean handleClick(int mouseX, int mouseY, int button) {
        if (mouseY > h || mouseX < x || mouseX > x + totalWidth()) return false;
        if (button != 0) return true;

        int tabX = x;
        for (Tab tab : Tab.values()) {
            int tabW = widthOf(tab);
            if (isTabHovered(tabX, tabW, mouseX, mouseY)) {
                select(tab);
                return true;
            }
            tabX += tabW;
        }
        return true;
    }

    public void select(Tab tab) {
        if (selected == tab) return;

        Tab previous = selected;
        selected = tab;
        onLeave.accept(previous);
    }

    private boolean isTabHovered(int tabX, int tabW, int mouseX, int mouseY) {
        return mouseX >= tabX && mouseX < tabX + tabW && mouseY >= 0 && mouseY < h;
    }

    private int widthOf(Tab tab) {
        return mc.font.width(tab.getDisplayName()) + PADDING * 2;
    }

    private int totalWidth() {
        int total = 0;
        for (Tab tab : Tab.values()) total += widthOf(tab);
        return total;
    }

    public Tab getSelected() {
        return selected;
    }
}
