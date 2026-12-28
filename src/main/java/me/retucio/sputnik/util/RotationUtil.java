package me.retucio.sputnik.util;

import com.github.retucio.neutrino.Event;
import com.github.retucio.neutrino.EventListener;
import com.github.retucio.neutrino.EventPriority;
import me.retucio.sputnik.event.TickEvent;
import me.retucio.sputnik.event.network.DisconnectEvent;
import me.retucio.sputnik.event.network.JoinWorldEvent;
import me.retucio.sputnik.event.network.PacketEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.GameProtocols;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.status.StatusProtocols;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import static me.retucio.sputnik.Sputnik.mc;


/**
 * arbitra las rotaciones entre módulos.
 * <p>
 * en vez de que cada módulo escriba directamente en {@code player.setYRot()} y se peleen entre ellos,
 * cada uno pide una rotación con una prioridad y aquí se decide cuál gana el tick.
 *
 * @author retucio
 */

public class RotationUtil {

    // prioridades sugeridas: gana la más alta del tick
    public static final int LOWEST = EventPriority.LOWEST;
    public static final int LOW = EventPriority.LOW;
    public static final int NORMAL = EventPriority.DEFAULT;
    public static final int HIGH = EventPriority.HIGH;
    public static final int HIGHEST = EventPriority.HIGHEST;

    // tolerancia por defecto de hasReached(), en grados
    private static final float DEFAULT_TOLERANCE = 1f;


    /**
     * CLIENT: mueve la cámara de verdad, el servidor recibe la rotación como cualquier otra
     * <p>
     * SILENT: la cámara no se mueve, solo se reescribe la rotación de los paquetes de movimiento
     */
    public enum Mode {
        CLIENT,
        SILENT
    }


    // ajustes globales, pensados para engancharlos a un módulo / a los ajustes del cliente

    // grados máximos por tick, >= 180 es instantáneo
    public static float speed = 180f;

    // redondear los pasos a la precisión real del ratón
    public static boolean gcdFix = true;

    // ticks máximos para devolver la rotación del servidor a la real al soltar una rotación silenciosa
    public static int restoreTicks = 3;


    // estado

    // rotación que ve el servidor
    private static float yaw, pitch;
    private static float prevYaw, prevPitch;

    // mejor petición recibida desde el último tick
    private static Request pending;
    // petición que se está aplicando
    private static Request active;

    // ticks que le quedan a la petición activa sin que nadie vuelva a pedirla
    private static int hold;

    // devolviendo la rotación del servidor a la del jugador
    private static boolean restoring;
    private static int restoreLeft;

    // este tick mandamos nosotros la rotación del servidor
    private static boolean controlled;
    // ya ha salido un paquete de movimiento este tick
    private static boolean sent;

    // lo que ejecutar cuando el servidor ya haya recibido la rotación de la petición activa
    private static Runnable callback;


    private record Request(int priority, float yaw, float pitch, int holdTicks, Mode mode, Runnable callback) {}


    // peticiones

    // pide una rotación para este tick
    public static void request(int priority, float yaw, float pitch) {
        request(priority, yaw, pitch, 0, Mode.SILENT, null);
    }

    public static void request(int priority, float yaw, float pitch, Mode mode) {
        request(priority, yaw, pitch, 0, mode, null);
    }

    public static void request(int priority, float yaw, float pitch, Runnable callback) {
        request(priority, yaw, pitch, 0, Mode.SILENT, callback);
    }

    public static void request(int priority, float yaw, float pitch, int holdTicks, Mode mode) {
        request(priority, yaw, pitch, holdTicks, mode, null);
    }

    /**
     * @param priority  gana la petición más alta del tick, en empate gana la primera
     * @param holdTicks ticks que se mantiene la rotación tras la última petición
     * @param callback  se ejecuta al final del tick en el que el servidor ya ha recibido la rotación,
     *                  que es donde hay que interactuar para que el servidor nos vea mirando bien
     */
    public static void request(int priority, float yaw, float pitch, int holdTicks, Mode mode, Runnable callback) {
        if (mc.player == null) return;
        if (pending != null && pending.priority() >= priority) return;

        pending = new Request(priority, yaw, Float.isNaN(pitch) ? pitch : Math.clamp(pitch, -90f, 90f), holdTicks, mode, callback);
    }

