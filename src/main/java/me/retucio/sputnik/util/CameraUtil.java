package me.retucio.sputnik.util;

import me.retucio.sputnik.module.ModuleManager;
import me.retucio.sputnik.module.modules.camera.Freecam;
import me.retucio.sputnik.module.modules.camera.PerspectivePlus;

import static me.retucio.sputnik.Sputnik.mc;


public final class CameraUtil {

    private CameraUtil() {}

    /** si la cámara puede atravesar bloques (cámara libre o perspectiva plus con clip),
     *  por lo que el frustum puede acabar dentro de un bloque sólido sin que el jugador lo esté */
    public static boolean isClippingCamera() {
        if (ModuleManager.INSTANCE.getModuleByClass(Freecam.class).isEnabled()) return true;

        PerspectivePlus perspectivePlus = ModuleManager.INSTANCE.getModuleByClass(PerspectivePlus.class);
        return perspectivePlus.isEnabled() && perspectivePlus.clip.getValue()
                && !mc.options.getCameraType().isFirstPerson();
    }
}
