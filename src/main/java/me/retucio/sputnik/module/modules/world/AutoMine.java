package me.retucio.sputnik.module.modules.world;

import com.github.retucio.neutrino.EventListener;
import me.retucio.sputnik.event.input.MouseClickEvent;
import me.retucio.sputnik.event.interact.AttackBlockEvent;
import me.retucio.sputnik.event.network.PacketEvent;
import me.retucio.sputnik.event.render.Render3DEvent;
import me.retucio.sputnik.module.Category;
import me.retucio.sputnik.module.Module;
import me.retucio.sputnik.module.setting.SettingGroup;
import me.retucio.sputnik.module.setting.settings.BooleanSetting;
import me.retucio.sputnik.module.setting.settings.ColorSetting;
import me.retucio.sputnik.module.setting.settings.EnumSetting;
import me.retucio.sputnik.module.setting.settings.ListSetting;
import me.retucio.sputnik.module.setting.settings.NumberSetting;
import me.retucio.sputnik.util.ChatUtil;
import me.retucio.sputnik.util.InventoryUtil;
import me.retucio.sputnik.util.Lists;
import me.retucio.sputnik.util.MiscUtil;
import me.retucio.sputnik.util.RotationUtil;
import me.retucio.sputnik.util.render.RenderUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import com.mojang.blaze3d.platform.InputConstants;

import java.awt.*;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;


public class AutoMine extends Module {

    private final SettingGroup sgBlocks = addSg(new SettingGroup("bloques", true));
    private final SettingGroup sgRender = addSg(new SettingGroup("renderizado", true));

    private final EnumSetting<SelectionMode> mode = sgGeneral.add(new EnumSetting<>(
            "modo de selección",
            "cómo seleccionar los bloques a minar",
            SelectionMode.class,
            SelectionMode.INDIVIDUAL
    ));

    private final NumberSetting maxBlocks = sgGeneral.add(new NumberSetting(
            "límite de bloques",
            "cantidad máxima de bloques a seleccionar de una vez (caja / flood)",
            256,
            1,
            4096,
            1
    ));

    private final NumberSetting retryTime = sgGeneral.add(new NumberSetting(
            "delay",
            "delay entre reintentos de minado",
            30,
            0,
            1000,
            1
    ));

    private final BooleanSetting cancelOutOfReach = sgGeneral.add(new BooleanSetting(
            "cancelar fuera de alcance",
            "cancelar aquellos paquetes que intenten romper bloques fuera del alcance del jugador",
            true
    ));

    private final BooleanSetting autoTool = sgGeneral.add(new BooleanSetting(
            "auto herramienta",
            "cambiar automáticamente a la herramienta más rápida antes de minar cada bloque",
            true
    ));

    private final BooleanSetting dontBreak = sgGeneral.add(new BooleanSetting(
            "no romper pico",
            "evita romper la herramienta seleccionada",
            true
    ));

    private final EnumSetting<RotateMode> rotate = sgGeneral.add(new EnumSetting<>(
            "rotar",
            "rotar al minar bloques mediante el módulo",
            RotateMode.class, RotateMode.NONE
    ));

    private final NumberSetting packetLimiter = sgGeneral.add(new NumberSetting(
            "limitar paquetes",
            "limita la cantidad de paquetes enviados en un segundo (0 para desactivar)",
            15000, 0, 30000, 100
    ));

    private final ListSetting<Block> blacklist = sgBlocks.add(new ListSetting<>(
            "lista negra",
            "bloques a excluir de la selección",
            Lists.blockList,
            Lists.allFalse(Lists.blockList),
            Lists.blockNames
    ));

    private final BooleanSetting render = sgRender.add(new BooleanSetting(
            "renderizar",
            "renderizar un contorno alrededor de los bloques que están siendo minados",
            true
    ));

    private final ColorSetting color = sgRender.add(new ColorSetting(
            "color",
            "color del contorno renderizado",
            new Color(0, 255, 0, 100),
            false
    ));

    private final ColorSetting pendingColor = sgRender.add(new ColorSetting(
            "color de selección pendiente",
            "color del contorno de la primera esquina, en modo caja, mientras se espera la segunda",
            new Color(255, 255, 0, 100),
            false
    ));

    private final NumberSetting lineWidth = sgRender.add(new NumberSetting(
            "grosor",
            "grosor de las líneas del contorno",
            2,
            0.1,
            10,
            0.1
    ));

    private final List<MiningBlock> miningBlocks = new ArrayList<>();
    private BlockPos pendingCorner = null;
    private int packetCount = 0;
    private int tickCount = 0;

    public AutoMine() {
        super(
                "auto minado",
                "selecciona un área o bloques individuales para minarlos automáticamente",
                Category.WORLD
        );

        render.onUpdate(v -> {
            color.visibility(v);
            pendingColor.visibility(v);
            lineWidth.visibility(v);
        });
    }

