package me.retucio.sputnik.config;

import me.retucio.sputnik.util.I18nUtil;
import me.retucio.sputnik.util.KeyUtil;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BinarySerializer {

    private static final int MAGIC_NUMBER = 0x53505554;  // "SPUT"
    private static final int VERSION = 6;
    private static final int MIN_VERSION = 2;

    private static final byte TYPE_NULL = 0;
    private static final byte TYPE_BOOLEAN = 1;
    private static final byte TYPE_INT = 2;
    private static final byte TYPE_DOUBLE = 3;
    private static final byte TYPE_STRING = 4;
    private static final byte TYPE_MAP = 5;
    private static final byte TYPE_INT_ARRAY = 6;
    private static final byte TYPE_FRAME_DATA = 7;

    private static final byte MACRO_CHAT = 0;
    private static final byte MACRO_KEYBIND = 1;

    public static void writeConfig(ClientConfig config, File file) throws IOException {
        byte[] bytes = toBytes(config);
        writeBytes(bytes, file);
    }

    // serializar a bytes en memoria
    public static byte[] toBytes(ClientConfig config) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(baos)) {
            writeConfigTo(config, out);
        }
        return baos.toByteArray();
    }

    // escribir bytes a disco (puede llamarse desde un hilo de fondo)
    public static void writeBytes(byte[] bytes, File file) throws IOException {
        // escribir a archivo temporal primero para evitar corrupción si el proceso muere a mitad
        File temp = new File(file.getParent(), file.getName() + ".tmp");
        try (FileOutputStream fos = new FileOutputStream(temp);
             BufferedOutputStream out = new BufferedOutputStream(fos)) {
            out.write(bytes);
            out.flush();
            fos.getFD().sync();  // forzar flush al disco antes de renombrar
        }

        // renombrar atómicamente
        if (!temp.renameTo(file)) {
            // renameTo puede fallar entre sistemas de archivos distintos
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    // lógica de serialización compartida
    private static void writeConfigTo(ClientConfig config, DataOutputStream out) throws IOException {
        // cabezal
        out.writeInt(MAGIC_NUMBER);
        out.writeInt(VERSION);

        // el resto
        writeStringBooleanMap(out, config.moduleStates);
        writeSettingsMap(out, config.settings);
        writeStringIntArrayMap(out, config.settingsPanels);
        writeExtendableFrames(out, config.extendablePanels);
        writeStringIntArrayMap(out, config.hudPositions);
        writeStringBooleanMap(out, config.hudVisibilities);
        writeStringStringMap(out, config.hudImagePaths);
        writeFriendsMap(out, config.friends);
        writeMacros(out, config.macros);
        writeString(out, config.currentProfile);

        if (config.searchBarPosition != null) {
            out.writeBoolean(true);
            out.writeInt(config.searchBarPosition[0]);
            out.writeInt(config.searchBarPosition[1]);
        } else {
            out.writeBoolean(false);
        }
    }

    public static ClientConfig readConfig(File file)
            throws IOException {
        if (!file.exists() || file.length() == 0) {
            throw new IOException(I18nUtil.fmt("sputnik.config.error.empty",
                    "archivo de config. vacío o inexistente"));
        }

        try (DataInputStream in = new DataInputStream(
                new BufferedInputStream(new FileInputStream(file)))) {

            if (file.length() < 8) {
                throw new IOException(I18nUtil.fmt("sputnik.config.error.toosmall",
                        "archivo demasiado pequeño para ser válido"));
            }

            // verificar cabezal
            int magic = in.readInt();
            if (magic != MAGIC_NUMBER) {
                throw new IOException(I18nUtil.fmt("sputnik.config.error.invalidformat",
                        "formato de archivo inválido: %s", magic));
            }

            int version = in.readInt();
            if (version < MIN_VERSION || version > VERSION) {
                throw new IOException(I18nUtil.fmt("sputnik.config.error.invalidversion",
                        "versión inválida: %s", version));
            }

            // leer mapas. se leen a locales y la ClientConfig se construye al final: su
            // constructor la suscribe al bus de eventos, así que crearla antes de terminar
            // de leer dejaba una config. huérfana escuchando si el archivo estaba corrupto
            Map<String, Boolean> moduleStates = readStringBooleanMap(in);
            Map<String, Object> settings = readSettingsMap(in);
            Map<String, int[]> settingsPanels = readStringIntArrayMap(in);
            Map<String, ClientConfig.PanelData> extendablePanels = readExtendablePanels(in);
            Map<String, int[]> hudPositions = readStringIntArrayMap(in);
            Map<String, Boolean> hudVisibilities = readStringBooleanMap(in);
            Map<String, String> hudImagePaths = readStringStringMap(in);
            Map<String, ClientConfig.FriendData> friends = version >= 4
                    ? readFriendsMap(in)
                    : migrateFriendsMap(readStringStringMap(in));

            // v3 y v4: macros sin tipo (todas eran de chat). v5+: con tipo
            List<ClientConfig.MacroData> macros;
            if (version >= 5) macros = readMacros(in);
            else if (version >= 3) macros = readLegacyMacros(in);
            else macros = new ArrayList<>();

            String currentProfile = version >= 3 ? readString(in) : "";

            // leer pos. de la barra de búsqueda
            int[] searchBarPosition = in.readBoolean()
                    ? new int[]{in.readInt(), in.readInt()}
                    : null;

            ClientConfig config = new ClientConfig();
            config.moduleStates = moduleStates;
            config.settings = settings;
            config.settingsPanels = settingsPanels;
            config.extendablePanels = extendablePanels;
            config.hudPositions = hudPositions;
            config.hudVisibilities = hudVisibilities;
            config.hudImagePaths = hudImagePaths;
            config.friends = friends;
            config.macros = macros;
            config.currentProfile = currentProfile == null ? "" : currentProfile;
            if (searchBarPosition != null) config.searchBarPosition = searchBarPosition;
            config.legacyKeyCodes = version < 6;

            return config;
        }
    }

    public static void migrateLegacyKeyCodes(ClientConfig config) {
        config.macros = config.macros.stream().map(macro -> {
            int key = KeyUtil.fromLegacyGlfwKey(macro.key());
            List<ClientConfig.KeyData> keys = macro.keys() == null ? List.of() : macro.keys().stream()
                    .map(entry -> new ClientConfig.KeyData(KeyUtil.fromLegacyGlfwKey(entry.key()), entry.action()))
                    .toList();
            return new ClientConfig.MacroData(macro.type(), macro.name(), key, macro.lines(), keys);
        }).toList();
    }

    private static void writeStringBooleanMap(DataOutputStream out, Map<String, Boolean> map)
            throws IOException {
        if (map == null) {
            out.writeInt(0);
            return;
        }
        out.writeInt(map.size());
        for (Map.Entry<String, Boolean> entry : map.entrySet()) {
            writeString(out, entry.getKey());
            out.writeBoolean(entry.getValue());
        }
    }

    private static Map<String, Boolean> readStringBooleanMap(DataInputStream in)
            throws IOException {
        int size = in.readInt();
        Map<String, Boolean> map = new HashMap<>(size);
        for (int i = 0; i < size; i++) {
            String key = readString(in);
            boolean value = in.readBoolean();
            map.put(key, value);
        }
        return map;
    }

    private static void writeSettingsMap(DataOutputStream out, Map<String, Object> map)
            throws IOException {
        if (map == null) {
            out.writeInt(0);
            return;
        }
        out.writeInt(map.size());
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            writeString(out, entry.getKey());
            writeSettingValue(out, entry.getValue());
        }
    }

    private static Map<String, Object> readSettingsMap(DataInputStream in)
            throws IOException {
        int size = in.readInt();
        Map<String, Object> map = new HashMap<>(size);
        for (int i = 0; i < size; i++) {
            String key = readString(in);
            Object value = readSettingValue(in);
            map.put(key, value);
        }
        return map;
    }

    private static void writeSettingValue(DataOutputStream out, Object value)
            throws IOException {
        switch (value) {
            case Boolean b -> {
                out.writeByte(TYPE_BOOLEAN);
                out.writeBoolean(b);
            }
            case Integer i -> {
                out.writeByte(TYPE_INT);
                out.writeInt(i);
            }
            case Double v -> {
                out.writeByte(TYPE_DOUBLE);
                out.writeDouble(v);
            }
            case String s -> {
                out.writeByte(TYPE_STRING);
                writeString(out, s);
            }
            case Map<?, ?> map -> {
                out.writeByte(TYPE_MAP);
                writeGenericMap(out, map);
            }  // fallback
            case null, default -> out.writeByte(TYPE_NULL);
        }
    }

    private static Object readSettingValue(DataInputStream in) throws IOException {
        byte type = in.readByte();
        return switch (type) {
            case TYPE_BOOLEAN -> in.readBoolean();
            case TYPE_INT -> in.readInt();
            case TYPE_DOUBLE -> in.readDouble();
            case TYPE_STRING -> readString(in);
            case TYPE_MAP -> readGenericMap(in);
            default -> null;
        };
    }

    private static void writeGenericMap(DataOutputStream out, Map<?, ?> map)
            throws IOException {
        if (map == null) {
            out.writeInt(0);
            return;
        }
        out.writeInt(map.size());
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            writeObject(out, entry.getKey());
            writeObject(out, entry.getValue());
        }
    }

    private static Map<Object, Object> readGenericMap(DataInputStream in)
            throws IOException {
        int size = in.readInt();
        Map<Object, Object> map = new HashMap<>(size);
        for (int i = 0; i < size; i++) {
            Object key = readObject(in);
            Object value = readObject(in);
            map.put(key, value);
        }
        return map;
    }

    private static void writeObject(DataOutputStream out, Object obj)
            throws IOException {
        switch (obj) {
            case String s -> {
                out.writeByte(TYPE_STRING);
                writeString(out, s);
            }
            case Boolean b -> {
                out.writeByte(TYPE_BOOLEAN);
                out.writeBoolean(b);
            }
            case Number number -> {
                if (obj instanceof Integer) {
                    out.writeByte(TYPE_INT);
                    out.writeInt((Integer) obj);
                } else if (obj instanceof Double) {
                    out.writeByte(TYPE_DOUBLE);
                    out.writeDouble((Double) obj);
                }
            }
            default -> {
                out.writeByte(TYPE_STRING);
                writeString(out, obj.toString());
            }
        }
    }

    private static Object readObject(DataInputStream in) throws IOException {
        byte type = in.readByte();
        return switch (type) {
            case TYPE_STRING -> readString(in);
            case TYPE_BOOLEAN -> in.readBoolean();
            case TYPE_INT -> in.readInt();
            case TYPE_DOUBLE -> in.readDouble();
            default -> null;
        };
    }

    private static void writeStringIntArrayMap(DataOutputStream out, Map<String, int[]> map)
            throws IOException {
        if (map == null) {
            out.writeInt(0);
            return;
        }
        out.writeInt(map.size());
        for (Map.Entry<String, int[]> entry : map.entrySet()) {
            writeString(out, entry.getKey());
            int[] array = entry.getValue();
            if (array == null) {
                out.writeInt(0);
            } else {
                out.writeInt(array.length);
                for (int value : array) {
                    out.writeInt(value);
                }
            }
        }
    }

    private static Map<String, int[]> readStringIntArrayMap(DataInputStream in)
            throws IOException {
        int size = in.readInt();
        Map<String, int[]> map = new HashMap<>(size);
        for (int i = 0; i < size; i++) {
            String key = readString(in);
            int arraySize = in.readInt();
            int[] array = new int[arraySize];
            for (int j = 0; j < arraySize; j++) {
                array[j] = in.readInt();
            }
            map.put(key, array);
        }
        return map;
    }

    private static void writeExtendableFrames(DataOutputStream out, Map<String, ClientConfig.PanelData> map)
            throws IOException {
        if (map == null) {
            out.writeInt(0);
            return;
        }
        out.writeInt(map.size());
        for (Map.Entry<String, ClientConfig.PanelData> entry : map.entrySet()) {
            writeString(out, entry.getKey());
            ClientConfig.PanelData data = entry.getValue();
            out.writeInt(data.x());
            out.writeInt(data.y());
            out.writeBoolean(data.extended());
        }
    }

    private static Map<String, ClientConfig.PanelData> readExtendablePanels(DataInputStream in) throws IOException {
        int size = in.readInt();
        Map<String, ClientConfig.PanelData> map = new HashMap<>(size);
        for (int i = 0; i < size; i++) {
            String key = readString(in);
            int x = in.readInt();
            int y = in.readInt();
            boolean extended = in.readBoolean();
            map.put(key, new ClientConfig.PanelData(x, y, extended));
        }
        return map;
    }

    private static void writeStringStringMap(DataOutputStream out, Map<String, String> map)
            throws IOException {
        if (map == null) {
            out.writeInt(0);
            return;
        }
        out.writeInt(map.size());
        for (Map.Entry<String, String> entry : map.entrySet()) {
            writeString(out, entry.getKey());
            writeString(out, entry.getValue());
        }
    }

    private static Map<String, String> readStringStringMap(DataInputStream in)
            throws IOException {
        int size = in.readInt();
        Map<String, String> map = new HashMap<>(size);
        for (int i = 0; i < size; i++) {
            String key = readString(in);
            String value = readString(in);
            map.put(key, value);
        }
        return map;
    }

    // v5+: por macro va un id de tipo, luego nombre y tecla, y por último lo propio del tipo
    // (líneas en las de chat, pares tecla/acción en las Keybind). los null (que pueden venir
    // de un json antiguo) se tratan como chat / lista vacía
    private static void writeMacros(DataOutputStream out, List<ClientConfig.MacroData> macros)
            throws IOException {
        if (macros == null) {
            out.writeInt(0);
            return;
        }
        out.writeInt(macros.size());
        for (ClientConfig.MacroData macro : macros) {
            boolean keybind = macro.type() == ClientConfig.MacroType.KEYBIND;

            out.writeByte(keybind ? MACRO_KEYBIND : MACRO_CHAT);
            writeString(out, macro.name());
            out.writeInt(macro.key());

            if (keybind) {
                List<ClientConfig.KeyData> keys = macro.keys() == null ? List.of() : macro.keys();
                out.writeInt(keys.size());
                for (ClientConfig.KeyData k : keys) {
                    out.writeInt(k.key());
                    out.writeInt(k.action());
                }
            } else {
                List<String> lines = macro.lines() == null ? List.of() : macro.lines();
                out.writeInt(lines.size());
                for (String line : lines) writeString(out, line);
            }
        }
    }

    private static List<ClientConfig.MacroData> readMacros(DataInputStream in) throws IOException {
        int size = in.readInt();
        List<ClientConfig.MacroData> macros = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            byte type = in.readByte();
            String name = readString(in);
            int key = in.readInt();

            switch (type) {
                case MACRO_CHAT -> {
                    int lineCount = in.readInt();
                    List<String> lines = new ArrayList<>(lineCount);
                    for (int j = 0; j < lineCount; j++) lines.add(readString(in));
                    macros.add(ClientConfig.MacroData.chat(name, key, lines));
                }
                case MACRO_KEYBIND -> {
                    int keyCount = in.readInt();
                    List<ClientConfig.KeyData> keys = new ArrayList<>(keyCount);
                    for (int j = 0; j < keyCount; j++) keys.add(new ClientConfig.KeyData(in.readInt(), in.readInt()));
                    macros.add(ClientConfig.MacroData.keybind(name, key, keys));
                }
                // no hay forma de saltarse una macro de un tipo que no conocemos (no se sabe
                // cuánto ocupa), así que lo único seguro es fallar
                default -> throw new IOException(I18nUtil.fmt("sputnik.config.error.invalidmacro",
                        "tipo de macro desconocido: %s", type));
            }
        }
        return macros;
    }

    // v3 y v4: formato de antes de que hubiera tipos (nombre, tecla, líneas). eran todas de chat
    private static List<ClientConfig.MacroData> readLegacyMacros(DataInputStream in) throws IOException {
        int size = in.readInt();
        List<ClientConfig.MacroData> macros = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            String name = readString(in);
            int key = in.readInt();
            int lineCount = in.readInt();
            List<String> lines = new ArrayList<>(lineCount);
            for (int j = 0; j < lineCount; j++) lines.add(readString(in));
            macros.add(ClientConfig.MacroData.chat(name, key, lines));
        }
        return macros;
    }

    private static void writeFriendsMap(DataOutputStream out, Map<String, ClientConfig.FriendData> map)
            throws IOException {
        if (map == null) {
            out.writeInt(0);
            return;
        }
        out.writeInt(map.size());
        for (Map.Entry<String, ClientConfig.FriendData> entry : map.entrySet()) {
            writeString(out, entry.getKey());
            ClientConfig.FriendData data = entry.getValue();
            writeString(out, data.name());
            writeString(out, data.nick());
            out.writeLong(data.befriendedAt());
        }
    }

    private static Map<String, ClientConfig.FriendData> readFriendsMap(DataInputStream in)
            throws IOException {
        int size = in.readInt();
        Map<String, ClientConfig.FriendData> map = new HashMap<>(size);
        for (int i = 0; i < size; i++) {
            String uuid = readString(in);
            String name = readString(in);
            String nick = readString(in);
            long befriendedAt = in.readLong();
            map.put(uuid, new ClientConfig.FriendData(name, nick, befriendedAt));
        }
        return map;
    }

    private static Map<String, ClientConfig.FriendData> migrateFriendsMap(Map<String, String> legacy) {
        Map<String, ClientConfig.FriendData> map = new HashMap<>(legacy.size());
        long now = System.currentTimeMillis();
        for (Map.Entry<String, String> entry : legacy.entrySet()) {
            map.put(entry.getKey(), new ClientConfig.FriendData(entry.getValue(), entry.getValue(), now));
        }
        return map;
    }

    private static void writeString(DataOutputStream out, String str) throws IOException {
        if (str == null) {
            out.writeInt(-1);
            return;
        }
        byte[] bytes = str.getBytes(StandardCharsets.UTF_8);
        out.writeInt(bytes.length);
        out.write(bytes);
    }

    private static String readString(DataInputStream in) throws IOException {
        int length = in.readInt();
        if (length == -1) return null;
        byte[] bytes = new byte[length];
        in.readFully(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }
}
