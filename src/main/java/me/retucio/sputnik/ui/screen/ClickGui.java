package me.retucio.sputnik.ui.screen;

import com.github.retucio.neutrino.EventListener;

import me.retucio.sputnik.Sputnik;
import me.retucio.sputnik.event.input.KeyEvent;
import me.retucio.sputnik.event.input.MouseClickEvent;
import me.retucio.sputnik.event.input.MouseScrollEvent;
import me.retucio.sputnik.event.sputnik.SettingsPanelEvent;
import me.retucio.sputnik.friend.Friend;
import me.retucio.sputnik.module.Category;
import me.retucio.sputnik.module.Module;
import me.retucio.sputnik.module.setting.Setting;
import me.retucio.sputnik.module.setting.settings.ColorSetting;
import me.retucio.sputnik.ui.screen.tabs.FriendsTab;
import me.retucio.sputnik.ui.widgets.buttons.settings.ListButton;
import me.retucio.sputnik.ui.widgets.buttons.ModuleButton;
import me.retucio.sputnik.ui.widgets.buttons.SettingButton;
import me.retucio.sputnik.ui.widgets.panels.settings.ClientSettingsPanel;
import me.retucio.sputnik.ui.widgets.panels.settings.ColorPickerPanel;
import me.retucio.sputnik.ui.widgets.panels.ModulePanel;
import me.retucio.sputnik.ui.widgets.panels.SettingsPanel;
import me.retucio.sputnik.ui.widgets.Button;
import me.retucio.sputnik.ui.widgets.Panel;
import me.retucio.sputnik.ui.widgets.Widget;
import me.retucio.sputnik.ui.hud.HudEditor;
import me.retucio.sputnik.ui.screen.tabs.MacrosTab;
import me.retucio.sputnik.ui.screen.tabs.ProfilesTab;
import me.retucio.sputnik.ui.widgets.misc.ScrollBarWidget;
import me.retucio.sputnik.ui.widgets.misc.SearchBarWidget;
import me.retucio.sputnik.ui.widgets.misc.TabBarWidget;
import me.retucio.sputnik.util.Colors;
import me.retucio.sputnik.util.KeyUtil;

import me.retucio.sputnik.util.MiscUtil;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;
import com.mojang.blaze3d.platform.InputConstants;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static me.retucio.sputnik.ui.widgets.panels.settings.ClientSettingsPanel.clientSettings;


/**
 * interfaz gráfica, Screen que se abre con el shift derecho por defecto. aquí se encuentran los módulos y sus ajustes.
 * @author retucio
 */

public class ClickGui extends Screen {

    private final Minecraft mc = Minecraft.getInstance();
    public static ClickGui INSTANCE;

    private boolean anyFocused;
    private @Nullable Widget selected = null;

    private final List<ModulePanel> modulePanels = new ArrayList<>();
    private final List<SettingsPanel> settingsPanels = new ArrayList<>();
    private final ClientSettingsPanel clientSettingsPanel = new ClientSettingsPanel(620, 280, 100, 20);

    private final ScrollBarWidget scrollBar = new ScrollBarWidget();
    private final SearchBarWidget searchBar = new SearchBarWidget(320, 10, 320, 20);
    private final List<Widget> miscWidgets = List.of(scrollBar, searchBar);

    private final TabBarWidget tabBar = new TabBarWidget(this::onTabLeft);
    private final ProfilesTab profilesTab = new ProfilesTab();
    private final MacrosTab macrosTab = new MacrosTab();
    private final FriendsTab friendsTab = new FriendsTab();

    private static final int PLACEMENT_SEARCH_STEP = 8;

    public ClickGui() {
        super(Component.translatable("sputnik.ui.clickgui.title"));
        Sputnik.EVENT_BUS.subscribe(this);

        int x = 4;
        for (Category category : Category.values()) {
            modulePanels.add(new ModulePanel(category, x, 40, 100, 20));
            x += 88;
        }
    }

