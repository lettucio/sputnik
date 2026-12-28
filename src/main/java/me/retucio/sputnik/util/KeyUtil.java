package me.retucio.sputnik.util;

import me.retucio.sputnik.mixin.accessors.KeyBindingAccessor;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.input.KeyEvent;
import com.mojang.blaze3d.platform.InputConstants;

import java.awt.*;
import java.awt.im.InputContext;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Locale;

import static me.retucio.sputnik.Sputnik.mc;

// cosas útiles relacionadas con las teclas
public class KeyUtil {

    private static final int MOUSE_BIND_BASE = -1000;
    private static final Set<Integer> PRESSED_MOUSE_BUTTONS = ConcurrentHashMap.newKeySet();

    public static int encodeMouseButton(int button) {
        return MOUSE_BIND_BASE - button;
    }

    public static boolean isMouseBinding(int key) {
        return key < MOUSE_BIND_BASE;
    }

    private static int decodeMouseButton(int key) {
        return MOUSE_BIND_BASE - key;
    }

    public static void setMouseButtonDown(int button, boolean down) {
        if (down) PRESSED_MOUSE_BUTTONS.add(button);
        else PRESSED_MOUSE_BUTTONS.remove(button);
    }

    /** Converts a pre-26.3 GLFW key or mouse button code to the SDL scancode used by 26.3. */
    public static int fromLegacyGlfwKey(int key) {
        if (key >= 65 && key <= 90) return key - 61; // A-Z -> SDL scancodes 4-29
        if (key >= 48 && key <= 57) return key - 18; // 0-9 -> SDL scancodes 30-39
        if (key >= 290 && key <= 301) return key - 232; // F1-F12 -> 58-69
        if (key >= 302 && key <= 313) return key - 198; // F13-F24 -> 104-115
        if (key == 320) return InputConstants.KEY_NUMPAD0;
        if (key >= 321 && key <= 329) return key - 232; // keypad 1-9
        if (key >= 3 && key <= 7) return encodeMouseButton(key + 1); // GLFW mouse 3-7 -> SDL 4-8

        return switch (key) {
            case 0 -> encodeMouseButton(InputConstants.MOUSE_BUTTON_LEFT);
            case 1 -> encodeMouseButton(InputConstants.MOUSE_BUTTON_RIGHT);
            case 2 -> encodeMouseButton(InputConstants.MOUSE_BUTTON_MIDDLE);
            case 32 -> InputConstants.KEY_SPACE;
            case 39 -> InputConstants.KEY_APOSTROPHE;
            case 44 -> InputConstants.KEY_COMMA;
            case 45 -> InputConstants.KEY_MINUS;
            case 46 -> InputConstants.KEY_PERIOD;
            case 47 -> InputConstants.KEY_SLASH;
            case 59 -> InputConstants.KEY_SEMICOLON;
            case 61 -> InputConstants.KEY_EQUALS;
            case 91 -> InputConstants.KEY_LBRACKET;
            case 92 -> InputConstants.KEY_BACKSLASH;
            case 93 -> InputConstants.KEY_RBRACKET;
            case 96 -> InputConstants.KEY_GRAVE;
            case 256 -> InputConstants.KEY_ESCAPE;
            case 257, 335 -> key == 257 ? InputConstants.KEY_RETURN : InputConstants.KEY_NUMPADENTER;
            case 258 -> InputConstants.KEY_TAB;
            case 259 -> InputConstants.KEY_BACKSPACE;
            case 260 -> InputConstants.KEY_INSERT;
            case 261 -> InputConstants.KEY_DELETE;
            case 262 -> InputConstants.KEY_RIGHT;
            case 263 -> InputConstants.KEY_LEFT;
            case 264 -> InputConstants.KEY_DOWN;
            case 265 -> InputConstants.KEY_UP;
            case 266 -> InputConstants.KEY_PAGEUP;
            case 267 -> InputConstants.KEY_PAGEDOWN;
            case 268 -> InputConstants.KEY_HOME;
            case 269 -> InputConstants.KEY_END;
            case 280 -> InputConstants.KEY_CAPSLOCK;
            case 281 -> InputConstants.KEY_SCROLLLOCK;
            case 282 -> InputConstants.KEY_NUMLOCK;
            case 283 -> InputConstants.KEY_PRINTSCREEN;
            case 284 -> InputConstants.KEY_PAUSE;
            case 330 -> 99; // SDL_NUMPAD_DECIMAL
            case 331 -> 84; // SDL_NUMPAD_DIVIDE
            case 332 -> InputConstants.KEY_MULTIPLY;
            case 333 -> 86; // SDL_NUMPAD_SUBTRACT
            case 334 -> InputConstants.KEY_ADD;
            case 336 -> InputConstants.KEY_NUMPADEQUALS;
            case 340 -> InputConstants.KEY_LSHIFT;
            case 341 -> InputConstants.KEY_LCONTROL;
            case 342 -> InputConstants.KEY_LALT;
            case 343 -> InputConstants.KEY_LGUI;
            case 344 -> InputConstants.KEY_RSHIFT;
            case 345 -> InputConstants.KEY_RCONTROL;
            case 346 -> InputConstants.KEY_RALT;
            case -1 -> InputConstants.UNKNOWN.getValue();
            default -> key;
        };
    }

