package me.retucio.sputnik.module.modules.camera;

import com.github.retucio.neutrino.EventListener;
import me.retucio.sputnik.event.render.GetFOVEvent;
import me.retucio.sputnik.event.input.MouseScrollEvent;
import me.retucio.sputnik.module.Category;
import me.retucio.sputnik.module.Module;
import me.retucio.sputnik.module.setting.SettingGroup;
import me.retucio.sputnik.module.setting.settings.BooleanSetting;
import me.retucio.sputnik.module.setting.settings.KeySetting;
import me.retucio.sputnik.module.setting.settings.NumberSetting;
import com.mojang.blaze3d.platform.InputConstants;


/** continúa en:
 * @see me.retucio.sputnik.mixin.mixins.render.GameRendererMixin
 *
 * @author retucio
 */

public class Zoom extends Module {

    private final SettingGroup sgVisual = addSg(new SettingGroup("visual", true));
    private final SettingGroup sgScroll = addSg(new SettingGroup("scrolleo", true));
    private final SettingGroup sgCam = addSg(new SettingGroup("cámara", true));

    private final NumberSetting defaultZoom = sgGeneral.add(new NumberSetting("zoom", "cantidad de zoom",
            6, 1, 10, 0.1));

    public final BooleanSetting showHands = sgVisual.add(new BooleanSetting("mostrar manos", "esconde o muestra las manos al hacer zoom", true));
    private final BooleanSetting showHUD = sgVisual.add(new BooleanSetting("mostrar HUD", "esconde o muestra los indicadores en pantalla", true));

    private final NumberSetting scrollSens = sgScroll.add(new NumberSetting("sensibilidad del scroll", "sensibilidad de la rueda del ratón (0 para desactivar)",
            0.4, 0, 8, 0.1));
    private final KeySetting scrollKey = sgScroll.add(new KeySetting("tecla del scroll", "qué tecla mantener para usar la rueda del ratón",
            InputConstants.KEY_LCONTROL));

    private final NumberSetting mouseSensMultiplier = sgCam.add(new NumberSetting("sensibilidad", "multiplicador de la sensibilidad del ratón",
            0.4, 0, 1, 0.05));
    private final BooleanSetting smoothCam = sgCam.add(new BooleanSetting("cámara cinemática", "usa la cámara cinemática mientras hagas zoom", false));

    private boolean prevSmoothCam;
    private double prevMouseSens;
    private double prevFov;
    private boolean prevHUD;
    private double value;

    public Zoom() {
        super("zoom",
                "lupa",
                Category.CAMERA,
                InputConstants.KEY_F);

        keyMode.setDefaultValue(KeyMode.HOLD);
        keyMode.setValue(KeyMode.HOLD);

        notify.setDefaultValue(false);
        notify.setValue(false);
    }

    // lo que hacía el antiguo LevelRenderer.needsUpdate(), que ya no existe
    private static void needsUpdate() {
        mc.levelRenderer.sectionOcclusionGraph().invalidate();
        mc.levelRenderer.cloudRenderer().markForRebuild();
    }

    // el Hud ya sólo se puede alternar, no asignar
    private static void setHudHidden(boolean hidden) {
        if (mc.gui.hud.isHidden() != hidden) mc.gui.hud.toggle();
    }

    @Override
    public void onEnable() {
        prevSmoothCam = mc.options.smoothCamera;
        prevMouseSens = mc.options.sensitivity().get();
        prevFov = mc.options.fov().get();
        prevHUD = mc.gui.hud.isHidden();
        setHudHidden(!showHUD.getValue());

        value = defaultZoom.getValue();

        super.onEnable();
    }

    @Override
    public void onDisable() {
        mc.options.smoothCamera = prevSmoothCam;
        mc.options.sensitivity().set(prevMouseSens);
        setHudHidden(prevHUD);

        needsUpdate();

        super.onDisable();
    }

    @Override
    public void onTick() {
        mc.options.smoothCamera = smoothCam.getValue();
        if (!smoothCam.getValue()) {
            mc.options.sensitivity().set(prevMouseSens * mouseSensMultiplier.getValue());
        }
    }

    @EventListener
    private void onMouseScroll(MouseScrollEvent event) {
        boolean key = scrollKey.getValue() == InputConstants.UNKNOWN.getValue() || scrollKey.isDown();
        if (isEnabled() && scrollSens.getValue() > 0 && key) {
            value += event.getVertical() * 0.25 * (scrollSens.getValue() * value);
            if (value < 1) value = 1;

            event.cancel();
        }
    }

    @EventListener
    private void onGetFov(GetFOVEvent event) {
        event.setFov((float) (event.getFov() / value));

        if (prevFov != event.getFov()) needsUpdate();
        prevFov = event.getFov();
    }
}
