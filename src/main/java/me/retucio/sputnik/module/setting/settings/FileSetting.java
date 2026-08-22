package me.retucio.sputnik.module.setting.settings;

import me.retucio.sputnik.module.setting.Setting;
import me.retucio.sputnik.util.ChatUtil;
import me.retucio.sputnik.util.I18nUtil;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;


public class FileSetting extends Setting<String> {

    private File file;

    public FileSetting(String name, String description, String defaultValue) {
        super(name, description, defaultValue);
        file = new File(defaultValue);
    }

    public boolean isDirectory() {
        return file.isDirectory();
    }

    public boolean exists() {
        return file.exists();
    }

    public boolean canWrite() {
        return file.canWrite();
    }

    public File getFile() {
        return file;
    }

    public String getFilename() {
        return file.getName();
    }

    public Path getPath() {
        return Path.of(file.getPath());
    }

    public String getAbsPathStr() {
        return file.getAbsolutePath();
    }

    public String getRelPathStr() {
        return file.getPath();
    }

    @Override
    public void setValue(String value) {
        super.setValue(value);
        file = new File(value);
        if (!exists()) {
            ChatUtil.error(I18nUtil.fmt(
                    "sputnik.filesetting.doesnotexist",
                    "el archivo \"%s\" no existe!".formatted(value),
                    value
            ));
        }

        if (!canWrite()) {
            if (!exists()) {
                ChatUtil.warn(I18nUtil.fmt(
                        "sputnik.filesetting.cannotwrite",
                        "no se puede escribir a \"%s\"!".formatted(value),
                        value
                ));
            }
        }
    }
}
