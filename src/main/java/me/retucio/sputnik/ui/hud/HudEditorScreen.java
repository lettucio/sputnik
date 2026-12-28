package me.retucio.sputnik.ui.hud;

import com.github.retucio.neutrino.EventListener;
import me.retucio.sputnik.Sputnik;
import me.retucio.sputnik.event.input.KeyEvent;
import me.retucio.sputnik.ui.widgets.panels.settings.ClientSettingsPanel;
import me.retucio.sputnik.util.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.NonNull;
import com.mojang.blaze3d.platform.InputConstants;


public class HudEditorScreen extends Screen {

    public static HudEditorScreen INSTANCE;
    private final Minecraft mc = Minecraft.getInstance();

    public HudEditorScreen() {
        super(Component.translatable("sputnik.hud.editor.title"));
        Sputnik.EVENT_BUS.subscribe(this);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gui) {
        int mouseX = (int) mc.mouseHandler.getScaledXPos(mc.getWindow());
        int mouseY = (int) mc.mouseHandler.getScaledYPos(mc.getWindow());

        gui.fill(0, 0, this.width, this.height, Colors.hudEditorScreenBackgroundColor.getRGB());

        gui.centeredText(mc.font, title, this.width / 2, this.height / 2 - mc.font.lineHeight, -1);
        gui.centeredText(mc.font,
                Component.translatable("sputnik.hud.editor.instructions"),
                this.width / 2, this.height / 2 + mc.font.lineHeight, Colors.instructionsTextColor.getRGB());

        HudEditor.INSTANCE.render(gui, mouseX, mouseY);

        super.extractRenderState(gui);
    }

    @Override
    public boolean mouseClicked(@NonNull MouseButtonEvent click, boolean doubled) {
        if (HudEditor.INSTANCE.mouseClicked((int) click.x(), (int) click.y(), click.button())) return true;
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(@NonNull MouseButtonEvent click, double deltaX, double deltaY) {
        if (HudEditor.INSTANCE.mouseDragged((int) click.x(), (int) click.y(), click.button())) return true;
        return super.mouseDragged(click, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(@NonNull MouseButtonEvent click) {
        if (HudEditor.INSTANCE.mouseReleased(click.button())) return true;
        return super.mouseReleased(click);
    }

    // he sustituído el método del súper por un evento para ver si así se podían
    // registrar dos teclas a la vez, pero resulta que no :P
    @EventListener
    public void onKey(KeyEvent event) {
        if (mc.gui.screen() != INSTANCE) return;
        if (event.getAction() == InputConstants.RELEASE) return;
        event.cancel();

        if (event.getKey() == InputConstants.KEY_ESCAPE) {
            HudEditor.INSTANCE.saveAll();
            HudEditor.INSTANCE.unselect();
            mc.gui.setScreen(null);
            return;
        }

        HudEditor.INSTANCE.onKey(event.getKey());
    }

    @Override
    protected void extractBlurredBackground(@NonNull GuiGraphicsExtractor gui) {
        if (ClientSettingsPanel.clientSettings.blur.getValue()) {
            super.extractBlurredBackground(gui);
        }
    }
}
