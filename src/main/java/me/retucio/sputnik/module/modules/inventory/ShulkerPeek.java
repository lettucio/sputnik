package me.retucio.sputnik.module.modules.inventory;

import com.github.retucio.neutrino.EventListener;
import me.retucio.sputnik.event.input.KeyEvent;
import me.retucio.sputnik.module.Category;
import me.retucio.sputnik.module.Module;
import me.retucio.sputnik.module.setting.settings.BooleanSetting;
import me.retucio.sputnik.module.setting.settings.KeySetting;
import me.retucio.sputnik.ui.screen.PreviewScreen;
import me.retucio.sputnik.util.ChatUtil;
import me.retucio.sputnik.util.Colors;
import me.retucio.sputnik.util.InventoryUtil;

import net.minecraft.world.inventory.Slot;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import com.mojang.blaze3d.platform.InputConstants;

import java.awt.*;
import java.util.HashMap;


public class ShulkerPeek extends Module {

    public final KeySetting previewKey = sgGeneral.add(new KeySetting("tecla de previsualización", "tecla a mantener para previsualizar", InputConstants.KEY_LALT));
    public final BooleanSetting showTooltips = sgGeneral.add(new BooleanSetting("mostrar tooltips", "añadir texto a los tooltips (cajas de texto) de los shulkers", true));

    public static final HashMap<Item, Color> SHULKER_COLORS = new HashMap<>();

    public ShulkerPeek() {
        super("prev. de shulkers",
                "te permite previsualizar el contenido de shulkers desde el inventario",
                Category.INVENTORY);

        // colores y tal (https://github.com/kgriff0n/shulker-preview)
        SHULKER_COLORS.put(Items.SHULKER_BOX, Colors.LAVENDER);
        SHULKER_COLORS.put(Items.DYED_SHULKER_BOX.pick(DyeColor.WHITE), Colors.WHITE);
        SHULKER_COLORS.put(Items.DYED_SHULKER_BOX.pick(DyeColor.LIGHT_GRAY), Colors.SILVER);
        SHULKER_COLORS.put(Items.DYED_SHULKER_BOX.pick(DyeColor.GRAY), Colors.GRAY);
        SHULKER_COLORS.put(Items.DYED_SHULKER_BOX.pick(DyeColor.BLACK), Colors.BLACK);
        SHULKER_COLORS.put(Items.DYED_SHULKER_BOX.pick(DyeColor.BROWN), Colors.BROWN);
        SHULKER_COLORS.put(Items.DYED_SHULKER_BOX.pick(DyeColor.RED), Colors.RED);
        SHULKER_COLORS.put(Items.DYED_SHULKER_BOX.pick(DyeColor.ORANGE), Colors.ORANGE);
        SHULKER_COLORS.put(Items.DYED_SHULKER_BOX.pick(DyeColor.YELLOW), Colors.YELLOW);
        SHULKER_COLORS.put(Items.DYED_SHULKER_BOX.pick(DyeColor.LIME), Colors.LIME);
        SHULKER_COLORS.put(Items.DYED_SHULKER_BOX.pick(DyeColor.GREEN), Colors.GREEN);
        SHULKER_COLORS.put(Items.DYED_SHULKER_BOX.pick(DyeColor.CYAN), Colors.CYAN);
        SHULKER_COLORS.put(Items.DYED_SHULKER_BOX.pick(DyeColor.LIGHT_BLUE), Colors.CELESTE);
        SHULKER_COLORS.put(Items.DYED_SHULKER_BOX.pick(DyeColor.BLUE), Colors.BLUE);
        SHULKER_COLORS.put(Items.DYED_SHULKER_BOX.pick(DyeColor.PURPLE), Colors.PURPLE);
        SHULKER_COLORS.put(Items.DYED_SHULKER_BOX.pick(DyeColor.MAGENTA), Colors.MAGENTA);
        SHULKER_COLORS.put(Items.DYED_SHULKER_BOX.pick(DyeColor.PINK), Colors.PINK);
    }

    @EventListener
    private void onKey(KeyEvent event) {
        if (mc.player == null) return;
        if (event.getKey() != previewKey.getValue()) return;

        if (event.getAction() == InputConstants.PRESS) {
            openPreviewScreen();
            return;
        }

        if (event.getAction() == InputConstants.REPEAT) {
            if (mc.gui.screen() instanceof PreviewScreen preview) {
                if (preview.getType() != PreviewScreen.PreviewType.SHULKER)
                    openPreviewScreen();
            } else openPreviewScreen();
            return;
        }

        if (event.getAction() == InputConstants.RELEASE) {
            if (mc.gui.screen() instanceof PreviewScreen preview)
                preview.onClose();
        }
    }

    private void openPreviewScreen() {
        ItemStack stack;

        if (mc.gui.screen() instanceof PreviewScreen previewScreen) {
            int focusedSlot = previewScreen.getFocusedSlot();
            if (focusedSlot == -1) return;
            stack = previewScreen.getInventory().get(focusedSlot);
        } else if (mc.gui.screen() instanceof AbstractContainerScreen<?> handledScreen) {
            Slot hoveredSlot = InventoryUtil.getHoveredSlot(handledScreen);
            if (hoveredSlot == null) return;
            stack = hoveredSlot.getItem();
        } else return;

        if (stack.getItem() == Items.ENDER_CHEST) {
            if (InventoryUtil.getEchestInv() == null) {
                ChatUtil.warn(Component.translatable("sputnik.module.shulkerpeek.openechest"));
                return;
            }
            mc.gui.setScreen(new PreviewScreen(InventoryUtil.getEchestInv(), mc.gui.screen()));
            return;
        }

        else if (isShulkerEmpty(stack)) return;
        mc.gui.setScreen(new PreviewScreen(stack, mc.gui.screen()));
    }

    public static boolean isShulkerEmpty(ItemStack stack) {
        if (stack == null) return true;
        if (!(stack.getItem() instanceof BlockItem blockItem)) return true;
        if (!(blockItem.getBlock() instanceof ShulkerBoxBlock)) return true;

        ItemContainerContents container = stack.get(DataComponents.CONTAINER);
        if (container == null) return true;

        // .stream()?
        return container.nonEmptyItemCopyStream().allMatch(ItemStack::isEmpty);
    }
}
