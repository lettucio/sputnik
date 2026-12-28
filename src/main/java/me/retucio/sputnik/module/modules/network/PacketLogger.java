package me.retucio.sputnik.module.modules.network;

import me.retucio.sputnik.util.I18nUtil;
import com.github.retucio.neutrino.EventListener;
import me.retucio.sputnik.event.network.PacketEvent;
import me.retucio.sputnik.module.Category;
import me.retucio.sputnik.module.Module;
import me.retucio.sputnik.module.setting.settings.EnumSetting;
import me.retucio.sputnik.module.setting.settings.FileSetting;
import me.retucio.sputnik.module.setting.settings.ListSetting;
import me.retucio.sputnik.ui.hud.HudRenderer;
import me.retucio.sputnik.util.ChatUtil;
import me.retucio.sputnik.util.Lists;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketType;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;


public class PacketLogger extends Module {

    private static final DateTimeFormatter TIME = DateTimeFormatter
            .ofPattern("HH:mm:ss.SSS")
            .withZone(ZoneId.systemDefault());

    private static final int QUEUE_CAPACITY = 8192;
    private static final int BATCH_SIZE = 256;

    private final ListSetting<PacketType<? extends Packet<?>>> packets = sgGeneral.add(new ListSetting<>(
            "paquetes", "paquetes a loguear",
            Lists.packetList, Lists.allFalse(Lists.packetList), Lists.packetNames
    ));

    private final EnumSetting<LogMode> mode = sgGeneral.add(new EnumSetting<>(
            "modo de logueo", "de qué manera loguear los paquetes",
            LogMode.class, LogMode.FILE
    ));

    private final FileSetting file = sgGeneral.add(new FileSetting(
            "archivo", "archivo donde loguear los paquetes",
            "sputnik/packets.log"
    )).visibility(() -> mode.is(LogMode.FILE));

    private final BlockingQueue<String> queue = new ArrayBlockingQueue<>(QUEUE_CAPACITY);
    private final AtomicInteger dropped = new AtomicInteger();

    private volatile boolean running;
    private volatile Thread writer;

    public PacketLogger() {
        super("logger de paquetes", "loguea paquetes", Category.NETWORK);
    }

    @Override
    public void onEnable() {
        startWriter();
    }

    @Override
    public void onDisable() {
        stopWriter();
    }

    @EventListener
    private void onPacketSend(PacketEvent.Send event) {
        handle("OUT", event.getPacket());
    }

    @EventListener
    private void onPacketReceive(PacketEvent.Receive event) {
        handle("IN", event.getPacket());
    }

    private void handle(String direction, Packet<?> packet) {
        if (packet == null || !packets.isEnabled(packet.type())) return;

        String name = nameOf(packet);
        String body = describe(packet);

        switch (mode.getValue()) {
            case CHAT -> onGameThread(() -> ChatUtil.info("[" + direction + "] " + body));
            case NOTIFICATION -> onGameThread(() -> HudRenderer.INSTANCE.pushNotification(name, body));
            case FILE -> enqueue("[" + TIME.format(Instant.now()) + "] [" + direction + "] " + name + " " + body);
        }
    }

    private static void onGameThread(Runnable action) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isSameThread()) action.run();
        else mc.execute(action);
    }

    private static String nameOf(Packet<?> packet) {
        PacketType<?> type = packet.type();
        return type.id().toString();
    }

    private static String describe(Packet<?> packet) {
        try {
            return String.valueOf(packet);
        } catch (Throwable t) {
            return packet.getClass().getSimpleName() + " <toString failed: " + t + ">";
        }
    }

    private void enqueue(String line) {
        if (!running) return;
        if (!queue.offer(line)) dropped.incrementAndGet();
    }

    private void startWriter() {
        if (running) return;

        Path path = file.getPath().toAbsolutePath();

        queue.clear();
        dropped.set(0);
        running = true;

        Thread thread = new Thread(() -> writerLoop(path), "sputnik-packet-logger");
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY);
        writer = thread;
        thread.start();
    }

    private void stopWriter() {
        if (!running) return;
        running = false;

        Thread thread = writer;
        writer = null;
        if (thread == null) return;

        try {
            thread.join(2000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        int lost = dropped.getAndSet(0);
        if (lost > 0) {
            onGameThread(() -> ChatUtil.warn(I18nUtil.fmt("sputnik.module.packetlogger.dropped", "se descartaron %s paquetes (cola llena)", lost)));
        }
    }

    private void writerLoop(Path path) {
        try {
            Path parent = path.getParent();
            if (parent != null) Files.createDirectories(parent);

            try (BufferedWriter out = Files.newBufferedWriter(
                    path, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {

                out.write("--- sesión iniciada " + Instant.now() + " ---");
                out.newLine();
                out.flush();

                List<String> batch = new ArrayList<>(BATCH_SIZE);

                while (running || !queue.isEmpty()) {
                    String first = queue.poll(250, TimeUnit.MILLISECONDS);
                    if (first == null) continue;

                    batch.add(first);
                    queue.drainTo(batch, BATCH_SIZE - 1);

                    for (String line : batch) {
                        out.write(line);
                        out.newLine();
                    }
                    batch.clear();
                    out.flush();
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IOException e) {
            running = false;
            queue.clear();
            onGameThread(() -> {
                ChatUtil.error(I18nUtil.fmt("sputnik.module.packetlogger.writefailed", "no se pudo escribir el log: %s", e.getMessage()));
                toggle();
            });
        }
    }

    private enum LogMode {
        CHAT("chat"),
        NOTIFICATION("notis"),
        FILE("archivo");

        private final String name;
        LogMode(String name) { this.name = name; }
        @Override public String toString() { return name; }
    }
}