    /** Converts 26.3 SDL mouse button numbers to the 0-based values used by our UI widgets. */
    public static int toLegacyMouseButton(int button) {
        return switch (button) {
            case InputConstants.MOUSE_BUTTON_LEFT -> 0;
            case InputConstants.MOUSE_BUTTON_RIGHT -> 1;
            case InputConstants.MOUSE_BUTTON_MIDDLE -> 2;
            default -> button >= InputConstants.MOUSE_BUTTON_4 && button <= InputConstants.MOUSE_BUTTON_8
                    ? button - 1 : button;
        };
    }


    public static int getKeyAction(int key) {
        return InputConstants.isKeyDown(key) ? InputConstants.PRESS : InputConstants.RELEASE;
    }

    public static boolean isKeyDown(KeyMapping key) {
        return isKeyDown(getKey(key));
    }

    public static boolean isKeyDown(int key) {
        if (isMouseBinding(key)) return PRESSED_MOUSE_BUTTONS.contains(decodeMouseButton(key));
        return InputConstants.isKeyDown(key);
    }

    public static boolean isShiftDown() {
        return isKeyDown(InputConstants.KEY_LSHIFT)
                || isKeyDown(InputConstants.KEY_RSHIFT);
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
                        modifiers,
                        false
                )
        );
    }

    public static String getKeyName(int key) {
        if (key == InputConstants.UNKNOWN.getValue()) return I18nUtil.orElse("sputnik.key.none", "ninguna");
        if (isMouseBinding(key)) {
            int button = decodeMouseButton(key);
            return switch (button) {
                case InputConstants.MOUSE_BUTTON_LEFT -> I18nUtil.orElse("sputnik.key.leftclick", "clic izquierdo");
                case InputConstants.MOUSE_BUTTON_RIGHT -> I18nUtil.orElse("sputnik.key.rightclick", "clic derecho");
                case InputConstants.MOUSE_BUTTON_MIDDLE -> I18nUtil.orElse("sputnik.key.middleclick", "ruedita");
                default -> I18nUtil.orElse("sputnik.key.mousebutton", "botón del ratón " + button, button);
            };
        }

        String name = InputConstants.getKey(new net.minecraft.client.input.KeyEvent(key, 0, 0, false)).getDisplayName().getString();
        if (name != null) return name.toUpperCase();

        // para teclas especiales
        return switch (key) {
            case InputConstants.MOUSE_BUTTON_LEFT -> I18nUtil.orElse("sputnik.key.leftclick", "clic izquierdo");
            case InputConstants.MOUSE_BUTTON_RIGHT -> I18nUtil.orElse("sputnik.key.rightclick", "clic derecho");
            case InputConstants.MOUSE_BUTTON_MIDDLE -> I18nUtil.orElse("sputnik.key.middleclick", "ruedita");
            case InputConstants.KEY_SPACE -> I18nUtil.orElse("sputnik.key.space", "espacio");
            case InputConstants.KEY_LSHIFT -> I18nUtil.orElse("sputnik.key.leftshift", "shift izquierdo");
            case InputConstants.KEY_RSHIFT -> I18nUtil.orElse("sputnik.key.rightshift", "shift derecho");
            case InputConstants.KEY_LCONTROL -> I18nUtil.orElse("sputnik.key.leftctrl", "ctrl izquierdo");
            case InputConstants.KEY_RCONTROL -> I18nUtil.orElse("sputnik.key.rightctrl", "ctrl derecho");
            case InputConstants.KEY_LALT -> I18nUtil.orElse("sputnik.key.leftalt", "alt izquierdo");
            case InputConstants.KEY_RALT -> I18nUtil.orElse("sputnik.key.altgr", "alt gr");
            case InputConstants.KEY_TAB -> I18nUtil.orElse("sputnik.key.tab", "tab");
            case InputConstants.KEY_RETURN -> I18nUtil.orElse("sputnik.key.enter", "enter");
            case InputConstants.KEY_BACKSPACE -> I18nUtil.orElse("sputnik.key.backspace", "borrar");
            case InputConstants.KEY_DELETE -> I18nUtil.orElse("sputnik.key.delete", "suprimir");
            case InputConstants.KEY_UP -> I18nUtil.orElse("sputnik.key.up", "arriba");
            case InputConstants.KEY_DOWN -> I18nUtil.orElse("sputnik.key.down", "abajo");
            case InputConstants.KEY_LEFT -> I18nUtil.orElse("sputnik.key.left", "izquierda");
            case InputConstants.KEY_RIGHT -> I18nUtil.orElse("sputnik.key.right", "derecha");
            case InputConstants.KEY_PAGEUP -> I18nUtil.orElse("sputnik.key.pageup", "pág. arriba");
            case InputConstants.KEY_PAGEDOWN -> I18nUtil.orElse("sputnik.key.pagedown", "pág. abajo");
            case InputConstants.KEY_CAPSLOCK -> I18nUtil.orElse("sputnik.key.capslock", "bloq. mayús.");
            case InputConstants.KEY_INSERT -> I18nUtil.orElse("sputnik.key.insert", "insertar");
            default -> {
                if (key >= InputConstants.KEY_F1 && key <= InputConstants.KEY_F24) {
                    yield "F" + (key - InputConstants.KEY_F1 + 1);  // F1–F25
                } else if (key >= InputConstants.MOUSE_BUTTON_4 && key <= InputConstants.MOUSE_BUTTON_8) {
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
