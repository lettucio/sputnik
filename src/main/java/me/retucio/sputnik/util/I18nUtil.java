package me.retucio.sputnik.util;

import me.retucio.sputnik.Sputnik;
import me.retucio.sputnik.module.Category;
import me.retucio.sputnik.module.Module;
import me.retucio.sputnik.module.ModuleManager;
import me.retucio.sputnik.module.setting.Setting;
import me.retucio.sputnik.module.setting.SettingGroup;
import me.retucio.sputnik.module.setting.settings.EnumSetting;
import me.retucio.sputnik.ui.widgets.panels.settings.ClientSettingsPanel;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.locale.Language;

import java.util.ArrayList;
import java.util.List;

// ayuda para las claves de traducción
public class I18nUtil {

    private static final String PKG = "me.retucio.sputnik.";

    private I18nUtil() {}

    // los nombres internos (nombre de módulo / ajuste) son claves de la config. y no se traducen nunca.
    // la clave de traducción se deriva de ellos, así que no pueden desincronizarse.
    public static String slug(String text) {
        return MiscUtil.removeAccentMarks(text)
                .replace("Ñ", "N")
                .replace("ñ", "n")
                .toLowerCase()
                .replaceAll("[^a-z0-9]", "");
    }

    // este código distingue ajustes con el mismo nombre a base de espacios al final
    // ("color" / "color " / "color  " en trayectoria). slug() se los comería y las claves
    // chocarían, así que el número de espacios se conserva como sufijo
    public static String paddedSlug(String raw) {
        String base = slug(raw);
        int padding = raw.length() - raw.strip().length();
        return padding > 0 ? base + padding : base;
    }

    // devuelve la traducción, o el texto original si la clave no existe o el idioma aún no ha cargado
    // (los módulos se construyen antes de que cargue el idioma, de ahí el fallback)
    public static String orElse(String key, String fallback, Object... args) {
        return Language.getInstance().has(key) ? I18n.get(key, args) : fallback;
    }

    // igual que orElse pero rellenando también los %s del texto de reserva.
    // para lo que se registra durante el arranque (cargar la config., comprobar la versión...):
    // ahí el idioma todavía no está cargado y Component#translatable escupía la clave pelada
    public static String fmt(String key, String fallback, Object... args) {
        if (Language.getInstance().has(key)) return I18n.get(key, args);
        return args.length == 0 ? fallback : String.format(fallback, args);
    }

    // texto que daba el en_us de vanilla para una clave. sólo para leer configs. viejas:
    // las listas guardaban el nombre ya traducido y Language, durante el arranque, es
    // siempre el en_us de vanilla, así que lo guardado eran los nombres en inglés
    public static String vanillaName(String key) {
        return Language.DEFAULT_INSTANCE.getOrDefault(key, key);
    }

    // nombre visible de una constante de enum. los EnumSetting se guardan por índice
    // (ver ConfigManager#applyEnumSetting), así que su toString() es sólo texto y se traduce.
    // la clave se deriva de la clase que la declara, así que dos enums con el mismo nombre
    // simple en módulos distintos no chocan
    public static String enumName(Enum<?> value) {
        return orElse(enumKey(value), value.toString());
    }

    public static String enumKey(Enum<?> value) {
        String path = value.getDeclaringClass().getName();
        if (path.startsWith(PKG)) path = path.substring(PKG.length());
        return "sputnik.enum." + path.replace('$', '.').toLowerCase()
                + "." + value.name().toLowerCase();
    }

    // las claves se derivan de los nombres internos, así que un fallo aquí no peta: se muestra
    // el español y ya. eso lo hace fácil de no notar, de ahí esta comprobación. sólo en dev,
    // y hay que llamarla con el idioma ya cargado (ver Sputnik#onSetScreen)
    public static void verifyKeys() {
        if (!FabricLoader.getInstance().isDevelopmentEnvironment()) return;

        Language lang = Language.getInstance();
        List<String> missing = new ArrayList<>();

        for (Category category : Category.values())
            if (!lang.has("sputnik.category." + slug(category.toString())))
                missing.add("sputnik.category." + slug(category.toString()));

        for (Module module : ModuleManager.INSTANCE.getModules())
            checkModule(module, lang, missing);

        // no está en el ModuleManager, se construye aparte
        checkModule(ClientSettingsPanel.clientSettings, lang, missing);

        if (missing.isEmpty()) {
            Sputnik.LOGGER.info("i18n: todas las claves derivadas existen");
            return;
        }

        Sputnik.LOGGER.warn("i18n: {} clave(s) derivada(s) sin entrada en el lang:", missing.size());
        missing.forEach(key -> Sputnik.LOGGER.warn("  - {}", key));
    }

    private static void checkModule(Module module, Language lang, List<String> missing) {
        for (String suffix : List.of(".name", ".desc"))
            if (!lang.has(module.getTranslationKey() + suffix))
                missing.add(module.getTranslationKey() + suffix);

        for (SettingGroup sg : module.getSgs())
            if (!lang.has(sg.getTranslationKey()))
                missing.add(sg.getTranslationKey());

        for (Setting<?> setting : module.getSettings()) {
            for (String suffix : List.of(".name", ".desc"))
                if (!lang.has(setting.getTranslationKey() + suffix))
                    missing.add(setting.getTranslationKey() + suffix);

            if (setting instanceof EnumSetting<?> enumSetting)
                for (Enum<?> value : enumSetting.getValues())
                    if (!lang.has(enumKey(value)))
                        missing.add(enumKey(value));
        }
    }
}
