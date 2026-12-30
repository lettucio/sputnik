package me.retucio.sputnik;

import com.github.retucio.neutrino.EventBus;
import com.github.retucio.neutrino.EventListener;
import com.mojang.blaze3d.platform.InputConstants;
import me.retucio.sputnik.cape.CapeManager;
import me.retucio.sputnik.command.CommandManager;
import me.retucio.sputnik.command.commands.BindCommand;

import me.retucio.sputnik.config.ConfigManager;
import me.retucio.sputnik.config.ProfileManager;
import me.retucio.sputnik.macro.MacroManager;

import me.retucio.sputnik.event.ShutdownEvent;
import me.retucio.sputnik.event.interact.OpenScreenEvent;
import me.retucio.sputnik.event.sputnik.*;

import me.retucio.sputnik.friend.FriendManager;
import me.retucio.sputnik.module.Module;
import me.retucio.sputnik.module.ModuleManager;
import me.retucio.sputnik.module.modules.client.Hud;

import me.retucio.sputnik.ui.hud.HudEditor;
import me.retucio.sputnik.ui.hud.HudRenderer;
import me.retucio.sputnik.ui.screen.ClickGui;
import me.retucio.sputnik.ui.hud.HudEditorScreen;
import me.retucio.sputnik.ui.screen.UpdateScreen;
import me.retucio.sputnik.ui.widgets.buttons.settings.BindButton;
import me.retucio.sputnik.ui.widgets.buttons.SettingButton;
import me.retucio.sputnik.ui.widgets.buttons.settings.FileButton;
import me.retucio.sputnik.ui.widgets.buttons.settings.TextButton;
import me.retucio.sputnik.ui.widgets.panels.settings.ClientSettingsPanel;
import me.retucio.sputnik.ui.widgets.panels.SettingsPanel;
import me.retucio.sputnik.ui.widgets.Button;

import me.retucio.sputnik.util.*;
import me.retucio.sputnik.util.KeyUtil;
import me.retucio.sputnik.util.misc.BlockIterator;
import me.retucio.sputnik.util.misc.VersionChecker;
import me.retucio.sputnik.util.render.DrawUtil;
import me.retucio.sputnik.util.render.RenderUtil;

import me.retucio.sputnik.util.render.Textures;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractCommandBlockEditScreen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.network.chat.Component;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;


public class Sputnik implements ClientModInitializer {

    public static final Sputnik INSTANCE = new Sputnik();

    // cosas del mod
    public static final EventBus EVENT_BUS = new EventBus();
    public static final Logger LOGGER = LogManager.getLogger(Sputnik.class);
    public static final long LAUNCH_TIME = System.currentTimeMillis();
    public static Minecraft mc;

    // id y versión
    public static final String MOD_ID = "sputnik";
    public static final String MOD_VERSION = FabricLoader.getInstance()
            .getModContainer(MOD_ID)
                .orElseThrow()
                .getMetadata()
                .getVersion()
                .getFriendlyString();

    private Screen prevScreen;
    public static boolean settingsApplied = false;

    static {
        // puta vida
        System.setProperty("java.awt.headless", "false");
    }

