package me.retucio.sputnik.command.commands;


import me.retucio.sputnik.util.I18nUtil;
import com.github.retucio.neutrino.EventListener;
import me.retucio.sputnik.Sputnik;
import me.retucio.sputnik.command.Command;
import me.retucio.sputnik.event.TickEvent;
import me.retucio.sputnik.util.ChatUtil;
import me.retucio.sputnik.util.MiscUtil;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.WorldVersion;
import net.minecraft.client.Screenshot;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.pack.PackFormat;
import net.minecraft.sounds.SoundEvents;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.arguments.StringArgumentType;

import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.concurrent.ThreadLocalRandom;


/**
 * literalmente robado de <a href="https://github.com/0xTas/stardust/blob/main/src/main/java/dev/stardust/commands/Panorama.java">aquí</a>
 */

public class PanoramaCommand extends Command {

    private int i = -1;
    int timer = 10;

    boolean ready = false;
    boolean warming = false;

    private float prevYaw;
    private float prevPitch;

    private int prevWidth;
    private int prevHeight;

    private boolean prevHudHidden;

    @Nullable Path dir = null;

    public PanoramaCommand() {
        super("panorama", "sputnik.commands.panorama.desc");
    }

    private void takeScreenshot() {
        if (dir == null) return;

        Screenshot.grab(
                dir.toFile(),
                "panorama_" + i + ".png",
                mc.gameRenderer.mainRenderTarget(),
                1, msg -> Sputnik.LOGGER.info(msg.getString())
        );

        i++;
        warming = false;
    }

    private void begin(String name) {
        if (mc.player == null) return;

        dir = FabricLoader.getInstance().getGameDir().resolve(Sputnik.MOD_ID + "/panoramas/" + name);
        dir.toFile().mkdirs();

        i = 0;
        warming = false;

        prevYaw = mc.player.getYRot();
        prevPitch = mc.player.getXRot();
        prevWidth = mc.getWindow().getWidth();
        prevHeight = mc.getWindow().getHeight();
        prevHudHidden = mc.gui.hud.isHidden();

        mc.getWindow().setWidth(4096);
        mc.getWindow().setHeight(4096);
        mc.gameRenderer.mainRenderTarget().resize(4096, 4096);
    }

