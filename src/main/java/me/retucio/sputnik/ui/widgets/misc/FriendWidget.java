package me.retucio.sputnik.ui.widgets.misc;

import me.retucio.sputnik.friend.Friend;
import me.retucio.sputnik.friend.FriendManager;
import me.retucio.sputnik.ui.widgets.Widget;
import me.retucio.sputnik.util.Colors;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

import java.awt.Color;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.function.Consumer;


public class FriendWidget extends Widget {

    private static final int PADDING = 6;
    private static final int HEAD_SIZE = 28;
    private static final int REMOVE_SIZE = 14;
    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("dd/MM/yyyy");

    private final Friend friend;
    private final Consumer<Friend> onRemove;
    private final TextFieldWidget nickField;

    public FriendWidget(Friend friend, int x, int y, int w, int h, Consumer<Friend> onRemove) {
        super(x, y, w, h);
        this.friend = friend;
        this.onRemove = onRemove;

        this.nickField = new TextFieldWidget(() -> "sputnik.ui.friends.nickplaceholder", 0, 0, 0, 14)
                .maxLength(32)
                .onSubmit(nick -> FriendManager.INSTANCE.rename(friend, nick));
    }

    // recalcula la posición/tamaño cada frame, para que la rejilla se adapte al ancho de pantalla
    public void updateBounds(int x, int y, int w, int h) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
    }

    @Override
    public void render(GuiGraphicsExtractor gui, int mouseX, int mouseY, float delta) {
        boolean hovered = isHovered(mouseX, mouseY);
        gui.fill(x, y, x + w, y + h, hovered ? Colors.buttonColor.brighter().getRGB() : Colors.buttonColor.getRGB());

        int headX = x + PADDING;
        int headY = y + (h - HEAD_SIZE) / 2;
        drawHead(gui, headX, headY);

        int textX = headX + HEAD_SIZE + 8;
        int textW = x + w - REMOVE_SIZE - 10 - textX;

        gui.text(mc.font, friend.getName(), textX, y + 6, -1, true);

        int nickY = y + 6 + mc.font.lineHeight + 2;
        if (nickField.isFocused()) {
            nickField.setX(textX);
            nickField.setY(nickY);
            nickField.setW(textW);
            nickField.render(gui, mouseX, mouseY, delta);
        } else {
            gui.text(mc.font, friend.getDisplayName(), textX, nickY, Colors.mainColor.getRGB(), true);
        }

        String date = DATE_FORMAT.format(new Date(friend.getBefriendedAt()));
        gui.text(mc.font, Component.translatable("sputnik.ui.friends.befriendedon", date),
                textX, y + h - mc.font.lineHeight - 5, Colors.instructionsTextColor.getRGB(), true
        );

        String uuid = friend.getUuid().toString();
        gui.text(mc.font, Component.translatable("sputnik.ui.friends.uuid", uuid),
                textX, y + 24 + mc.font.lineHeight, Colors.instructionsTextColor.getRGB(), true
        );

        drawRemoveButton(gui, mouseX, mouseY);
    }

    private void drawHead(GuiGraphicsExtractor gui, int hx, int hy) {
        PlayerInfo info = friend.getPlayerInfo();
        if (info != null) {
            PlayerFaceExtractor.extractRenderState(gui, info.getSkin(), hx, hy, HEAD_SIZE, -1);
        } else {
            // sin conexión al jugador (offline / no en el mismo server): placeholder gris
            gui.fill(hx, hy, hx + HEAD_SIZE, hy + HEAD_SIZE, Colors.panelBgColor.getRGB());
        }
    }

    private void drawRemoveButton(GuiGraphicsExtractor gui, int mouseX, int mouseY) {
        int rx = x + w - REMOVE_SIZE - 5;
        int ry = y + 5;
        boolean hovered = isRemoveHovered(mouseX, mouseY);

        gui.fill(rx, ry, rx + REMOVE_SIZE, ry + REMOVE_SIZE,
                hovered ? new Color(200, 60, 60).brighter().getRGB() : new Color(150, 40, 40).getRGB());
        gui.text(mc.font, "x", rx + REMOVE_SIZE / 2 - 2, ry + REMOVE_SIZE / 2 - mc.font.lineHeight / 2, -1, true);
    }

    @Override
    public void mouseClicked(int mouseX, int mouseY, int button) {
        if (button == 0 && isRemoveHovered(mouseX, mouseY)) {
            onRemove.accept(friend);
            return;
        }

        if (nickField.isFocused()) {
            nickField.mouseClicked(mouseX, mouseY, button);
            return;
        }

        if (button == 0 && isNickHovered(mouseX, mouseY)) {
            nickField.setText(friend.getDisplayName());
            nickField.setFocused(true);
        }
    }

    @Override
    public void mouseReleased(int mouseX, int mouseY, int button) {
        nickField.mouseReleased(mouseX, mouseY, button);
    }

    public void onKey(int key, int action) {
        if (nickField.isFocused()) nickField.onKey(key, action);
    }

    public boolean isCapturingInput() {
        return nickField.isFocused();
    }

    private boolean isNickHovered(int mouseX, int mouseY) {
        int textX = x + PADDING + HEAD_SIZE + 8;
        int nickY = y + 6 + mc.font.lineHeight + 2;
        return mouseX >= textX && mouseX < x + w - REMOVE_SIZE - 10
                && mouseY >= nickY && mouseY < nickY + 14;
    }

    private boolean isRemoveHovered(int mouseX, int mouseY) {
        int rx = x + w - REMOVE_SIZE - 5;
        int ry = y + 5;
        return mouseX >= rx && mouseX < rx + REMOVE_SIZE && mouseY >= ry && mouseY < ry + REMOVE_SIZE;
    }

    @Override
    public boolean isHovered(int mouseX, int mouseY) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    public Friend getFriend() {
        return friend;
    }
}