    @Override
    public void onDisable() {
        miningBlocks.clear();
        pendingCorner = null;
        packetCount = 0;
        tickCount = 0;
        super.onDisable();
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null || mc.gameMode == null) return;

        tickCount++;
        if (tickCount % 20 == 0) {
            tickCount = 0;
            packetCount = 0;
        }

        if (miningBlocks.isEmpty()) return;

        // se limpian bloques ya rotos, o que fueron blacklisteados después de seleccionarse
        Iterator<MiningBlock> iterator = miningBlocks.iterator();
        while (iterator.hasNext()) {
            MiningBlock block = iterator.next();
            BlockState state = mc.level.getBlockState(block.pos);
            if (state.isAir() || blacklist.isEnabled(state.getBlock())) {
                iterator.remove();
            }
        }

        for (MiningBlock block : miningBlocks) {
            processBlock(block);
        }
    }

    @EventListener
    private void onClick(MouseClickEvent event) {
        if (mc.gui.screen() != null) return;
        if (mc.level == null || mc.hitResult == null) return;
        if (event.getAction() != InputConstants.PRESS) return;
        if (event.getButton() != InputConstants.MOUSE_BUTTON_LEFT) return;
        BlockHitResult bhr;
        if (mc.hitResult.getType() == HitResult.Type.BLOCK) {
            bhr = (BlockHitResult) mc.hitResult;
        } else {
            return;
        }

        event.cancel();

        BlockPos pos = bhr.getBlockPos();
        Direction dir = bhr.getDirection();
        Block block = mc.level.getBlockState(pos).getBlock();

        // clicar un bloque ya seleccionado lo quita de la selección, sea cual sea el modo
        MiningBlock existing = getMiningBlock(pos);
        if (existing != null) {
            miningBlocks.remove(existing);
            return;
        }

        if (blacklist.isEnabled(block)) {
            ChatUtil.warn(Component.translatable("sputnik.module.autominado.blacklisted"));
            return;
        }

        switch (mode.getValue()) {
            case INDIVIDUAL -> tryAddBlock(pos, dir);
            case BOX -> handleBoxSelection(pos, dir);
            case FLOOD_FILL -> handleFloodFill(pos, dir);
        }
    }

    @EventListener
    private void onRenderWorld(Render3DEvent event) {
        if (!render.getValue()) return;

        for (MiningBlock block : miningBlocks) {
            block.render(event);
        }

        if (pendingCorner != null) {
            renderOutline(event, pendingCorner, pendingColor.getValue());
        }
    }

    @EventListener
    private void onPacketSend(PacketEvent.Send event) {
        if (packetLimiter.getValue() <= 0) return;
        if (packetCount > packetLimiter.getIntValue()) {
            event.cancel();
            return;
        }
        packetCount++;
    }

    private void handleBoxSelection(BlockPos pos, Direction dir) {
        if (pendingCorner == null) {
            pendingCorner = pos;
            ChatUtil.info(Component.translatable("sputnik.module.autominado.cornerselected"));
            return;
        }

        BlockPos corner1 = pendingCorner;
        BlockPos corner2 = pos;
        pendingCorner = null;

        int minX = Math.min(corner1.getX(), corner2.getX());
        int maxX = Math.max(corner1.getX(), corner2.getX());
        int minY = Math.min(corner1.getY(), corner2.getY());
        int maxY = Math.max(corner1.getY(), corner2.getY());
        int minZ = Math.min(corner1.getZ(), corner2.getZ());
        int maxZ = Math.max(corner1.getZ(), corner2.getZ());

        int added = 0;
        int limit = maxBlocks.getIntValue();

        outer:
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    if (added >= limit) break outer;
                    if (tryAddBlock(new BlockPos(x, y, z), dir)) added++;
                }
            }
        }

        ChatUtil.info(Component.translatable("sputnik.module.autominado.boxselected", added));
    }

    private void handleFloodFill(BlockPos origin, Direction dir) {
        if (mc.level == null) return;
        Block target = mc.level.getBlockState(origin).getBlock();

        Set<BlockPos> visited = new HashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        queue.add(origin);
        visited.add(origin);

        int added = 0;
        int limit = maxBlocks.getIntValue();

        while (!queue.isEmpty() && added < limit) {
            BlockPos current = queue.poll();
            if (mc.level.getBlockState(current).getBlock() != target) continue;

            if (tryAddBlock(current, dir)) added++;

            for (Direction d : Direction.values()) {
                BlockPos neighbor = current.relative(d);
                if (visited.contains(neighbor)) continue;
                visited.add(neighbor);
                if (mc.level.getBlockState(neighbor).getBlock() == target) {
                    queue.add(neighbor);
                }
            }
        }

        ChatUtil.info(Component.translatable("sputnik.module.autominado.floodfilled", added));
    }

    // false si el bloque no se pudo (o no debía) agregar: aire, ya seleccionado o en la lista negra
    private boolean tryAddBlock(BlockPos pos, Direction dir) {
        if (mc.level == null) return false;
        if (mc.level.getBlockState(pos).isAir()) return false;
        if (getMiningBlock(pos) != null) return false;
        if (blacklist.isEnabled(mc.level.getBlockState(pos).getBlock())) return false;

        miningBlocks.add(new MiningBlock(pos, dir));
        return true;
    }

    private boolean processBlock(MiningBlock block) {
        if (mc.level.getBlockState(block.pos).isAir()) return false;

        if (!block.mining) {
            return block.mine();
        } else if (block.shouldRetry()) {
            block.startTime = System.currentTimeMillis();
            block.mining = false;
            return block.mine();
        }

        return false;
    }

    private MiningBlock getMiningBlock(BlockPos pos) {
        for (MiningBlock block : miningBlocks) {
            if (block.pos.equals(pos)) return block;
        }
        return null;
    }

    // básicamente AutoTool::selectFastestTool, pero apuntado a un bloque puntual en vez del raycast bajo la mira
    private void switchToBestTool(BlockPos pos) {
        if (mc.player == null || mc.level == null) return;
        BlockState state = mc.level.getBlockState(pos);

        List<ItemStack> tools = InventoryUtil.findAllStacks(stack -> stack.has(DataComponents.TOOL));

        Map<Float, ItemStack> speeds = new HashMap<>();
        for (ItemStack tool : tools) {
            int slot = mc.player.getInventory().findSlotMatchingItem(tool);
            if (!Inventory.isHotbarSlot(slot)) continue;

            Tool toolComponent = tool.get(DataComponents.TOOL);
            if (toolComponent != null) {
                speeds.put(toolComponent.getMiningSpeed(state), tool);
            }
        }

        if (speeds.isEmpty()) return;

        Float fastestSpeed = MiscUtil.getHighest(speeds.keySet().stream().toList());
        ItemStack fastestTool = speeds.get(fastestSpeed);
        int slot = mc.player.getInventory().findSlotMatchingItem(fastestTool);

        if (slot != -1) mc.player.getInventory().setSelectedSlot(slot);
    }

    private void renderOutline(Render3DEvent event, BlockPos pos, Color renderColor) {
        VoxelShape shape = mc.level.getBlockState(pos).getShape(mc.level, pos);
        if (shape.isEmpty()) return;

        RenderUtil.drawVoxelShapeOutline(
                event.getMatrices(),
                shape,
                pos,
                renderColor,
                lineWidth.getFloatValue(),
                false
        );
    }

    private RotationUtil.Mode getRotationMode() {
        return switch (rotate.getValue()) {
            case CLIENT, BOTH -> RotationUtil.Mode.CLIENT;
            case SERVER -> RotationUtil.Mode.SILENT;
            case NONE -> null;
        };
    }

    private class MiningBlock {
        BlockPos pos;
        Direction dir;
        boolean mining = false;
        long startTime;

        public MiningBlock(BlockPos pos, Direction dir) {
            this.pos = pos;
            this.dir = dir;
            this.startTime = System.currentTimeMillis();
        }

        public boolean mine() {
            if (cancelOutOfReach.getValue()
                    && mc.player.position().distanceToSqr(Vec3.atLowerCornerOf(pos)) > Math.pow(mc.player.blockInteractionRange(), 2)) {
                return false;
            }

            if (dontBreak.getValue()
                    && mc.player.isHolding(ItemStack::isDamageableItem)
                    && mc.player.getMainHandItem().getMaxDamage() - mc.player.getMainHandItem().getDamageValue() <= 1) {
                ChatUtil.warn(Component.translatable("sputnik.module.autominado.pickbreaking"));
                toggle();
                return false;
            }

            if (autoTool.getValue()) {
                switchToBestTool(pos);
            }

            Runnable mine = () -> {
                mc.gameMode.startPrediction(mc.level, sequence ->
                        new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, pos, dir, sequence));
                mc.gameMode.startPrediction(mc.level, sequence ->
                        new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK, pos, dir, sequence));
            };

            RotationUtil.Mode rotation = getRotationMode();
            if (rotation == null) mine.run();
            else RotationUtil.lookAt(RotationUtil.NORMAL, Vec3.atLowerCornerOf(pos), 0, rotation, mine);

            mining = true;
            return true;
        }

        public void render(Render3DEvent event) {
            renderOutline(event, pos, color.getValue());
        }

        public boolean shouldRetry() {
            return mining && (System.currentTimeMillis() - startTime >= retryTime.getValue());
        }
    }

    private enum SelectionMode {
        INDIVIDUAL("individual"),
        BOX("caja"),
        FLOOD_FILL("inundación");

        private final String name;
        SelectionMode(String name) { this.name = name; }
        @Override public String toString() { return name; }
    }

    private enum RotateMode {
        CLIENT("cámara"),
        SERVER("mediante paquetes"),
        BOTH("ambos"),
        NONE("no");

        private final String name;
        RotateMode(String name) { this.name = name; }
        @Override public String toString() { return name; }
    }
}