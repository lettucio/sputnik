package me.retucio.sputnik.util;

import com.github.retucio.neutrino.EventListener;
import me.retucio.sputnik.Sputnik;
import me.retucio.sputnik.event.TickEvent;
import me.retucio.sputnik.module.ModuleManager;
import me.retucio.sputnik.module.modules.client.Hud;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.Vec3i;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.io.IOUtils;
import org.joml.Vector3d;
import org.joml.Vector3f;
import com.mojang.blaze3d.platform.InputConstants;

import java.io.*;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static me.retucio.sputnik.Sputnik.mc;


public class MiscUtil {

    public static Screen screen;

    @EventListener
    public static void onTick(TickEvent.Post event) {
        if (screen != null && mc.gui.screen() == null) {
            mc.gui.setScreen(screen);
            screen = null;
        }
    }

    // un mundo abierto a LAN no cuenta como un solo jugador
    public static boolean isSingleplayer() {
        IntegratedServer server = mc.getSingleplayerServer();
        return server != null && !server.isPublished();
    }

    public static void copyVector(Vector3d dst, Vec3 src) {
        dst.x = src.x;
        dst.y = src.y;
        dst.z = src.z;
    }

    public static <T extends Number> T getHighest(List<T> list) {
        if (list.isEmpty()) return null;
        if (list.getFirst() == null) return null;
        T maxValue = list.getFirst();
        for (T t : list) {
            if (t.doubleValue() > maxValue.doubleValue()) {
                maxValue = t;
            }
        }

        return maxValue;
    }

    public static String getCurrentFormattedTime() {
        return getFormattedTime(System.currentTimeMillis());
    }

    public static String getFormattedTime(long timeMillis) {
        try {
            Hud hud = ModuleManager.INSTANCE.getModuleByClass(Hud.class);
            Instant instant = Instant.ofEpochMilli(timeMillis);
            ZoneOffset offset = ZoneOffset.ofHours(hud.timezone.getIntValue());
            LocalTime time = LocalTime.from(instant.atOffset(offset));

            boolean is24 = hud.timeFormat.is(Hud.TimeFormat.TWENTY_FOUR_HOUR);
            DateTimeFormatter format = DateTimeFormatter.ofPattern(is24 ? "HH:mm" : "hh:mm a");
            return time.format(format);
        } catch (Exception e) {
            return "??:??";
        }
    }

    public static String removeAccentMarks(String text) {
        return text
                .replace("Á", "A")
                .replace("É", "E")
                .replace("Í", "I")
                .replace("Ó", "O")
                .replace("Ú", "U")
                .replace("á", "a")
                .replace("é", "e")
                .replace("í", "i")
                .replace("ó", "o")
                .replace("ú", "u");
    }

    public static String getPasteContent(int maxLength) {
        if (maxLength == -1) return mc.keyboardHandler.getClipboard();
        return mc.keyboardHandler.getClipboard().substring(0, Math.min(maxLength, mc.keyboardHandler.getClipboard().length()));
    }

    public static void backspace(StringBuilder buffer) {
        if (KeyUtil.isKeyDown(InputConstants.KEY_LCONTROL)) {
            for (int i = buffer.length() - 1; i >= 0; i--) {
                char c = buffer.charAt(i);
                buffer.deleteCharAt(i);
                if (c == ' ') break;
            }
        } else {
            if (!buffer.isEmpty()) {
                buffer.deleteCharAt(buffer.length() - 1);
            }
        }
    }


    public static void copy(File from, File to) {
        try (InputStream in = new FileInputStream(from);
             OutputStream out = new FileOutputStream(to)) {
            in.transferTo(out);
        } catch (IOException e) {
            Sputnik.LOGGER.error("error copying from file \"{}\" to file \"{}\".", from.getName(), to.getName(), e);
        }
    }

    public static void copy(InputStream in, File to) {
        try (OutputStream out = new FileOutputStream(to)) {
            in.transferTo(out);
        } catch (IOException e) {
            Sputnik.LOGGER.error("error writing to file \"{}\".", to.getName(), e);
        } finally {
            IOUtils.closeQuietly(in);
        }
    }


    public static Vec3 vec3dOf(Vector3f v) {
        return new Vec3(v.x, v.y, v.z);
    }

    public static Vector3f vec3fOf(Vec3 v) {
        return new Vector3f((float) v.x, (float) v.y, (float) v.z);
    }

    public static Vec3i vec3iOf(Vec3 v) { return new Vec3i((int) v.x, (int) v.y, (int) v.z); }
}
