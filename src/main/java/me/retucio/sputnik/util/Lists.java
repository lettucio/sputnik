package me.retucio.sputnik.util;


import me.retucio.sputnik.Sputnik;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.ProtocolInfo;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketType;
import net.minecraft.network.protocol.configuration.ConfigurationProtocols;
import net.minecraft.network.protocol.game.GameProtocols;
import net.minecraft.network.protocol.handshake.HandshakeProtocols;
import net.minecraft.network.protocol.login.LoginProtocols;
import net.minecraft.network.protocol.status.StatusProtocols;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.NonNull;

import java.awt.*;
import java.util.*;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.stream.Stream;

import static me.retucio.sputnik.util.Colors.*;

public class Lists {

    public static final List<EntityType<?>> entityList = BuiltInRegistries.ENTITY_TYPE.stream().toList();
    public static Map<EntityType<?>, String> entityNames;

    public static final List<ParticleType<?>> particleList = BuiltInRegistries.PARTICLE_TYPE.stream().toList();
    public static Map<ParticleType<?>, String> particleNames;

    public static final List<Item> itemList = BuiltInRegistries.ITEM.stream().toList();
    public static Map<Item, String> itemNames;

    public static final List<Block> blockList = BuiltInRegistries.BLOCK.stream().toList();
    public static Map<Block, String> blockNames;

    public static final List<SoundEvent> soundList = new ArrayList<>(BuiltInRegistries.SOUND_EVENT.stream().toList());
    public static Map<SoundEvent, String> soundNames;

    public static final List<MenuType<?>> screenList = BuiltInRegistries.MENU.stream().toList();
    public static Map<MenuType<?>, String> screenNames;

    public static List<Item> foodList = new ArrayList<>();
    public static Map<Item, String> foodNames = new HashMap<>();

    public static List<PacketType<? extends Packet<?>>> packetList = new ArrayList<>();
    public static Map<PacketType<? extends @NonNull Packet<?>>, String> packetNames = new HashMap<>();
    public static List<PacketType<? extends @NonNull Packet<?>>> c2sPacketList = new ArrayList<>();
    public static Map<PacketType<? extends @NonNull Packet<?>>, String> c2sPacketNames = new HashMap<>();
    public static List<PacketType<? extends @NonNull Packet<?>>> s2cPacketList = new ArrayList<>();
    public static Map<PacketType<? extends @NonNull Packet<?>>, String> s2cPacketNames = new HashMap<>();

    public static final List<Color> colorList = new ArrayList<>();
    public static final List<String> fontList = new ArrayList<>();

    public static void init() {
        soundList.add(0, me.retucio.sputnik.util.Sounds.EMPTY);

        entityNames = getMapOfLists(entityList,
                entityList.stream().map(EntityType::getDescriptionId).toList());

        particleNames = getMapOfLists(particleList,
                particleList.stream().map(particle ->
                        BuiltInRegistries.PARTICLE_TYPE.getKey(particle).toLanguageKey()
                ).toList());

        itemNames = getMapOfLists(itemList,
                itemList.stream().map(Item::getDescriptionId).toList());

        blockNames = getMapOfLists(blockList,
                blockList.stream().map(Block::getDescriptionId).toList());

        soundNames = getMapOfLists(soundList,
                soundList.stream().map(sound ->
                        sound.location().toShortLanguageKey()
                ).toList());
        soundNames.put(Sounds.EMPTY, "NINGUNO");

        screenNames = getMapOfLists(screenList,
                screenList.stream().map(screen ->
                        BuiltInRegistries.MENU.getKey(screen).toLanguageKey()
                ).toList());

        colorList.addAll(Arrays.asList(
                RED, ORANGE, YELLOW, LIME, GREEN, CYAN,
                CELESTE, BLUE, PURPLE, MAGENTA, PINK,
                LAVENDER, WHITE, SILVER, GRAY, BLACK, BROWN
        ));

        fontList.addAll(List.of(
                "bahnschrift", "calibri", "cantarell", "comic-sans-ms",
                "deja-vu-sans-mono", "new-times-roman", "roboto", "segoe-ui",
                "ubuntu"
        ));

        Stream.of(
                        StatusProtocols.CLIENTBOUND_TEMPLATE,
                        LoginProtocols.CLIENTBOUND_TEMPLATE,
                        ConfigurationProtocols.CLIENTBOUND_TEMPLATE,
                        GameProtocols.CLIENTBOUND_TEMPLATE
                )
                .map(ProtocolInfo.DetailsProvider::details)
                .forEach(details -> details.listPackets((type, _) -> {
                    s2cPacketList.add(type);
                    s2cPacketNames.put(type, type.id().toShortString());
                }));

        Stream.of(
                        HandshakeProtocols.SERVERBOUND_TEMPLATE,
                        StatusProtocols.SERVERBOUND_TEMPLATE,
                        LoginProtocols.SERVERBOUND_TEMPLATE,
                        ConfigurationProtocols.SERVERBOUND_TEMPLATE,
                        GameProtocols.SERVERBOUND_TEMPLATE
                )
                .map(ProtocolInfo.DetailsProvider::details)
                .forEach(details -> details.listPackets((type, _) -> {
                    c2sPacketList.add(type);
                    c2sPacketNames.put(type, type.id().toShortString());
                }));

        packetList.addAll(c2sPacketList);
        packetList.addAll(s2cPacketList);
        packetNames.putAll(c2sPacketNames);
        packetNames.putAll(s2cPacketNames);
    }

    public static <T> Map<T, Boolean> allTrue(List<T> options) {
        Map<T, Boolean> map = new HashMap<>();
        for (T option : options) map.put(option, true);
        return map;
    }

    @SafeVarargs
    public static <T> Map<T, Boolean> allTrueExcept(List<T> options, T... exceptions) {
        Map<T, Boolean> map = allTrue(options);
        for (T exception : exceptions) map.replace(exception, false);
        return map;
    }

    public static <T> Map<T, Boolean> allTrueExcept(List<T> options, Predicate<T> not) {
        Map<T, Boolean> map = allTrue(options);
        map.keySet().forEach(t -> { if (not.test(t)) map.put(t, false); });
        return map;
    }

    public static <T> Map<T, Boolean> allFalse(List<T> options) {
        Map<T, Boolean> map = new HashMap<>();
        for (T option : options) map.put(option, false);
        return map;
    }

    @SafeVarargs
    public static <T> Map<T, Boolean> allFalseExcept(List<T> options, T... exceptions) {
        Map<T, Boolean> map = allFalse(options);
        for (T exception : exceptions) map.replace(exception, true);
        return map;
    }

    public static <T> Map<T, Boolean> allFalseExcept(List<T> options, Predicate<T> not) {
        Map<T, Boolean> map = allFalse(options);
        map.keySet().forEach(t -> { if (not.test(t)) map.put(t, true); });
        return map;
    }

    public static <T> Map<T, String> getMapOfLists(List<T> options, List<String> names) {
        Map<T, String> result = new HashMap<>();

        // no exceder los límites de ninguna de las dos listas
        int size = Math.min(options.size(), names.size());

        for (int i = 0; i < size; i++) {
            result.put(options.get(i), names.get(i));
        }

        return result;
    }
}