    // pide solo un eje, dejando el otro como esté
    public static void requestYaw(int priority, float yaw, Mode mode) {
        request(priority, yaw, Float.NaN, 0, mode, null);
    }

    public static void requestPitch(int priority, float pitch, Mode mode) {
        request(priority, Float.NaN, pitch, 0, mode, null);
    }

    public static void lookAt(int priority, Vec3 pos) {
        lookAt(priority, pos, 0, Mode.SILENT, null);
    }

    public static void lookAt(int priority, Vec3 pos, Mode mode) {
        lookAt(priority, pos, 0, mode, null);
    }

    public static void lookAt(int priority, Vec3 pos, Runnable callback) {
        lookAt(priority, pos, 0, Mode.SILENT, callback);
    }

    public static void lookAt(int priority, Vec3 pos, int holdTicks, Mode mode) {
        lookAt(priority, pos, holdTicks, mode, null);
    }

    public static void lookAt(int priority, Vec3 pos, int holdTicks, Mode mode, Runnable callback) {
        if (mc.player == null) return;

        float[] rotations = getRotations(pos);
        request(priority, rotations[0], rotations[1], holdTicks, mode, callback);
    }

    public static void lookAt(int priority, BlockPos pos) {
        lookAt(priority, Vec3.atCenterOf(pos), 0, Mode.SILENT, null);
    }

    public static void lookAt(int priority, BlockPos pos, Runnable callback) {
        lookAt(priority, Vec3.atCenterOf(pos), 0, Mode.SILENT, callback);
    }

    public static void lookAt(int priority, BlockPos pos, int holdTicks, Mode mode) {
        lookAt(priority, Vec3.atCenterOf(pos), holdTicks, mode, null);
    }

    public static void lookAt(int priority, Entity entity, EntityUtil.Target target) {
        lookAt(priority, entity, target, 0, Mode.SILENT, null);
    }

    public static void lookAt(int priority, Entity entity, EntityUtil.Target target, Runnable callback) {
        lookAt(priority, entity, target, 0, Mode.SILENT, callback);
    }

    public static void lookAt(int priority, Entity entity, EntityUtil.Target target, int holdTicks, Mode mode) {
        lookAt(priority, getTargetPos(entity, target), holdTicks, mode, null);
    }

    public static void lookAt(int priority, Entity entity, EntityUtil.Target target, int holdTicks, Mode mode, Runnable callback) {
        lookAt(priority, getTargetPos(entity, target), holdTicks, mode, callback);
    }

    // suelta la rotación activa sin esperar a que caduque
    public static void release() {
        pending = null;
        if (active != null && active.mode() == Mode.SILENT) startRestoring();
        active = null;
        callback = null;
        hold = 0;
    }


    // estado

    // rotación que ve el servidor: la falsa si hay una activa, si no la del jugador
    public static float getYaw() {
        return isOverriding() ? yaw : (mc.player == null ? 0f : mc.player.getYRot());
    }

    public static float getPitch() {
        return isOverriding() ? pitch : (mc.player == null ? 0f : mc.player.getXRot());
    }

    // interpoladas, para renderizar
    public static float getYaw(float tickDelta) {
        return isOverriding() ? Mth.rotLerp(tickDelta, prevYaw, yaw) : getYaw();
    }

    public static float getPitch(float tickDelta) {
        return isOverriding() ? Mth.lerp(tickDelta, prevPitch, pitch) : getPitch();
    }

    // hay una petición aplicándose
    public static boolean isRotating() {
        return active != null;
    }

    // la rotación del servidor no es la del jugador
    public static boolean isOverriding() {
        return controlled;
    }

    public static Mode getMode() {
        return active == null ? null : active.mode();
    }

    // prioridad de la petición activa, para que un módulo sepa si le han ganado
    public static int getPriority() {
        return active == null ? Integer.MIN_VALUE : active.priority();
    }

    // verdadero si nadie con más prioridad está rotando, es decir, si la petición sería aceptada
    public static boolean canRotate(int priority) {
        return active == null || active.priority() <= priority;
    }

