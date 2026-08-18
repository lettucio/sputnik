package me.retucio.sputnik.ui.widgets;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;


public abstract class Panel<B extends Button> extends Widget  {

    // el título se resuelve al pintarlo, no al construir el marco: los marcos se crean en
    // la inicialización del mod, cuando el idioma todavía no ha cargado, así que guardar el
    // texto ya traducido dejaba los títulos en español para siempre (y no cambiaban aunque
    // se cambiara el idioma del juego en marcha)
    private Supplier<String> title;

    protected final List<B> buttons = new ArrayList<>();
    protected List<B> visibleButtons = new ArrayList<>();

    protected int renderY;
    protected int totalHeight = 0;

    protected int dragX, dragY;
    protected boolean dragging;

    public Panel(String title, int x, int y, int w, int h) {
        this(() -> title, x, y, w, h);
    }

    public Panel(Supplier<String> title, int x, int y, int w, int h) {
        super(x, y, w, h);
        this.title = title;
    }

    public String getTitle() {
        return title.get();
    }

    protected void setTitle(Supplier<String> title) {
        this.title = title;
    }

    public void drawTooltips(GuiGraphicsExtractor gui, int mouseX, int mouseY) {
        for (Button button : visibleButtons) button.drawTooltip(gui, mouseX, mouseY);
    }

    protected abstract void updateWidth();

    @Override
    // verificar si el puntero del ratón se encuentra encima
    public boolean isHovered(int mouseX, int mouseY) {
        return mouseX > x && mouseX < x + w
                && mouseY > renderY && mouseY < renderY + h;
    }

    public void updateRenderY(int scrollOffset) {
        renderY = y - scrollOffset;
    }

    public List<B> getButtons() { return buttons; }
    public List<B> getVisibleButtons() { return visibleButtons; }

    public int getRenderY() { return renderY; }
    public void setRenderY(int renderY) { this.renderY = renderY; }

    public int getTotalHeight() { return totalHeight; }
    public void setTotalHeight(int totalHeight) { this.totalHeight = totalHeight; }
}
