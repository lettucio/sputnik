package me.retucio.sputnik.module;

import com.github.retucio.neutrino.EventListener;
import me.retucio.sputnik.Sputnik;
import me.retucio.sputnik.module.modules.client.DiscordRpc;
import me.retucio.sputnik.module.modules.client.Friends;
import me.retucio.sputnik.module.modules.client.Hud;
import me.retucio.sputnik.module.modules.camera.*;
import me.retucio.sputnik.module.modules.client.Notifications;
import me.retucio.sputnik.module.modules.combat.*;
import me.retucio.sputnik.module.modules.inventory.*;
import me.retucio.sputnik.module.modules.misc.*;
import me.retucio.sputnik.module.modules.movement.*;
import me.retucio.sputnik.module.modules.network.*;
import me.retucio.sputnik.module.modules.network.PacketLogger;
import me.retucio.sputnik.module.modules.player.*;
import me.retucio.sputnik.module.modules.render.*;
import me.retucio.sputnik.module.modules.render.CritsPlus;
import me.retucio.sputnik.module.modules.world.*;
import me.retucio.sputnik.util.MiscUtil;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;


// donde se registran los módulos, y los "listeners" de eventos en cada módulo que lo necesite
public class ModuleManager {

    public static ModuleManager INSTANCE;

    private final List<Module> modules = new ArrayList<>();

    public ModuleManager() {
        addModules();
    }

    private void addModules() {
        // añadir los módulos
        addCamera();
        addClient();
        addCombat();
        addInventory();
        addMisc();
        addMovement();
        addNetwork();
        addPlayer();
        addRender();
        addWorld();

        modules.sort(Comparator.comparing(module -> MiscUtil.removeAccentMarks(module.getDisplayName().toLowerCase())));

        // registrar los "listeners" necesarios
        for (Module module : getEnabledModules()) {
            for (Method method : module.getClass().getDeclaredMethods()) {
                if (method.isAnnotationPresent(EventListener.class)) {
                    Sputnik.EVENT_BUS.subscribe(module);
                    break;
                }
            }
        }
    }

    private void add(Module module) {
        modules.add(module);
    }



    private void addCamera() {
        add(new Autism());
        add(new CrosshairPlus());
        add(new Freecam());
        add(new Freelook());
        add(new Fullbright());
        add(new PerspectivePlus());
        add(new Rotations());
        add(new Zoom());
    }

    private void addClient() {
        add(new DiscordRpc());
        add(new Friends());
        add(new Hud());
        add(new Notifications());
    }

    private void addCombat() {
        add(new AttributeSwapper());
        add(new ChestplateSwitch());
        add(new CrystalAura());
        add(new HoldAttack());
        add(new KillAura());
        add(new MaceKill());
        add(new ProjectileTrajectories());
        add(new SpearKill());
    }

    private void addMisc() {
        add(new AntiInvis());
        add(new AnvilFont());
        add(new BookBot());
        add(new BossbarStack());
        add(new ChatPlus());
        add(new FakePlayer());
        add(new ScreenshotPlus());
        add(new UnfocusedCpu());
    }

    private void addInventory() {
        add(new BundleDupe());
        add(new Burglar());
        add(new CreativeInventoryHotbarKeybinds());
        add(new InventoryPlus());
        add(new Offhand());
        add(new PortalGui());
        add(new Replenish());
        add(new ShulkerPeek());
        add(new UiMove());
        add(new XCarry());
    }

    private void addMovement() {
        add(new BoatFly());
        add(new Dolphin());
        add(new ElytraBounce());
        add(new ElytraFly());
        add(new FastStairs());
        add(new Headhitters());
        add(new HitboxDesync());
        add(new InfiniteElytra());
        add(new ItemMagnet());
        add(new Jesus());
        add(new Parkour());
        add(new ReverseStep());
        add(new SafeWalk());
        add(new Scaffold());
        add(new Slippy());
        add(new Step());
        add(new TridentBoost());
        add(new Velocity());
    }

    private void addNetwork() {
        add(new BungeecordSpoofer());
        add(new LogoutSpots());
        add(new PacketCanceller());
        add(new PacketDelay());
        add(new PacketLogger());
        add(new PacketMine());
        add(new Reconnect());
        add(new RPackBypass());
    }

    private void addPlayer() {
        add(new AirPlace());
        add(new AntiHunger());
        add(new AutoEat());
        add(new AutoFish());
        add(new Capes());
        add(new FastUse());
        add(new HandView());
        add(new KeyPearl());
        add(new NoFall());
    }

    private void addRender() {
        add(new BlockEsp());
        add(new BlockOutline());
        add(new Breadcrumbs());
        add(new BreakingProgress());
        add(new Confetti());
        add(new CritsPlus());
        add(new DamageOverlay());
        add(new EntityEsp());
        add(new Fonts());
        add(new GlintPlus());
        add(new Hitboxes());
        add(new ItemPhysics());
        add(new Lsd());
        add(new Nametags());
        add(new NoRender());
        add(new Particles());
        add(new Stylish());
        add(new Tracers());
    }

    private void addWorld() {
        add(new AutoMine());
        add(new AutoSign());
        add(new AutoTool());
        add(new BlockInfo());
        add(new ColoredSigns());
        add(new LightOverlay());
        add(new NoMiningInterruptions());
        add(new Racist());
        add(new StrongholdTriangulator());
        add(new TimeChanger());
        add(new Timer());
    }


    // para obtener módulos más fácilmente (por nombre, clase, o la lista completa)
    public List<Module> getModules() {
        return modules;
    }

    public List<Module> getEnabledModules() {
        List<Module> enabledModules = new ArrayList<>();
        for (Module module : modules)
            if (module.isEnabled()) enabledModules.add(module);

        return enabledModules;
    }

    // busca por nombre interno, tal cual se guarda en la config. antes quitaba las tildes al
    // nombre del módulo pero no al argumento, así que "cámara libre" no encontraba nada
    public Module getModuleByName(String name) {
        for (Module module : modules) {
            if (module.getName().equalsIgnoreCase(name)) {
                return module;
            }
        }
        return null;
    }

    // busca por nombre visible: lo que el usuario teclea en los comandos, sin tildes y con "_"
    public Module getModuleByDisplayName(String name) {
        String target = MiscUtil.removeAccentMarks(name).replace("_", " ");
        for (Module module : modules) {
            if (MiscUtil.removeAccentMarks(module.getDisplayName()).equalsIgnoreCase(target)) {
                return module;
            }
        }
        return null;
    }

    public <T extends Module> T getModuleByClass(Class<T> clazz) {
        for (Module module : modules) {
            if (clazz.isInstance(module)) {
                return clazz.cast(module);
            }
        }
        return null;
    }
}