    // la rotación del servidor ya ha llegado a la que se pidió
    public static boolean hasReached() {
        return hasReached(DEFAULT_TOLERANCE);
    }

    public static boolean hasReached(float tolerance) {
        if (active == null) return false;
        return (Float.isNaN(active.yaw()) || Math.abs(Mth.degreesDifference(yaw, active.yaw())) <= tolerance)
                && (Float.isNaN(active.pitch()) || Math.abs(active.pitch() - pitch) <= tolerance);
    }

    // el servidor nos ve mirando a pos
    public static boolean isAimingAt(Vec3 pos, float tolerance) {
        float[] rotations = getRotations(pos);
        return Math.abs(Mth.degreesDifference(getYaw(), rotations[0])) <= tolerance
                && Math.abs(rotations[1] - getPitch()) <= tolerance;
    }


    // helpers

    // rotación necesaria para mirar de from a to, en {yaw, pitch}
    public static float[] getRotations(Vec3 from, Vec3 to) {
        double diffX = to.x() - from.x();
        double diffY = to.y() - from.y();
        double diffZ = to.z() - from.z();

        double diffXZ = Math.sqrt(diffX * diffX + diffZ * diffZ);

        return new float[] {
                (float) (Math.toDegrees(Math.atan2(diffZ, diffX)) - 90d),
                Math.clamp((float) -Math.toDegrees(Math.atan2(diffY, diffXZ)), -90f, 90f)
        };
    }

    // rotación necesaria para que el jugador mire a pos
    public static float[] getRotations(Vec3 pos) {
        return getRotations(mc.player.getEyePosition(), pos);
    }

    public static float[] getRotations(BlockPos pos) {
        return getRotations(Vec3.atCenterOf(pos));
    }

    public static float[] getRotations(Entity entity, EntityUtil.Target target) {
        return getRotations(getTargetPos(entity, target));
    }

    // vector de mirada según la rotación que ve el servidor
    public static Vec3 getViewVector() {
        return Vec3.directionFromRotation(getPitch(), getYaw());
    }

    // raycast desde los ojos del jugador con la rotación que ve el servidor
    public static HitResult raycast(double range) {
        Vec3 eyes = mc.player.getEyePosition();
        Vec3 end = eyes.add(getViewVector().scale(range));

        return mc.level.clip(new ClipContext(
                eyes,
                end,
                ClipContext.Block.OUTLINE,
                ClipContext.Fluid.NONE,
                mc.player
        ));
    }

    private static Vec3 getTargetPos(Entity entity, EntityUtil.Target target) {
        return switch (target) {
            case HEAD -> new Vec3(entity.getX(), entity.getEyeY(), entity.getZ());
            case BODY -> entity.getBoundingBox().getCenter();
            case FEET -> entity.position();
        };
    }


    // lógica

