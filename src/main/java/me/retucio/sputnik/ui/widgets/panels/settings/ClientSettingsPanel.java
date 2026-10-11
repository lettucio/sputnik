package me.retucio.sputnik.ui.widgets.panels.settings;

import me.retucio.sputnik.module.modules.client.ClientSettingsModule;
import me.retucio.sputnik.ui.widgets.panels.SettingsPanel;
import me.retucio.sputnik.ui.widgets.buttons.SettingButton;
import me.retucio.sputnik.util.Colors;
import me.retucio.sputnik.util.I18nUtil;
import me.retucio.sputnik.module.setting.SettingGroup;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.List;

public class ClientSettingsPanel extends SettingsPanel {

    public static final ClientSettingsModule clientSettings = new ClientSettingsModule();
    private final List<SettingGroup> allGroups;
    private SettingGroup selectedGroup;
    private static final int SIDEBAR_WIDTH = 190;
    private static final int CONTENT_TOP = 62;
    private static final int GROUP_HEIGHT = 28;

    public ClientSettingsPanel(int x, int y, int w, int h) {
        super(clientSettings, SIDEBAR_WIDTH, 28, 0, 24);
        allGroups = clientSettings.getSgs().stream().filter(group -> !group.getSettings().isEmpty()).toList();
        selectedGroup = allGroups.getFirst();
        setSettingGroups(List.of(selectedGroup));
        selectedGroup.setExtended(true);
        setTitle(() -> I18nUtil.orElse("sputnik.ui.clientsettings.title", "ajustes del mod"));
        this.drawHeader = false;
    }

    @Override
    public void render(GuiGraphicsExtractor gui, int mouseX, int mouseY, float delta) {
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();
        x = SIDEBAR_WIDTH;
        y = 28;
        renderY = y;
        w = screenWidth - SIDEBAR_WIDTH;
        h = 24;

        gui.fill(0, 20, screenWidth, screenHeight, Colors.panelBgColor.getRGB());
        gui.fill(0, 20, SIDEBAR_WIDTH, screenHeight, Colors.buttonColor.getRGB());
        gui.text(mc.font, getTitle(), 14, 28, Colors.mainColor.getRGB(), true);

        int tabY = 52;
        for (SettingGroup group : allGroups) {
            boolean hovered = mouseX >= 8 && mouseX < SIDEBAR_WIDTH - 8
                    && mouseY >= tabY && mouseY < tabY + GROUP_HEIGHT;
            int color = group == selectedGroup ? Colors.mainColor.getRGB()
                    : hovered ? Colors.buttonColor.brighter().getRGB() : Colors.buttonColor.getRGB();
            gui.fill(8, tabY, SIDEBAR_WIDTH - 8, tabY + GROUP_HEIGHT, color);
            gui.text(mc.font, group.getName(), 18,
                    tabY + (GROUP_HEIGHT - mc.font.lineHeight) / 2, -1, true);
            tabY += GROUP_HEIGHT + 4;
        }

        gui.text(mc.font, selectedGroup.getName(), x + 12, y,
                Colors.mainColor.getRGB(), true);
        visibleButtons = buttons.stream()
                .filter(button -> button.getSetting().getSg() == selectedGroup
                        && button.getSetting().isVisible() && button.getSetting().isSearchMatch())
                .toList();

        int settingY = CONTENT_TOP;
        for (SettingButton<?> button : visibleButtons) {
            button.setX(x + 12);
            button.setY(settingY);
            button.setW(w - 24);
            button.setH(24);
            button.render(gui, mouseX, mouseY, delta);
            settingY += 30;
        }
    }

    public boolean mouseClickedGroupTab(int mouseX, int mouseY, int button) {
        if (button != 0) return false;
        int tabY = 52;
        for (SettingGroup group : allGroups) {
            if (mouseX >= 8 && mouseX < SIDEBAR_WIDTH - 8
                    && mouseY >= tabY && mouseY < tabY + GROUP_HEIGHT) {
                selectedGroup = group;
                setSettingGroups(List.of(group));
                group.setExtended(true);
                updateVisibleButtonsForGroup(group);
                return true;
            }
            tabY += GROUP_HEIGHT + 4;
        }
        return false;
    }

    @Override
    public void mouseClicked(int mouseX, int mouseY, int button) {
        for (SettingButton<?> settingButton : visibleButtons)
            settingButton.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void mouseReleased(int mouseX, int mouseY, int button) {
        for (SettingButton<?> settingButton : visibleButtons)
            settingButton.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void mouseDragged(int mouseX, int mouseY) {
        for (SettingButton<?> settingButton : visibleButtons)
            settingButton.mouseDragged(mouseX, mouseY);
    }

    @Override
    public void mouseScrolled(double amount) {
        super.mouseScrolled(amount);
    }

    @Override
    public void onKey(int key, int action) {
        super.onKey(key, action);
    }

    public boolean isExtended() {
        return true;
    }

    public void setExtended(boolean extended) {
        // La pestaña siempre muestra sus ajustes.
    }
}
