package me.retucio.sputnik.util;

import me.retucio.sputnik.mixin.accessors.KeyBindingAccessor;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

import java.awt.*;
import java.awt.im.InputContext;
import java.util.Locale;

import static me.retucio.sputnik.Sputnik.mc;

// cosas útiles relacionadas con las teclas
public class KeyUtil {

    public static int getKeyAction(int key) {
        return GLFW.glfwGetKey(mc.getWindow().handle(), key);
    }

    public static boolean isKeyDown(KeyMapping key) {
        return isKeyDown(getKey(key));
    }

    public static boolean isKeyDown(int key) {
        return GLFW.glfwGetKey(
                mc.getWindow().handle(),
                key) != GLFW.GLFW_RELEASE;
    }

    public static boolean isShiftDown() {
        return isKeyDown(GLFW.GLFW_KEY_LEFT_SHIFT)
                || isKeyDown(GLFW.GLFW_KEY_RIGHT_SHIFT);
    }

    public static int getKey(KeyMapping kb) {
        return ((KeyBindingAccessor) kb).getKey().getValue();
    }

    public static boolean isCapsLockOn() throws HeadlessException {
        return Toolkit.getDefaultToolkit().getLockingKeyState(java.awt.event.KeyEvent.VK_CAPS_LOCK);
    }

    public static void pressKey(int key, int action) {
        pressKey(key, action, 0, 0);
    }

    public static void pressKey(int key, int action, int scancode, int modifiers) {
        mc.keyboardHandler.keyPress(
                mc.getWindow().handle(),
                action,
                new KeyEvent(
                        key,
                        scancode,
                        modifiers
                )
        );
    }

    public static String getKeyName(int key) {
        if (key == GLFW.GLFW_KEY_UNKNOWN) return I18nUtil.orElse("sputnik.key.none", "ninguna");

        String name = GLFW.glfwGetKeyName(key, 0);
        if (name != null) return name.toUpperCase();

        // para teclas especiales
        return switch (key) {
            case GLFW.GLFW_MOUSE_BUTTON_1 -> I18nUtil.orElse("sputnik.key.leftclick", "clic izquierdo");
            case GLFW.GLFW_MOUSE_BUTTON_2 -> I18nUtil.orElse("sputnik.key.rightclick", "clic derecho");
            case GLFW.GLFW_MOUSE_BUTTON_3 -> I18nUtil.orElse("sputnik.key.middleclick", "ruedita");
            case GLFW.GLFW_KEY_SPACE -> I18nUtil.orElse("sputnik.key.space", "espacio");
            case GLFW.GLFW_KEY_LEFT_SHIFT -> I18nUtil.orElse("sputnik.key.leftshift", "shift izquierdo");
            case GLFW.GLFW_KEY_RIGHT_SHIFT -> I18nUtil.orElse("sputnik.key.rightshift", "shift derecho");
            case GLFW.GLFW_KEY_LEFT_CONTROL -> I18nUtil.orElse("sputnik.key.leftctrl", "ctrl izquierdo");
            case GLFW.GLFW_KEY_RIGHT_CONTROL -> I18nUtil.orElse("sputnik.key.rightctrl", "ctrl derecho");
            case GLFW.GLFW_KEY_LEFT_ALT -> I18nUtil.orElse("sputnik.key.leftalt", "alt izquierdo");
            case GLFW.GLFW_KEY_RIGHT_ALT -> I18nUtil.orElse("sputnik.key.altgr", "alt gr");
            case GLFW.GLFW_KEY_TAB -> I18nUtil.orElse("sputnik.key.tab", "tab");
            case GLFW.GLFW_KEY_ENTER -> I18nUtil.orElse("sputnik.key.enter", "enter");
            case GLFW.GLFW_KEY_BACKSPACE -> I18nUtil.orElse("sputnik.key.backspace", "borrar");
            case GLFW.GLFW_KEY_DELETE -> I18nUtil.orElse("sputnik.key.delete", "suprimir");
            case GLFW.GLFW_KEY_UP -> I18nUtil.orElse("sputnik.key.up", "arriba");
            case GLFW.GLFW_KEY_DOWN -> I18nUtil.orElse("sputnik.key.down", "abajo");
            case GLFW.GLFW_KEY_LEFT -> I18nUtil.orElse("sputnik.key.left", "izquierda");
            case GLFW.GLFW_KEY_RIGHT -> I18nUtil.orElse("sputnik.key.right", "derecha");
            case GLFW.GLFW_KEY_PAGE_UP -> I18nUtil.orElse("sputnik.key.pageup", "pág. arriba");
            case GLFW.GLFW_KEY_PAGE_DOWN -> I18nUtil.orElse("sputnik.key.pagedown", "pág. abajo");
            case GLFW.GLFW_KEY_CAPS_LOCK -> I18nUtil.orElse("sputnik.key.capslock", "bloq. mayús.");
            case GLFW.GLFW_KEY_INSERT -> I18nUtil.orElse("sputnik.key.insert", "insertar");
            default -> {
                if (key >= GLFW.GLFW_KEY_F1 && key <= GLFW.GLFW_KEY_F25) {
                    yield "F" + (key - GLFW.GLFW_KEY_F1 + 1);  // F1–F25
                } else if (key >= GLFW.GLFW_MOUSE_BUTTON_4 && key <= GLFW.GLFW_MOUSE_BUTTON_8) {
                    // botones del ratón
                    yield I18nUtil.orElse("sputnik.key.mousebutton",
                            "botón del ratón " + (key + 1), key + 1);
                }

                // fallback
                yield I18nUtil.orElse("sputnik.key.unknown", "tecla " + key, key);
            }
        };
    }


