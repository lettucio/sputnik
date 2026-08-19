package me.retucio.sputnik.config;

import me.retucio.sputnik.Sputnik;
import me.retucio.sputnik.util.I18nUtil;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;


public class ProfileManager {

    public static final int MAX_NAME_LENGTH = 32;

    private static final File DIR = new File("sputnik/profiles");
    private static final String EXTENSION = ".dat";

    public static ProfileManager INSTANCE;

    public List<String> getProfileNames() {
        File[] files = DIR.listFiles((dir, name) -> name.endsWith(EXTENSION));
        if (files == null) return List.of();

        List<String> names = new ArrayList<>();
        for (File file : files) {
            String name = file.getName();
            names.add(name.substring(0, name.length() - EXTENSION.length()));
        }
        names.sort(Comparator.naturalOrder());
        return names;
    }

    public boolean exists(String name) {
        return fileOf(name).exists();
    }

    public String getCurrent() {
        return ConfigManager.INSTANCE.getConfig().currentProfile;
    }

    // vuelca la config. viva en el perfil y lo deja como actual
    public boolean save(String name) {
        if (!isValidName(name)) return false;

        if (!DIR.exists() && !DIR.mkdirs()) {
            Sputnik.LOGGER.error(I18nUtil.fmt("sputnik.profile.error.dir",
                    "no se pudo crear el directorio de perfiles"));
            return false;
        }

        ConfigManager.INSTANCE.setCurrentProfile(name);
        try {
            BinarySerializer.writeConfig(ConfigManager.INSTANCE.getConfig(), fileOf(name));
            return true;
        } catch (IOException e) {
            Sputnik.LOGGER.error(I18nUtil.fmt("sputnik.profile.error.saving",
                    "error al guardar el perfil \"%s\"", name), e);
            return false;
        }
    }

    public boolean load(String name) {
        if (!exists(name)) return false;

        ClientConfig profile;
        try {
            profile = BinarySerializer.readConfig(fileOf(name));
        } catch (IOException e) {
            Sputnik.LOGGER.error(I18nUtil.fmt("sputnik.profile.error.loading",
                    "error al cargar el perfil \"%s\"", name), e);
            return false;
        }

        profile.currentProfile = name;
        ConfigManager.INSTANCE.replaceConfig(profile);
        return true;
    }

    public boolean delete(String name) {
        if (!exists(name)) return false;
        if (!fileOf(name).delete()) return false;

        if (name.equals(getCurrent())) ConfigManager.INSTANCE.setCurrentProfile("");
        return true;
    }

    public static boolean isValidName(String name) {
        return name != null
                && !name.isBlank()
                && name.length() <= MAX_NAME_LENGTH
                && name.matches("[a-zA-Z0-9 _-]+");
    }

    private static File fileOf(String name) {
        return new File(DIR, name + EXTENSION);
    }
}
