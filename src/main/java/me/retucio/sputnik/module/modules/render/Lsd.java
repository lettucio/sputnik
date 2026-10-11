package me.retucio.sputnik.module.modules.render;

import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;

import me.retucio.sputnik.Sputnik;
import me.retucio.sputnik.module.Category;
import me.retucio.sputnik.module.Module;
import me.retucio.sputnik.module.setting.settings.EnumSetting;
import me.retucio.sputnik.module.setting.settings.NumberSetting;
import me.retucio.sputnik.util.render.PostShader;

import net.minecraft.resources.Identifier;


/**
 * efecto de pantalla completa que distorsiona y tiñe el mundo. el shader vive en
 * {@code assets/sputnik/shaders/post/lsd.fsh} y lo aplica un {@link PostShader}.
 *
 * @see me.retucio.sputnik.mixin.mixins.render.GameRendererMixin
 */

public class Lsd extends Module {

    // strength, seed, rotations, time (vec4 en std140). el tiempo va en el uniform y no se lee de
    // Globals.GameTime porque ese es una fracción del día (se reinicia cada 24000 ticks) y animaría
    // el patrón lentísimo con un salto cada 20 minutos
    private static final PostShader SHADER = PostShader.builder(
                    "lsd", Identifier.fromNamespaceAndPath(Sputnik.MOD_ID, "post/lsd"))
            .uniforms("LsdConfig", new Std140SizeCalculator()
                    .putFloat().putFloat().putFloat().putFloat().get())
            .build();

    private final NumberSetting strength = sgGeneral.add(new NumberSetting(
            "intensidad",
            "cuánto se distorsiona y se tiñe la imagen",
            0.5, 0, 1, 0.01
    ));

    private final NumberSetting rotations = sgGeneral.add(new NumberSetting(
            "rotaciones",
            "cuántas vueltas da el desplazamiento; más = más remolinos",
            1, 0, 10, 0.1
    ));

    private final EnumSetting<ColorMode> color = sgGeneral.add(new EnumSetting<>(
            "color",
            "elige el color del efecto",
            ColorMode.class,
            ColorMode.RAINBOW
    ));

    private final NumberSetting speed = sgGeneral.add(new NumberSetting(
            "velocidad",
            "a qué ritmo se mueve el patrón (0 lo congela)",
            1, 0, 5, 0.1
    ));

    private long startNanos = -1;

    public Lsd() {
        super("lsd", "pero qué cojones macho", Category.RENDER);
    }

    @Override
    public void onEnable() {
        super.onEnable();
        startNanos = System.nanoTime();
    }

    /** lo llama el mixin de {@code GameRenderer} tras renderizar el mundo. */
    public void apply(RenderTarget target, GraphicsResourceAllocator pool) {
        SHADER.render(target, pool, b -> b
                .putFloat(strength.getFloatValue())
                .putFloat(color.getValue().hue)
                .putFloat(rotations.getFloatValue())
                .putFloat(getTime()));
    }

    private float getTime() {
        if (startNanos < 0) startNanos = System.nanoTime();
        // en segundos, acotado para no perder precisión de float en sesiones largas
        double elapsed = (System.nanoTime() - startNanos) / 1_000_000_000.0;
        return (float) ((elapsed * speed.getValue()) % 100_000.0);
    }

    public enum ColorMode {
        RAINBOW("gay", -1.0F),
        RED("psoe", 0.0F),
        ORANGE("ciudadanos", 0.08F),
        YELLOW("d21", 0.16F),
        GREEN("vox", 0.33F),
        CYAN("eh bildu", 0.5F),
        BLUE("pp", 0.66F),
        PURPLE("podemos", 0.78F),
        PINK("sumar", 0.92F);

        private final String name;
        private final float hue;

        ColorMode(String name, float hue) {
            this.name = name; this.hue = hue;
        }

        @Override
        public String toString() {
            return name;
        }
    }
}