    public static String shiftKey(String c) {
        return shiftKey(c, getLayout());
    }

    public static String shiftKey(String c, KeyboardLayout layout) {
        String uppercase = isCapsLockOn() ? c.toLowerCase() : c.toUpperCase();

        switch (layout) {
            case EN_US -> {
                return switch (c) {
                    case "`" -> "~";
                    case "1" -> "!";
                    case "2" -> "@";
                    case "3" -> "#";
                    case "4" -> "$";
                    case "5" -> "%";
                    case "6" -> "^";
                    case "7" -> "&";
                    case "8" -> "*";
                    case "9" -> "(";
                    case "0" -> ")";
                    case "-" -> "_";
                    case "=" -> "+";
                    case "[" -> "{";
                    case "]" -> "}";
                    case "\\" -> "|";
                    case ";" -> ":";
                    case "'" -> "\"";
                    case "," -> "<";
                    case "." -> ">";
                    case "/" -> "?";
                    default -> uppercase;
                };
            }

            case ES_ES -> {
                return switch (c) {
                    case "º" -> "ª";
                    case "1" -> "!";
                    case "2" -> "\"";
                    case "3" -> "·";
                    case "4" -> "$";
                    case "5" -> "%";
                    case "6" -> "&";
                    case "7" -> "/";
                    case "8" -> "(";
                    case "9" -> ")";
                    case "0" -> "=";
                    case "'" -> "?";
                    case "¡" -> "¿";
                    case "`" -> "^";
                    case "+" -> "*";
                    case "´" -> "¨";
                    case "," -> ";";
                    case "." -> ":";
                    case "-" -> "_";
                    case "<" -> ">";
                    default -> uppercase;
                };
            }
        }

        return uppercase;
    }



    public static KeyboardLayout getLayout() {
        Locale locale = InputContext.getInstance().getLocale();
        if (locale == null) locale = Locale.getDefault();

        String country = locale.getCountry();
        String lang = locale.getLanguage();

        if (country.equals("US") && lang.equals("en")) {
            return KeyboardLayout.EN_US;
        } else if (country.equals("ES") && lang.equals("es")) {
            return KeyboardLayout.ES_ES;
        }

        // fallback
        return KeyboardLayout.EN_US;
    }

    public enum KeyboardLayout {
        EN_US,
        ES_ES;
    }
}