    // en TickEvent.Pre, que va justo después de que los módulos tickeen y antes de que LocalPlayer
    // mande su paquete de movimiento
    @EventListener
    public static void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.level == null) {
            reset();
            return;
        }

        prevYaw = yaw;
        prevPitch = pitch;

        // caducar la petición activa si nadie con al menos su prioridad la ha renovado
        if (active != null && (pending == null || pending.priority() < active.priority())) {
            if (hold > 0) hold--;
            else {
                if (active.mode() == Mode.SILENT) startRestoring();
                active = null;
                callback = null;
            }
        }

        // la petición nueva gana si no hay activa o si empata / supera su prioridad
        if (pending != null && (active == null || pending.priority() >= active.priority())) {
            active = pending;
            hold = pending.holdTicks();
            callback = pending.callback();
            restoring = false;
        }

        pending = null;

        controlled = false;

        if (active != null) {
            boolean freeYaw = Float.isNaN(active.yaw());
            boolean freePitch = Float.isNaN(active.pitch());

            yaw = step(yaw, freeYaw ? mc.player.getYRot() : active.yaw());
            pitch = Math.clamp(step(pitch, freePitch ? mc.player.getXRot() : active.pitch()), -90f, 90f);

            if (active.mode() == Mode.CLIENT) {
                if (!freeYaw) {
                    mc.player.setYRot(yaw);
                    mc.player.setYHeadRot(yaw);
                }
                if (!freePitch) mc.player.setXRot(pitch);
            } else controlled = true;
        } else if (restoring) {
            float realYaw = mc.player.getYRot();
            float realPitch = mc.player.getXRot();

            if (yaw == realYaw && pitch == realPitch) {
                // la rotación real ya salió el tick pasado, soltamos
                restoring = false;
            } else {
                if (--restoreLeft <= 0) {
                    yaw = realYaw;
                    pitch = realPitch;
                } else {
                    yaw = step(yaw, realYaw);
                    pitch = step(pitch, realPitch);
                }
                controlled = true;
            }
        }

        if (!controlled) {
            yaw = mc.player.getYRot();
            pitch = mc.player.getXRot();
        }
    }

    // prioridad mínima para ir después de los módulos que cancelan y reenvían estos paquetes
    // (nofall, antihunger...), cuyo reemplazo vuelve a pasar por aquí
    @EventListener(priority = EventPriority.LOWEST)
    public static void onSendPacket(PacketEvent.Send event) {
        if (!controlled || event.getStage() != Event.Stage.PRE || event.isCancelled()) return;
        if (mc.player == null || mc.getConnection() == null) return;
        if (!(event.getPacket() instanceof ServerboundMovePlayerPacket packet)) return;

        sent = true;

        // ya lleva la nuestra
        if (packet.hasRotation() && packet.getYRot(0f) == yaw && packet.getXRot(0f) == pitch) return;

        event.cancel();
        NetworkUtil.sendPacketNoEvent(packet.hasPosition()
                ? new ServerboundMovePlayerPacket.PosRot(
                        packet.getX(mc.player.getX()),
                        packet.getY(mc.player.getY()),
                        packet.getZ(mc.player.getZ()),
                        yaw, pitch,
                        packet.isOnGround(),
                        packet.horizontalCollision())
                : new ServerboundMovePlayerPacket.Rot(
                        yaw, pitch,
                        packet.isOnGround(),
                        packet.horizontalCollision()));
    }

    // si el jugador está quieto y sin girar no sale ningún paquete que reescribir, así que lo mandamos nosotros
    @EventListener
    public static void onTickPost(TickEvent.Post event) {
        if (mc.player == null || mc.getConnection() == null) return;

        if (controlled && !sent)
            NetworkUtil.sendPacketNoEvent(new ServerboundMovePlayerPacket.Rot(
                    yaw,
                    pitch,
                    mc.player.onGround(),
                    mc.player.horizontalCollision
            ));

        sent = false;

        // aquí el paquete de movimiento del tick ya ha salido, así que el servidor nos ve mirando
        // donde se pidió y es seguro interactuar
        if (callback != null && hasReached()) {
            Runnable toRun = callback;
            callback = null;
            toRun.run();
        }
    }

    @EventListener
    public static void onJoinWorld(JoinWorldEvent event) {
        reset();
    }

    @EventListener
    public static void onDisconnect(DisconnectEvent event) {
        reset();
    }


    private static void startRestoring() {
        restoring = true;
        restoreLeft = Math.max(restoreTicks, 1);
    }

    private static void reset() {
        pending = null;
        active = null;
        callback = null;
        hold = 0;
        restoring = false;
        restoreLeft = 0;
        controlled = false;
        sent = false;
    }

    // acerca current a target sin pasarse de speed grados
    private static float step(float current, float target) {
        float delta = Mth.degreesDifference(current, target);
        if (Math.abs(delta) <= speed) return target;

        float stepped = current + Math.signum(delta) * speed;
        return gcdFix ? applyGcd(current, stepped) : stepped;
    }

    // el ratón solo puede girar en múltiplos de esta cantidad, así que los pasos que no lo sean cantan
    private static float applyGcd(float current, float target) {
        double sensitivity = mc.options.sensitivity().get() * 0.6d + 0.2d;
        double gcd = sensitivity * sensitivity * sensitivity * 8d * 0.15d;

        return (float) (current + Math.round((target - current) / gcd) * gcd);
    }
}
