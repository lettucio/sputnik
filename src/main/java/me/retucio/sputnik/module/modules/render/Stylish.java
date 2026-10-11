package me.retucio.sputnik.module.modules.render;

import com.github.retucio.neutrino.EventListener;
import com.mojang.blaze3d.vertex.PoseStack;
import me.retucio.sputnik.event.input.KeyEvent;
import me.retucio.sputnik.event.render.RenderHeldItemEvent;
import me.retucio.sputnik.module.Category;
import me.retucio.sputnik.module.Module;
import me.retucio.sputnik.module.setting.settings.BooleanSetting;
import me.retucio.sputnik.module.setting.settings.EnumSetting;
import me.retucio.sputnik.module.setting.settings.KeySetting;
import me.retucio.sputnik.module.setting.settings.NumberSetting;
import net.minecraft.world.InteractionHand;
import org.joml.Quaternionf;
import com.mojang.blaze3d.platform.InputConstants;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class Stylish extends Module {

    private final KeySetting key = sgGeneral.add(new KeySetting(
            "tecla", "tecla a pulsar para hacer el truco",
            InputConstants.KEY_Y
    ));

    private final EnumSetting<TrickType> trick = sgGeneral.add(new EnumSetting<>(
            "truco", "qué truco hacer al pulsar la tecla",
            TrickType.class, TrickType.SPIN
    ));

    private final BooleanSetting comboMode = sgGeneral.add(new BooleanSetting(
            "combo", "encadena varios trucos distintos en una sola pulsación",
            false
    ));

    private final NumberSetting comboLength = sgGeneral.add(new NumberSetting(
            "trucos por combo", "cuántos trucos encadenar si el combo está activado",
            3, 2, 6, 1
    )).visibility(comboMode::getValue);

    private final NumberSetting speed = sgGeneral.add(new NumberSetting(
            "velocidad", "velocidad de giro (grados/seg)",
            360, 30, 2000, 1
    ));

    private final NumberSetting spins = sgGeneral.add(new NumberSetting(
            "vueltas", "cuantas vueltas completas da por truco",
            1, 1, 5, 1
    ));

    private final EnumSetting<RotateDirection> dir = sgGeneral.add(new EnumSetting<>(
            "dirección", "dirección a rotar el ítem",
            RotateDirection.class, RotateDirection.COUNTER_CLOCKWISE
    ));

    private final EnumSetting<Hand> hand = sgGeneral.add(new EnumSetting<>(
            "mano", "en qué mano(s) hacerlo",
            Hand.class, Hand.MAIN_HAND
    ));

    private final BooleanSetting easing = sgGeneral.add(new BooleanSetting(
            "suavizado", "usa una curva de aceleración/desaceleración en vez de velocidad lineal",
            true
    ));

    private final NumberSetting cooldown = sgGeneral.add(new NumberSetting(
            "cooldown", "tiempo mínimo en ms entre activaciones",
            150, 0, 2000, 10
    ));

    // estado de anim.
    private boolean spinning = false;
    private float progressDegrees = 0f;
    private long lastTimeNanos = 0L;
    private long lastTriggerMillis = 0L;

    private final List<TrickType> queue = new ArrayList<>();
    private int queueIndex = 0;
    private final Random random = new Random();

    public Stylish() {
        super("estiloso", "haz truquitos con items en las manos", Category.RENDER);
    }

    @EventListener
    private void onKey(KeyEvent event) {
        if (event.getKey() != key.getValue()) return;
        if (event.getAction() != InputConstants.PRESS) return;
        if (spinning) return;

        long now = System.currentTimeMillis();
        if (now - lastTriggerMillis < cooldown.getIntValue()) return;
        lastTriggerMillis = now;

        buildQueue();
        startNextTrick();
    }

    private void buildQueue() {
        queue.clear();
        queueIndex = 0;

        if (!comboMode.getValue()) {
            queue.add(resolveTrick(trick.getValue()));
            return;
        }

        int amount = comboLength.getIntValue();
        for (int i = 0; i < amount; i++) {
            queue.add(resolveTrick(TrickType.RANDOM));
        }
    }

    private TrickType resolveTrick(TrickType requested) {
        if (requested != TrickType.RANDOM) return requested;
        TrickType[] real = {
                TrickType.SPIN, TrickType.FLIP, TrickType.ROLL,
                TrickType.TWIRL, TrickType.WAVE, TrickType.POP, TrickType.THROW_CATCH
        };
        return real[random.nextInt(real.length)];
    }

    private void startNextTrick() {
        if (queueIndex >= queue.size()) {
            spinning = false;
            return;
        }
        spinning = true;
        progressDegrees = 0f;
        lastTimeNanos = System.nanoTime();
    }

    @EventListener
    private void onRenderHeldItem(RenderHeldItemEvent event) {
        if (!spinning) return;
        if ((event.getHand() == InteractionHand.MAIN_HAND && hand.is(Hand.OFF_HAND))
                || (event.getHand() == InteractionHand.OFF_HAND && hand.is(Hand.MAIN_HAND))
        ) {
            return;
        }

        PoseStack matrices = event.getMatrices();

        long now = System.nanoTime();
        float delta = (now - lastTimeNanos) / 1_000_000_000f;
        lastTimeNanos = now;

        float target = 360.0f * spins.getIntValue();
        progressDegrees += speed.getFloatValue() * delta;

        boolean finished = progressDegrees >= target;
        if (finished) progressDegrees = target;

        float rawFraction = progressDegrees / target;  // 0..1
        float fraction = easing.getValue() ? easeInOutCubic(rawFraction) : rawFraction;

        TrickType current = queue.get(queueIndex);
        applyTrick(current, matrices, fraction);

        if (finished) {
            queueIndex++;
            if (queueIndex < queue.size()) {
                startNextTrick();
            } else {
                spinning = false;
            }
        }
    }

    private void applyTrick(TrickType type, PoseStack matrices, float fraction) {
        float directionSign = dir.getValue() == RotateDirection.CLOCKWISE ? -1f : 1f;
        float degrees = fraction * 360.0f * spins.getIntValue();
        float angleRad = (float) Math.toRadians(degrees * directionSign);

        switch (type) {
            case SPIN -> matrices.rotate(new Quaternionf().rotationZ(angleRad));

            case FLIP -> matrices.rotate(new Quaternionf().rotationX(angleRad));

            case ROLL -> matrices.rotate(new Quaternionf().rotationY(angleRad));

            case TWIRL -> {
                // combina spin + flip para un giro más aparatoso
                matrices.rotate(new Quaternionf().rotationZ(angleRad));
                matrices.rotate(new Quaternionf().rotationX(angleRad * 0.5f));
            }

            case WAVE -> {
                // bamboleo tipo saludo, sin vuelta completa
                float waveAngle = (float) Math.sin(fraction * Math.PI * spins.getIntValue()) * 25f;
                matrices.rotate(new Quaternionf().rotationZ((float) Math.toRadians(waveAngle * directionSign)));
            }

            case POP -> {
                // pequeño pulso de escala, como si el ítem "respirara"
                float scalePulse = 1f + (float) Math.sin(fraction * Math.PI) * 0.25f;
                matrices.scale(scalePulse, scalePulse, scalePulse);
                matrices.rotate(new Quaternionf().rotationZ(angleRad * 0.3f));
            }

            case THROW_CATCH -> {
                // el ítem "sube", gira en el aire y "cae" de vuelta
                float height = (float) Math.sin(fraction * Math.PI) * 0.35f;
                matrices.translate(0f, height, 0f);
                matrices.rotate(new Quaternionf().rotationX(angleRad * 2f));
            }

            case RANDOM -> {
                // no debería llegar aquí, resolveTrick lo reemplaza antes
                matrices.rotate(new Quaternionf().rotationZ(angleRad));
            }
        }
    }

    private float easeInOutCubic(float t) {
        return t < 0.5f
                ? 4f * t * t * t
                : 1f - (float) Math.pow(-2f * t + 2f, 3) / 2f;
    }

    private enum TrickType {
        SPIN("giro"),
        FLIP("voltereta"),
        ROLL("balanceo"),
        TWIRL("giro doble"),
        WAVE("saludo"),
        POP("pulso"),
        THROW_CATCH("lanzar y coger"),
        RANDOM("aleatorio");

        private final String name;
        TrickType(String name) { this.name = name; }
        @Override public String toString() { return name; }
    }

    private enum RotateDirection {
        CLOCKWISE("sentido horario"),
        COUNTER_CLOCKWISE("sentido antihorario");

        private final String name;
        RotateDirection(String name) { this.name = name; }
        @Override public String toString() { return name; }
    }

    private enum Hand {
        MAIN_HAND("mano principal"),
        OFF_HAND("mano secundaria");

        private final String name;
        Hand(String name) { this.name = name; }
        @Override public String toString() { return name; }
    }
}