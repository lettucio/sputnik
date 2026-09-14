package me.retucio.sputnik.ui.screen.tabs;

import me.retucio.sputnik.friend.Friend;
import me.retucio.sputnik.friend.FriendManager;
import me.retucio.sputnik.ui.hud.HudRenderer;
import me.retucio.sputnik.ui.widgets.misc.FriendWidget;
import me.retucio.sputnik.util.Colors;
import me.retucio.sputnik.util.I18nUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;


public class FriendsTab {

    private static final Minecraft mc = Minecraft.getInstance();

    private static final int COLUMNS = 3;
    private static final int CARD_HEIGHT = 60;
    private static final int MARGIN = 6;
    private static final int TOP = 40;

    // uno por amigo, persistente entre frames para no perder el foco del campo de apodo mientras se edita
    private final Map<UUID, FriendWidget> widgets = new LinkedHashMap<>();

    public void render(GuiGraphicsExtractor gui, int mouseX, int mouseY, float delta) {
        List<Friend> friends = FriendManager.INSTANCE.getFriends();
        syncWidgets(friends);

        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int cardWidth = screenWidth / COLUMNS;

        gui.centeredText(mc.font, Component.translatable("sputnik.ui.friends.title"),
                screenWidth / 2, TOP - 14, Colors.mainColor.getRGB());

        if (friends.isEmpty()) {
            gui.centeredText(mc.font, Component.translatable("sputnik.ui.friends.empty"),
                    screenWidth / 2, TOP + 20, Colors.instructionsTextColor.getRGB());
            return;
        }

        int col = 0;
        int row = 0;
        for (Friend friend : friends) {
            FriendWidget widget = widgets.get(friend.getUuid());

            int cx = col * cardWidth + MARGIN;
            int cy = TOP + row * (CARD_HEIGHT + MARGIN);
            int cw = cardWidth - MARGIN * 2;

            widget.updateBounds(cx, cy, cw, CARD_HEIGHT);
            widget.render(gui, mouseX, mouseY, delta);

            col++;
            if (col >= COLUMNS) {
                col = 0;
                row++;
            }
        }
    }

    // añade widgets para amigos nuevos y elimina los de quienes ya no lo son
    private void syncWidgets(List<Friend> friends) {
        widgets.keySet().removeIf(uuid -> friends.stream().noneMatch(f -> f.getUuid().equals(uuid)));

        for (Friend friend : friends) {
            widgets.computeIfAbsent(friend.getUuid(),
                    uuid -> new FriendWidget(friend, 0, 0, 0, CARD_HEIGHT, this::remove));
        }
    }

    private void remove(Friend friend) {
        FriendManager.INSTANCE.remove(friend);
        HudRenderer.INSTANCE.pushNotification(
                I18nUtil.orElse("sputnik.ui.friends.title", "amigos"),
                I18nUtil.orElse("sputnik.ui.friends.removed", "sputnik.ui.friends.removed", friend.getName()));
    }

    public void mouseClicked(int mouseX, int mouseY, int button) {
        for (FriendWidget widget : widgets.values()) {
            if (widget.isHovered(mouseX, mouseY) || widget.isCapturingInput()) {
                widget.mouseClicked(mouseX, mouseY, button);
            }
        }
    }

    public void onKey(int key, int action) {
        for (FriendWidget widget : widgets.values()) {
            if (widget.isCapturingInput()) widget.onKey(key, action);
        }
    }

    public boolean isCapturingInput() {
        return widgets.values().stream().anyMatch(FriendWidget::isCapturingInput);
    }
}