package me.retucio.sputnik.ui.screen.tabs;

import me.retucio.sputnik.config.ConfigManager;
import me.retucio.sputnik.config.ProfileManager;
import me.retucio.sputnik.ui.hud.HudRenderer;
import me.retucio.sputnik.ui.widgets.misc.TextFieldWidget;
import me.retucio.sputnik.util.Colors;
import me.retucio.sputnik.util.I18nUtil;
import me.retucio.sputnik.util.KeyUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;


public class ProfilesTab {

    private static final Minecraft mc = Minecraft.getInstance();

    private static final int WIDTH = 280;
    private static final int ROW_HEIGHT = 18;
    private static final int TOP = 46;

    private final TextFieldWidget nameField = new TextFieldWidget(
            () -> "sputnik.ui.profiles.placeholder", 0, 0, WIDTH - 24, ROW_HEIGHT)
            .maxLength(ProfileManager.MAX_NAME_LENGTH)
            .onSubmit(this::create);

    private List<String> profiles = List.of();

    public void render(GuiGraphicsExtractor gui, int mouseX, int mouseY, float delta) {
        profiles = ProfileManager.INSTANCE.getProfileNames();

        int x = (mc.getWindow().getGuiScaledWidth() - WIDTH) / 2;

        gui.text(mc.font, Component.translatable("sputnik.ui.profiles.title"),
                x, TOP - 14, Colors.mainColor.getRGB(), true);

        nameField.setX(x);
        nameField.setY(TOP);
        nameField.render(gui, mouseX, mouseY, delta);

        int addX = x + WIDTH - 20;
        gui.fill(addX, TOP, addX + 20, TOP + ROW_HEIGHT,
                isAddHovered(mouseX, mouseY) ? Colors.buttonColor.brighter().getRGB() : Colors.buttonColor.getRGB());
        gui.text(mc.font, "+", addX + 8, TOP + ROW_HEIGHT / 2 - mc.font.lineHeight / 2, -1, true);

        int hintY = TOP + ROW_HEIGHT + 6;
        for (FormattedCharSequence line : mc.font.split(
                Component.translatable("sputnik.ui.profiles.instructions"), WIDTH)) {
            gui.text(mc.font, line, x, hintY, Colors.instructionsTextColor.getRGB(), true);
            hintY += mc.font.lineHeight;
        }

        int rowY = listTop();
        if (profiles.isEmpty()) {
            gui.text(mc.font, Component.translatable("sputnik.ui.profiles.empty"),
                    x, rowY + 4, Colors.instructionsTextColor.getRGB(), true);
            return;
        }

        String current = ProfileManager.INSTANCE.getCurrent();
        for (String profile : profiles) {
            boolean hovered = isRowHovered(x, rowY, mouseX, mouseY);
            gui.fill(x, rowY, x + WIDTH, rowY + ROW_HEIGHT,
                    hovered ? Colors.buttonColor.brighter().getRGB() : Colors.buttonColor.getRGB());

            gui.text(mc.font, profile, x + 5, rowY + ROW_HEIGHT / 2 - mc.font.lineHeight / 2, -1, true);

            if (profile.equals(current))
                gui.text(mc.font, "●", x + WIDTH - 12, rowY + ROW_HEIGHT / 2 - mc.font.lineHeight / 2,
                        Colors.mainColor.getRGB(), true);

            rowY += ROW_HEIGHT + 2;
        }
    }

    public void mouseClicked(int mouseX, int mouseY, int button) {
        nameField.mouseClicked(mouseX, mouseY, button);

        if (button == 0 && isAddHovered(mouseX, mouseY)) {
            create(nameField.getText().trim());
            nameField.clear();
            return;
        }

        int x = (mc.getWindow().getGuiScaledWidth() - WIDTH) / 2;
        int rowY = listTop();

        for (String profile : profiles) {
            if (isRowHovered(x, rowY, mouseX, mouseY)) {
                onRowClicked(profile, button);
                return;
            }
            rowY += ROW_HEIGHT + 2;
        }
    }

    private void onRowClicked(String profile, int button) {
        if (button == 0) {
            if (ProfileManager.INSTANCE.load(profile))
                notify("sputnik.ui.profiles.loaded", profile);
            return;
        }

        if (button != 1) return;

        if (KeyUtil.isShiftDown()) {
            if (ProfileManager.INSTANCE.delete(profile))
                notify("sputnik.ui.profiles.deleted", profile);
        } else if (ProfileManager.INSTANCE.save(profile)) {
            ConfigManager.INSTANCE.save();
            notify("sputnik.ui.profiles.saved", profile);
        }
    }

    private void create(String name) {
        if (!ProfileManager.isValidName(name)) {
            notify("sputnik.ui.profiles.invalidname", name);
            return;
        }

        if (ProfileManager.INSTANCE.save(name)) {
            ConfigManager.INSTANCE.save();
            notify("sputnik.ui.profiles.saved", name);
        }
    }

    private static void notify(String key, String profile) {
        HudRenderer.INSTANCE.pushNotification(
                I18nUtil.orElse("sputnik.ui.profiles.title", "perfiles"),
                I18nUtil.orElse(key, key, profile));
    }

    public void onKey(int key, int action) {
        nameField.onKey(key, action);
    }

    public boolean isCapturingInput() {
        return nameField.isFocused();
    }

    private static int listTop() {
        int lines = mc.font.split(Component.translatable("sputnik.ui.profiles.instructions"), WIDTH).size();
        return TOP + ROW_HEIGHT + 6 + lines * mc.font.lineHeight + 6;
    }

    private static boolean isRowHovered(int x, int rowY, int mouseX, int mouseY) {
        return mouseX >= x && mouseX < x + WIDTH && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT;
    }

    private static boolean isAddHovered(int mouseX, int mouseY) {
        int addX = (mc.getWindow().getGuiScaledWidth() - WIDTH) / 2 + WIDTH - 20;
        return mouseX >= addX && mouseX < addX + 20 && mouseY >= TOP && mouseY < TOP + ROW_HEIGHT;
    }
}
