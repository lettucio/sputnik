package me.retucio.sputnik.util;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Vector3f;

// escala local de HandView, aplicada al enviar la geometría: escalar antes de las traducciones
// de vanilla multiplica también la distancia a la cámara y en perspectiva el tamaño no cambia
public final class HandViewScale {

    private static final ThreadLocal<Vector3f> ACTIVE = new ThreadLocal<>();

    private HandViewScale() {}

    public static void set(float x, float y, float z) {
        Vector3f scale = ACTIVE.get();
        if (scale == null) {
            scale = new Vector3f();
            ACTIVE.set(scale);
        }
        scale.set(x, y, z);
    }

    public static void clear() {
        ACTIVE.remove();
    }

    public static void push(PoseStack poseStack) {
        Vector3f scale = ACTIVE.get();
        if (scale != null) {
            poseStack.pushPose();
            poseStack.scale(scale.x, scale.y, scale.z);
        }
    }

    public static void pop(PoseStack poseStack) {
        if (ACTIVE.get() != null) poseStack.popPose();
    }
}