    private void assembleResourcePack() {
        if (dir == null) return;

        Path resourcePacks = FabricLoader.getInstance().getGameDir().resolve("resourcepacks");
        Path screenshotsFolder = FabricLoader.getInstance().getGameDir().resolve(Sputnik.MOD_ID + "/panoramas/" + dir.getFileName() + "/screenshots");
        Path customBaseFolder = resourcePacks.resolve(dir.getFileName());
        Path customPackFolder = customBaseFolder.resolve("assets/minecraft/textures/gui/title/background/");
        customPackFolder.toFile().mkdirs();

        String mcMeta =
                """
                {
                    "pack":
                        {
                            "min_format": [65, 0],
                            "max_format": [%d, 0],
                            "description": "%s"
                        }
                }
                """.formatted(
                        getPackVersion(),
                        Component.translatable("sputnik.commands.panorama.packdesc").getString()
                );

        try {
            int luckyNumber = ThreadLocalRandom.current().nextInt(6);
            Files.walkFileTree(screenshotsFolder, new SimpleFileVisitor<>() {
                public @NonNull FileVisitResult visitFile(@NonNull Path file, @NonNull BasicFileAttributes attrs) {
                    MiscUtil.copy(file.toFile(), customPackFolder.resolve(file.getFileName()).toFile());

                    // pack.png random de alguna de los screenshots
                    if (file.getFileName().toString().contains(String.valueOf(luckyNumber))) {
                        MiscUtil.copy(file.toFile(), customBaseFolder.resolve("pack.png").toFile());
                    }

                    return FileVisitResult.CONTINUE;
                }
            });

            File packMeta = customBaseFolder.resolve("pack.mcmeta").toFile();
            if (!packMeta.createNewFile()) {
                ChatUtil.error(Component.translatable("sputnik.commands.panorama.errorassemble").getString());
                return;
            }
            Files.write(packMeta.toPath(), mcMeta.getBytes());

            // eliminar el efecto vignette feo de cojones que usa Minecraft por defecto
            BufferedImage transparentOverlay = new BufferedImage(16, 128, BufferedImage.TYPE_INT_ARGB);
            File overlayImage = customPackFolder.resolve("panorama_overlay.png").toFile();
            ImageIO.write(transparentOverlay, "PNG", overlayImage);
        } catch (Exception e) {
            ChatUtil.error(I18nUtil.fmt("sputnik.commands.panorama.ioerror", "error de i/o"));
            Sputnik.LOGGER.error(e);
        }

        ready = false;
        if (mc.player != null) {
            mc.player.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1f, 1f);
            ChatUtil.info(Component.translatable("sputnik.commands.panorama.ready").getString());
        }
    }

    @EventListener
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || dir == null) return;

        if (timer > 0) {
            --timer;
            return;
        } else {
            timer = 10;
        }

        if (ready) {
            assembleResourcePack();
        }
        if (i < 0) return;

        switch (i) {
            case 0 -> {
                if (!warming) {
                    mc.gameRenderer.mainCamera().enablePanoramicMode();
                    mc.gameRenderer.setRenderBlockOutline(false);
                    mc.execute(() -> {
                        synchronized (mc.levelRenderer) {
                            mc.levelRenderer.notifyAll();
                        }
                    });
                    if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
                    mc.player.setYRot(prevYaw);
                    mc.player.setXRot(0f);
                    warming = true;
                } else takeScreenshot();
            }
            case 1 -> {
                if (!warming) {
                    mc.player.setYRot((prevYaw + 90f) % 360f);
                    mc.player.setXRot(0f);
                    warming = true;
                } else takeScreenshot();
            }
            case 2 -> {
                if (!warming) {
                    mc.player.setYRot((prevYaw + 180f) % 360f);
                    mc.player.setXRot(0f);
                    warming = true;
                } else takeScreenshot();
            }
            case 3 -> {
                if (!warming) {
                    mc.player.setYRot((prevYaw - 90f) % 360f);
                    mc.player.setXRot(0f);
                    warming = true;
                } else takeScreenshot();
            }
            case 4 -> {
                if (!warming) {
                    mc.player.setYRot(prevYaw);
                    mc.player.setXRot(-90f);
                    warming = true;
                } else takeScreenshot();
            }
            default -> {
                if (!warming) {
                    mc.player.setYRot(prevYaw);
                    mc.player.setXRot(90f);
                    warming = true;
                } else {
                    takeScreenshot();
                    i = -1;
                    mc.player.setYRot(prevYaw);
                    mc.player.setXRot(prevPitch);
                    mc.gameRenderer.mainCamera().disablePanoramicMode();
                    mc.gameRenderer.setRenderBlockOutline(true);
                    mc.getWindow().setWidth(prevWidth);
                    mc.getWindow().setHeight(prevHeight);
                    if (mc.gui.hud.isHidden() != prevHudHidden) mc.gui.hud.toggle();
                    mc.gameRenderer.mainRenderTarget().resize(prevWidth, prevHeight);
                    mc.execute(() -> {
                        synchronized (mc.levelRenderer) {
                            mc.levelRenderer.notifyAll();
                        }
                    });

                    timer = 100;  // esperar a que las capturas se escriban
                    ready = true;
                    ChatUtil.info(Component.translatable("sputnik.commands.panorama.finalizing").getString());
                }
            }
        }
    }

    @Override
    public void build(LiteralArgumentBuilder<SuggestionContext> builder) {
        builder.then(
                argument("name", StringArgumentType.word()).executes(ctx -> {
                    String name = ctx.getArgument("name", String.class);
                    begin(name);
                    return SUCCESS;
                })
        );
    }

    public static int getPackVersion() {
        WorldVersion version = SharedConstants.getCurrentVersion();
        PackFormat format = version.packVersion(PackType.CLIENT_RESOURCES);
        return format.major();
    }
}