    @Override
    public void extractRenderState(@NonNull GuiGraphicsExtractor gui) {
        int mouseX = (int) mc.mouseHandler.getScaledXPos(mc.getWindow());
        int mouseY = (int) mc.mouseHandler.getScaledYPos(mc.getWindow());
        float delta = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);

        switch (tabBar.getSelected()) {
            case MODULES -> renderModules(gui, mouseX, mouseY, delta);
            case CLIENT_SETTINGS -> renderClientSettings(gui, mouseX, mouseY, delta);
            case HUD -> renderHud(gui, mouseX, mouseY);
            case PROFILES -> profilesTab.render(gui, mouseX, mouseY, delta);
            case MACROS -> macrosTab.render(gui, mouseX, mouseY, delta);
            case FRIENDS -> friendsTab.render(gui, mouseX, mouseY, delta);
        }

        tabBar.render(gui, mouseX, mouseY, delta);

        super.extractRenderState(gui);
    }

    private void renderHud(GuiGraphicsExtractor gui, int mouseX, int mouseY) {
        gui.fill(0, 0, this.width, this.height, Colors.hudEditorScreenBackgroundColor.getRGB());
        gui.centeredText(mc.font, Component.translatable("sputnik.hud.editor.instructions"),
                this.width / 2, this.height / 2, Colors.instructionsTextColor.getRGB());

        HudEditor.INSTANCE.render(gui, mouseX, mouseY);
    }

    private void renderClientSettings(GuiGraphicsExtractor gui, int mouseX, int mouseY, float delta) {
        clientSettingsPanel.render(gui, mouseX, mouseY, delta);
        clientSettingsPanel.drawTooltips(gui, mouseX, mouseY);
        for (SettingsPanel panel : settingsPanels.reversed()) {
            if (!(panel instanceof ColorPickerPanel)) continue;
            panel.updateRenderY(0);
            panel.render(gui, mouseX, mouseY, delta);
            panel.updatePosition(mouseX, mouseY);
            panel.drawTooltips(gui, mouseX, mouseY);
        }
    }

    private void renderModules(@NonNull GuiGraphicsExtractor gui, int mouseX, int mouseY, float delta) {
        scrollBar.setWindowHeight(mc.getWindow().getGuiScaledHeight());
        scrollBar.setContentHeight(calculateContentHeight());
        scrollBar.render(gui, mouseX, mouseY, delta);

        int scrollOffset = scrollBar.getScrollOffset();

        searchBar.updateRenderY(scrollOffset);
        searchBar.render(gui, mouseX, mouseY, delta);
        searchBar.updatePosition(mouseX, mouseY);

        // actualizar la posición de renderizado vertical de los paneles cada tick
        clientSettingsPanel.updateRenderY(scrollOffset);
        for (ModulePanel mp : modulePanels) {
            mp.updateRenderY(scrollOffset);
        }
        for (SettingsPanel sp : settingsPanels) {
            sp.updateRenderY(scrollOffset);
        }

        // renderizar el panel de los ajustes de cada módulo que lo tenga abierto. se abre haciendo clic derecho sobre el módulo.
        for (SettingsPanel sp : settingsPanels.reversed()) {
            sp.render(gui, mouseX, mouseY, delta);
            sp.updatePosition(mouseX, mouseY);
        }

        // renderizar los paneles de los módulos
        for (ModulePanel mp : modulePanels) {
            mp.render(gui, mouseX, mouseY, delta);
            mp.updatePosition(mouseX, mouseY);
        }

        for (SettingsPanel sp : settingsPanels) {
            sp.drawTooltips(gui, mouseX, mouseY);
        }

        filterSearchResults();

        renderBottomGradient(gui, scrollOffset);
    }

    // renderizar un gradiente negro leve en la parte inferior de la pantalla si el contenido excede el límite inferior de la pantalla, para indicarlo visualmente
    private void renderBottomGradient(GuiGraphicsExtractor ctx, int scrollOffset) {
        int screenHeight = mc.getWindow().getGuiScaledHeight();
        int totalContentHeight = calculateContentHeight();

        if (scrollOffset + screenHeight < totalContentHeight) {
            int gradientHeight = 30;
            int startY = screenHeight - gradientHeight;

            for (int y = 0; y < gradientHeight; y++) {
                float alpha = (float) y / gradientHeight;
                int color = (int) (alpha * 0.7 * 255) << 24;

                ctx.fill(0, startY + y, mc.getWindow().getGuiScaledWidth(), startY + y + 1, color);
            }
        }
    }

    private int calculateContentHeight() {
        int bottom = mc.getWindow().getGuiScaledHeight();

        for (ModulePanel mp : modulePanels) {
            int mpBottom = mp.getY() + mp.getH();
            if (mp.isExtended()) mpBottom += mp.getTotalHeight();
            bottom = Math.max(bottom, mpBottom);
        }

        for (SettingsPanel sp : settingsPanels) {
            bottom = Math.max(bottom, sp.getY() + sp.getH() + sp.getTotalHeight());
        }

        return bottom + 20;  // padding
    }

    private int[] findEmptyPosition(int w, int h, int preferredX, int preferredY) {
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int maxX = Math.max(0, screenWidth - w);
        int startX = Math.clamp(preferredX, 0, maxX);
        int startY = Math.max(preferredY, 0);

        int searchBottom = calculateContentHeight() + h;

        for (int y = startY; y <= searchBottom; y += PLACEMENT_SEARCH_STEP) {
            for (int candidateX = 0; candidateX <= maxX; candidateX += PLACEMENT_SEARCH_STEP) {
                if (!overlapsAnything(candidateX, y, w, h)) {
                    return new int[]{candidateX, y};
                }
            }
        }

        // no hay hueco: colocarlo debajo de todo lo demás, para llegar a él haciendo scroll
        return new int[]{startX, calculateContentHeight()};
    }

    private boolean overlapsAnything(int x, int y, int w, int h) {
        for (ModulePanel mp : modulePanels) {
            int mpHeight = mp.getH() + (mp.isExtended() ? mp.getTotalHeight() : 0);
            if (rectsOverlap(x, y, w, h, mp.getX(), mp.getY(), mp.getW(), mpHeight)) return true;
        }

        for (SettingsPanel sp : settingsPanels) {
            int spHeight = sp.getH() + sp.getTotalHeight();
            if (rectsOverlap(x, y, w, h, sp.getX(), sp.getY(), sp.getW(), spHeight)) return true;
        }

        return false;
    }

    private boolean rectsOverlap(int ax, int ay, int aw, int ah, int bx, int by, int bw, int bh) {
        return ax < bx + bw && ax + aw > bx
                && ay < by + bh && ay + ah > by;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        int x = (int) click.x();
        int y = (int) click.y();
        int button = KeyUtil.toLegacyMouseButton(click.button());

        if (tabBar.handleClick(x, y, button)) return super.mouseClicked(click, doubled);

        switch (tabBar.getSelected()) {
            case MODULES -> {
                miscWidgets.forEach(w -> w.mouseClicked(x, y, button));
                for (ModulePanel mp : modulePanels.reversed()) {
                    mp.mouseClicked(x, y, button);
                }
                for (SettingsPanel sp : new ArrayList<>(settingsPanels)) {
                    sp.mouseClicked(x, y, button);
                }
            }
            case CLIENT_SETTINGS -> {
                boolean pickerHandled = false;
                for (SettingsPanel panel : settingsPanels.reversed()) {
                    int panelBottom = panel.getRenderY() + panel.getH() + panel.getTotalHeight();
                    if (panel instanceof ColorPickerPanel && x >= panel.getX() && x < panel.getX() + panel.getW()
                            && y >= panel.getRenderY() && y < panelBottom) {
                        panel.mouseClicked(x, y, button);
                        pickerHandled = true;
                        break;
                    }
                }
                if (!pickerHandled && !clientSettingsPanel.mouseClickedGroupTab(x, y, button)) {
                    clientSettingsPanel.mouseClicked(x, y, button);
                }
            }
            case HUD -> HudEditor.INSTANCE.mouseClicked(x, y, button);
            case PROFILES -> profilesTab.mouseClicked(x, y, button);
            case MACROS -> macrosTab.mouseClicked(x, y, button);
            case FRIENDS -> friendsTab.mouseClicked(x, y, button);
        }

        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        int x = (int) click.x();
        int y = (int) click.y();
        int button = KeyUtil.toLegacyMouseButton(click.button());

        if (tabBar.getSelected() == Tab.HUD) {
            HudEditor.INSTANCE.mouseReleased(button);
            return super.mouseReleased(click);
        }

        if (tabBar.getSelected() == Tab.CLIENT_SETTINGS) {
            for (SettingsPanel panel : new ArrayList<>(settingsPanels)) {
                if (panel instanceof ColorPickerPanel) panel.mouseReleased(x, y, button);
            }
            clientSettingsPanel.mouseReleased(x, y, button);
            return super.mouseReleased(click);
        }

        if (tabBar.getSelected() != Tab.MODULES) return super.mouseReleased(click);

        miscWidgets.forEach(w -> w.mouseReleased(
                x, y, button));

        // registrar cuándo se suelta el clic, en cada panel respectivamente
        for (ModulePanel mp : modulePanels.reversed()) {
            mp.mouseReleased(x, y, button);
        }
        for (SettingsPanel sp : new ArrayList<>(settingsPanels)) {
            sp.mouseReleased(x, y, button);
        }

        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseDragged(@NonNull MouseButtonEvent click, double deltaX, double deltaY) {
        int button = KeyUtil.toLegacyMouseButton(click.button());
        if (tabBar.getSelected() == Tab.HUD) {
            HudEditor.INSTANCE.mouseDragged((int) click.x(), (int) click.y(), button);
            return super.mouseDragged(click, deltaX, deltaY);
        }

        if (tabBar.getSelected() == Tab.CLIENT_SETTINGS) {
            for (SettingsPanel panel : new ArrayList<>(settingsPanels)) {
                if (panel instanceof ColorPickerPanel) panel.mouseDragged((int) click.x(), (int) click.y());
            }
            clientSettingsPanel.mouseDragged((int) click.x(), (int) click.y());
            return super.mouseDragged(click, deltaX, deltaY);
        }

        if (tabBar.getSelected() != Tab.MODULES) return super.mouseDragged(click, deltaX, deltaY);

        miscWidgets.forEach(w -> w.mouseDragged(
                (int) click.x(),
                (int) click.y()));

        // MPs?

        for (SettingsPanel sp : new ArrayList<>(settingsPanels))
            sp.mouseDragged((int) click.x(), (int) click.y());

        return super.mouseDragged(click, deltaX, deltaY);
    }

    @EventListener
    public void onKey(KeyEvent event) {
        if (mc.gui.screen() != this) return;

        switch (tabBar.getSelected()) {
            case MODULES -> searchBar.onKey(event.getKey(), event.getAction());
            case CLIENT_SETTINGS -> clientSettingsPanel.onKey(event.getKey(), event.getAction());
            case HUD -> {
                if (event.getAction() != InputConstants.RELEASE) HudEditor.INSTANCE.onKey(event.getKey());
            }
            case PROFILES -> profilesTab.onKey(event.getKey(), event.getAction());
            case MACROS -> macrosTab.onKey(event.getKey(), event.getAction());
            case FRIENDS -> friendsTab.onKey(event.getKey(), event.getAction());
        }
    }

    @EventListener
    public void onMouseScroll(MouseScrollEvent event) {
        if (tabBar.getSelected() == Tab.CLIENT_SETTINGS) {
            for (SettingsPanel panel : settingsPanels) {
                if (panel instanceof ColorPickerPanel) panel.mouseScrolled(event.getVertical());
            }
            return;
        }
        if (tabBar.getSelected() != Tab.MODULES) return;
        miscWidgets.forEach(w -> w.mouseScrolled(
                event.getVertical() * clientSettings.scrollSens.getValue()));
    }

    @EventListener
    public void onMouseMiddleButton(MouseClickEvent event) {
        // mover todos los paneles a un punto visible al presionar shift + la rueda del ratón
        if (Sputnik.mc.gui.screen() != this || event.getButton() != 2 || !KeyUtil.isKeyDown(InputConstants.KEY_LSHIFT)) return;

        int h = Sputnik.mc.getWindow().getGuiScaledHeight();
        int minY = Math.min(modulePanels.stream().mapToInt(Panel::getY).min().getAsInt(), settingsPanels.stream().mapToInt(Panel::getY).min().getAsInt());
        int maxY = Math.max(modulePanels.stream().mapToInt(mp -> mp.getY() + mp.getH()).max().getAsInt(), settingsPanels.stream().mapToInt(sp -> sp.getY() + sp.getH()).max().getAsInt());
        int correction = minY < 0 ? -minY + 4 : (maxY > h ? h - maxY - 4 : 0);

        if (correction != 0) {
            modulePanels.forEach(mp -> mp.setY(mp.getY() + correction));
            settingsPanels.forEach(sp -> sp.setY(sp.getY() + correction));
            clientSettingsPanel.setY(clientSettingsPanel.getY() + correction);
        }
    }

    public void filterSearchResults() {
        // con la barra desactivada se filtra con la búsqueda vacía en vez de salir sin más:
        // si no, lo que estuviera oculto se quedaba así, y encima ya no hay barra para vaciarla
        String searchInput = clientSettings.searchBar.getValue()
                ? searchBar.getSearchInput().trim()
                : "";

        if (!clientSettings.matchCase.getValue()) {
            searchInput = searchInput.toLowerCase();
        }

        for (ModulePanel mp : modulePanels) {
            for (Button b : mp.getButtons()) {
                if (!(b instanceof ModuleButton mb)) continue;
                Module module = mb.getModule();

                // sin esto los módulos que no casaban se quedaban ocultos al vaciar la
                // barra, porque nadie más vuelve a poner searchMatch a true
                if (searchInput.isEmpty()) {
                    module.setSearchMatch(true);
                    continue;
                }

                String name = MiscUtil.removeAccentMarks(module.getDisplayName());
                String description = MiscUtil.removeAccentMarks(module.getDisplayDescription());
                String category = MiscUtil.removeAccentMarks(module.getCategory().getDisplayName());

                if (!clientSettings.matchCase.getValue()) {
                    name = name.toLowerCase();
                    description = description.toLowerCase();
                    category = category.toLowerCase();
                }

                module.setSearchMatch(
                        name.contains(searchInput)
                                || description.contains(searchInput)
                                || category.contains(searchInput));
            }
        }

        for (SettingsPanel sp : settingsPanels) {
            for (Button b : sp.getButtons()) {
                if (!(b instanceof SettingButton<?> sb)) continue;
                Setting<?> setting = sb.getSetting();

                if (searchInput.isEmpty()) {
                    setting.setSearchMatch(true);
                    continue;
                }

                String name = MiscUtil.removeAccentMarks(setting.getName());
                String description = MiscUtil.removeAccentMarks(setting.getDescription());
                String sgName = MiscUtil.removeAccentMarks(setting.getSg().getName());

                if (!clientSettings.matchCase.getValue()) {
                    name = name.toLowerCase();
                    description = description.toLowerCase();
                    sgName = sgName.toLowerCase();
                }

                setting.setSearchMatch(name.contains(searchInput) || description.contains(searchInput) || sgName.contains(searchInput));
            }
        }

        for (Button b : clientSettingsPanel.getButtons()) {
            if (!(b instanceof SettingButton<?> sb)) continue;
            Setting<?> setting = sb.getSetting();

            if (searchInput.isEmpty()) {
                setting.setSearchMatch(true);
                continue;
            }

            String name = MiscUtil.removeAccentMarks(setting.getName());
            String desc = MiscUtil.removeAccentMarks(setting.getDescription());

            if (!clientSettings.matchCase.getValue()) {
                name = name.toLowerCase();
                desc = desc.toLowerCase();
            }

            setting.setSearchMatch(name.contains(searchInput) || desc.contains(searchInput));
        }
    }

    public SettingsPanel getSettingsPanelOfModule(Module module) {
        Optional<SettingsPanel> panel = settingsPanels.stream()
                .filter(sp -> sp.getModule().equals(module))
                .findFirst();

        return panel.orElseGet(() ->
                new SettingsPanel(module, 0, 0, 100, 20)
        );
    }

    // abrir un marco donde se encuentran los ajustes del módulo deseado, buscando un
    // hueco libre cerca de (x, y) para que no se solape con otros paneles ya abiertos
    public void openSettingsPanel(Module module, int x, int y) {
        SettingsPanel panel = new SettingsPanel(module, 0, 0, 100, 20);
        panel.updateTotalHeight();  // altura real disponible ya tras el constructor

        int panelHeight = panel.getH() + panel.getTotalHeight();
        int[] position = findEmptyPosition(panel.getW(), panelHeight, x, y);

        panel.setX(position[0]);
        panel.setY(position[1]);

        settingsPanels.add(panel);

        Sputnik.EVENT_BUS.post(new SettingsPanelEvent.Open(panel));
    }

    // abrir un marco de ajustes específicamente para ajustes de selección múltiple
    public void openListSettingsPanel(Module dummy, int x, int y) {
        if (isSettingsPanelOpen(dummy)) return;
        SettingsPanel panel = new SettingsPanel(dummy, x, y, 120, 18);
        settingsPanels.add(panel);
    }

    // cerrar el marco de ajustes
    public void closeSettingsPanel(Module module) {
        // porque java.util.ConcurrentModificationException o algo no sé es lo único que se me ha ocurrido hacer
        List<SettingsPanel> toRemove = new ArrayList<>();
        for (SettingsPanel sp : settingsPanels) {
            if ((sp instanceof ColorPickerPanel cpp && cpp.dummyModule == module)  // para los selectores de colores
                    || (!(sp instanceof ColorPickerPanel) && sp.getModule() == module)) { // lógica muy mierdas, lo sé, pero paso de hacerlo bien
                toRemove.add(sp);
                Sputnik.EVENT_BUS.post(new SettingsPanelEvent.Close(sp));
                unselect(sp);
            }
        }

        settingsPanels.removeAll(toRemove);
    }

    // verificar si un módulo tiene su marco de ajustes abierto
    public boolean isSettingsPanelOpen(Module module) {
        return settingsPanels.stream().anyMatch(
                sp -> sp.getModule().equals(module));
    }

    public boolean isColorPickerPanelOpen(ColorSetting setting) {
        for (SettingsPanel sp : getSettingsPanels()) {
            if (sp instanceof ColorPickerPanel cpp)
                if (cpp.getColorSetting().equals(setting)) return true;
        }
        return false;
    }

    public void openColorPickerPanel(Module module, ColorSetting colorSetting, int x, int y) {
        ColorPickerPanel panel = new ColorPickerPanel(module, colorSetting, x + 80, y + 5, 153, 20);
        if (isColorPickerPanelOpen(panel.getColorSetting())) {
            closeColorPickerPanel(panel.getColorSetting());
            return;
        }
        panel.updateWidth();
        panel.updateTotalHeight();
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();
        if (tabBar.getSelected() == Tab.CLIENT_SETTINGS) {
            panel.setX((screenWidth - panel.getW()) / 2);
            panel.setY(Math.max(28, (screenHeight - panel.getH() - panel.getTotalHeight()) / 2));
        } else {
            panel.setX(Math.clamp(panel.getX(), 0, Math.max(0, screenWidth - panel.getW())));
            panel.setY(Math.clamp(panel.getY(), 20, Math.max(20, screenHeight - panel.getH() - panel.getTotalHeight())));
        }
        settingsPanels.add(panel);
    }

    public void closeColorPickerPanel(ColorSetting setting) {
        for (SettingsPanel sp : getSettingsPanels()) {
            if (sp instanceof ColorPickerPanel cpp && cpp.getColorSetting().equals(setting)) {
                settingsPanels.remove(cpp);
                break;
            }
        }
    }

    public void refreshListButtons() {
        for (SettingsPanel panel : settingsPanels)
            for (Button button : panel.getButtons())
                if (button instanceof ListButton<?> lb)
                    lb.refreshDummy();
    }

    // métodos del súper

    private void onTabLeft(Tab previous) {
        if (previous == Tab.HUD) {
            HudEditor.INSTANCE.saveAll();
            HudEditor.INSTANCE.unselect();
        }
        unselect(selected);
    }

    // lo miran Sputnik#onInput y el editor del hud para no tratar las teclas que se están
    // escribiendo como atajos de módulos
    public boolean isCapturingInput() {
        return searchBar.isFocused() || profilesTab.isCapturingInput()
            || macrosTab.isCapturingInput() || friendsTab.isCapturingInput();
    }

    public boolean isOnHudTab() {
        return tabBar.getSelected() == Tab.HUD;
    }

    public void closeAllSettingsPanels() {
        for (SettingsPanel sp : new ArrayList<>(settingsPanels)) {
            Sputnik.EVENT_BUS.post(new SettingsPanelEvent.Close(sp));
            unselect(sp);
        }
        settingsPanels.clear();
    }

    @Override
    public void onClose() {  // evitar que al reabrir la interfaz sin previamente haber soltado el clic, se sigan arrastrando objetos
        modulePanels.forEach(mp -> mp.mouseReleased(0, 0, 0));
        settingsPanels.forEach(sp -> sp.mouseReleased(0, 0, 0));
        scrollBar.mouseReleased(0, 0, 0);
        searchBar.mouseReleased(0, 0, 0);

        if (isOnHudTab()) {
            HudEditor.INSTANCE.saveAll();
            HudEditor.INSTANCE.unselect();
        }

        unselect(selected);
        super.onClose();
    }


    public boolean isPauseScreen() {
        // no pausar el juego cuando se abre la interfaz
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return super.shouldCloseOnEsc() && !anyFocused;
    }

    @Override
    protected void extractBlurredBackground(@NonNull GuiGraphicsExtractor gui) {
        if (clientSettings.blur.getValue()) super.extractBlurredBackground(gui);
    }


    // getters y setters de widgets

    public List<ModulePanel> getModulePanels() { return modulePanels; }
    public List<SettingsPanel> getSettingsPanels() { return settingsPanels; }
    public ClientSettingsPanel getClientSettingsPanel() { return clientSettingsPanel; }
    public SearchBarWidget getSearchBar() { return searchBar; }
    public TabBarWidget getTabBar() { return tabBar; }
    public ScrollBarWidget getScrollBar() { return scrollBar; }

    public void setAnyFocused(boolean anyFocused) {
        this.anyFocused = anyFocused;
    }


    // selección de widgets

    public @Nullable Widget getSelected() {
        return selected;
    }

    public void setSelected(@Nullable Widget widget) {
        this.selected = widget;
    }

    public boolean canSelect(Widget widget) {
        return getSelected() == null || getSelected() == widget;
    }

    public boolean trySelect(Widget widget) {
        if (canSelect(widget)) {
            setSelected(widget);
            return true;
        }
        return false;
    }

    public void unselect(Widget widget) {
        if (selected == widget) setSelected(null);
    }
}