    @Override
    public void onInitializeClient() {
        mc = Minecraft.getInstance();

        ConfigManager.INSTANCE = new ConfigManager();
        ConfigManager.INSTANCE.load();

        VersionChecker.INSTANCE.check();

        EVENT_BUS.subscribe(this);

        EVENT_BUS.subscribe(ChatUtil.class);
        EVENT_BUS.subscribe(DrawUtil.class);
        EVENT_BUS.subscribe(EntityUtil.class);
        EVENT_BUS.subscribe(InventoryUtil.class);
        EVENT_BUS.subscribe(MiscUtil.class);
        EVENT_BUS.subscribe(NetworkUtil.class);
        EVENT_BUS.subscribe(RenderUtil.class);
        EVENT_BUS.subscribe(RotationUtil.class);

        EVENT_BUS.subscribe(BlockIterator.class);

        Lists.init();

        HudRenderer.INSTANCE = new HudRenderer();
        HudEditor.INSTANCE = new HudEditor();

        MacroManager.INSTANCE = new MacroManager();
        ProfileManager.INSTANCE = new ProfileManager();

        CapeManager.INSTANCE = new CapeManager();
        EVENT_BUS.post(new LoadCapeManagerEvent());

        ModuleManager.INSTANCE = new    ModuleManager();
        EVENT_BUS.post(new LoadModuleManagerEvent());

        CommandManager.INSTANCE = new CommandManager();
        EVENT_BUS.post(new LoadCommandManagerEvent());

        FriendManager.INSTANCE = new FriendManager();
        EVENT_BUS.post(new LoadFriendManagerEvent());

        mc.execute(() -> {
            Textures.init();

            ClickGui.INSTANCE = new ClickGui();
            HudEditorScreen.INSTANCE = new HudEditorScreen();
            EVENT_BUS.post(new LoadClickGuiEvent());

            HudRenderer.INSTANCE.init();
        });

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            EVENT_BUS.post(new ShutdownEvent());
        }));
    }

    // se ejecuta cada tick, es decir, 20 veces por segundo
    public void onTick() {
        if (!settingsApplied && !ConfigManager.INSTANCE.hasLoaded()) {
            settingsApplied = ConfigManager.INSTANCE.applyConfig();
        }

        ModuleManager.INSTANCE.getEnabledModules().forEach(Module::onTick);
        mc.getWindow().setTitle(ClientSettingsPanel.clientSettings.windowTitle.getValue());

        ConfigManager.INSTANCE.tickAutosave();
    }


    // se ejecuta cada vez que se presiona una tecla
    public void onInput(int key, int action) {
        // En SDL el valor 0 es UNKNOWN (y los botones del ratón empiezan en 1).
        if (key == InputConstants.UNKNOWN.getValue() || key == -1) return;
        // prevenir interrumpir combos de F3
        if (key == InputConstants.KEY_F3) return;

        boolean anyFocused = isAnySettingButtonFocused() || (ClickGui.INSTANCE != null && ClickGui.INSTANCE.isCapturingInput());
        if (ClickGui.INSTANCE != null) ClickGui.INSTANCE.setAnyFocused(anyFocused);

        // Las KeySetting y los campos de texto reciben el mismo código SDL scancode que
        // guardan sus valores; procesarlos antes evita que el bind capturado dispare un módulo.
        if (anyFocused) handleSettingButtonsKey(key, action);

        if (action != InputConstants.RELEASE) {
            if (BindCommand.onKeyPress(key)) return;
            if (action == InputConstants.PRESS && MacroManager.INSTANCE.onKeyPress(key)) return;
            if (action == InputConstants.PRESS) {
                handleModuleToggle(key, anyFocused);
                handleClickGuiKey(key, anyFocused);
                handleHudEditorKey(key, anyFocused);
            }
        } else if (!anyFocused) {
            handleModuleRelease(key);
        }
    }

    public boolean onMouseInput(int button, int action) {
        KeyUtil.setMouseButtonDown(button, action == InputConstants.PRESS);

        boolean captured = false;
        for (Button settingButton : ClickGui.INSTANCE.getClientSettingsPanel().getButtons()) {
            if (settingButton instanceof BindButton bindButton && bindButton.isFocused()) {
                bindButton.onMouse(button, action);
                captured = true;
            }
        }
        for (SettingsPanel panel : ClickGui.INSTANCE.getSettingsPanels()) {
            for (Button settingButton : panel.getButtons()) {
                if (settingButton instanceof BindButton bindButton && bindButton.isFocused()) {
                    bindButton.onMouse(button, action);
                    captured = true;
                }
            }
        }

        if (captured) return true;
        onInput(KeyUtil.encodeMouseButton(button), action);
        return false;
    }

    // verifica si algún botón de ajustes está escuchando
    private boolean isAnySettingButtonFocused() {
        if (ClickGui.INSTANCE == null) return false;
        for (Button button : ClickGui.INSTANCE.getClientSettingsPanel().getButtons())
            if ((button instanceof BindButton bindButton && bindButton.isFocused())
                    || (button instanceof TextButton textButton && textButton.isFocused())
                    || (button instanceof FileButton fileButton && fileButton.isFocused())) {
                return true;
            }
        for (SettingsPanel sf : ClickGui.INSTANCE.getSettingsPanels())
            for (Button sb : sf.getButtons())
                if ((sb instanceof BindButton b && b.isFocused())
                        || (sb instanceof TextButton t && t.isFocused())
                        || (sb instanceof FileButton f && f.isFocused())
                ) {
                    return true;
                }
        return false;
    }

    // se ocupa de la lógica de encendido y apagado de los módulos
    private void handleModuleToggle(int key, boolean anyFocused) {
        if (mc.gui.screen() != null && mc.gui.screen() != ClickGui.INSTANCE) return;

        for (Module module : ModuleManager.INSTANCE.getModules()) {
            // evitar interrumpir combinaciones de teclas del F3
            if (key != module.getKey() || anyFocused || KeyUtil.isKeyDown(InputConstants.KEY_F3)) continue;

            if (module.shouldToggleOnBindRelease() && !module.isEnabled())
                module.setEnabled(true);
            else if (!module.shouldToggleOnBindRelease())
                module.toggle();
        }
    }

    // se ocupa de hacer los botones de ajustes que lo necesiten escuchar teclas
    private void handleSettingButtonsKey(int key, int action) {
        ClickGui.INSTANCE.getClientSettingsPanel().onKey(key, action);
        for (SettingsPanel sf : ClickGui.INSTANCE.getSettingsPanels()) {
            for (SettingButton<?> sb : sf.getButtons()) {
                if (sb instanceof BindButton bb) bb.onKey(key, action);
                if (sb instanceof FileButton fb) fb.onKey(key, action);
                if (sb instanceof TextButton tb) tb.onKey(key, action);
            }
        }
    }

    // maneja la lógica de apertura de la interfaz
    private void handleClickGuiKey(int key, boolean anyFocused) {
        if (key != ClientSettingsPanel.clientSettings.getKey() || anyFocused || isOnTypingScreen())
            return;

        if (mc.gui.screen() != ClickGui.INSTANCE) {
            prevScreen = mc.gui.screen();
            mc.gui.setScreen(ClickGui.INSTANCE);
        } else {
            ClickGui.INSTANCE.onClose();
            mc.gui.setScreen(prevScreen);
        }
    }

    // manejar la lógica de apertura del editor de elementos del hud, con la misma lógica que handleClickGuiKey()
    private void handleHudEditorKey(int key, boolean anyFocused) {
        Hud hud = ModuleManager.INSTANCE.getModuleByClass(Hud.class);
        if (key != hud.editorKey.getValue() || anyFocused || isOnTypingScreen()) return;

        if (mc.gui.screen() != HudEditorScreen.INSTANCE) {
            if (!hud.isEnabled()) {
                ChatUtil.warn(Component.translatable("sputnik.hud.disabled"));
                return;
            }
            prevScreen = mc.gui.screen();
            mc.gui.setScreen(HudEditorScreen.INSTANCE);
        } else {
            HudEditorScreen.INSTANCE.onClose();
            mc.gui.setScreen(prevScreen);
        }
    }

    // se ocupa de apagar los módulos que tengan configurado hacerlo tras soltar su tecla
    private void handleModuleRelease(int key) {
        if (mc.gui.screen() != null && mc.gui.screen() != ClickGui.INSTANCE) return;

        for (Module module : ModuleManager.INSTANCE.getEnabledModules())
            if (module.shouldToggleOnBindRelease() && key == module.getKey())
                module.setEnabled(false);
    }

    private boolean isOnTypingScreen() {
                return mc.gui.screen() instanceof ChatScreen
                || mc.gui.screen() instanceof AnvilScreen
                || mc.gui.screen() instanceof AbstractSignEditScreen
                || mc.gui.screen() instanceof AbstractCommandBlockEditScreen;
    }

    private boolean keysVerified = false;

    @EventListener
    // notificar al usuario de que hay una actualización disponible, si la hay
    public void onSetScreen(OpenScreenEvent event) {
        if (event.getScreen() instanceof TitleScreen) {
            // aquí el idioma ya está cargado, que en onInitializeClient todavía no
            if (!keysVerified) {
                keysVerified = true;
                I18nUtil.verifyKeys();
            }

            if (VersionChecker.INSTANCE.shouldShowScreen) {
                event.cancel();
                VersionChecker.INSTANCE.shouldShowScreen = false;
                mc.execute(() -> mc.gui.setScreen(new UpdateScreen()));
            }
        }
    }

    @EventListener
    public void onStop(ShutdownEvent event) {
        ConfigManager.INSTANCE.saveOnShutdown();
    }

    public static String getVersionName() {
        return MOD_ID + "_v" + MOD_VERSION + "_" + SharedConstants.getCurrentVersion().name();
    }
}
