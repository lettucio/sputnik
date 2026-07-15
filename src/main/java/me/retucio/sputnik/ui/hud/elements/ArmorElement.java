package me.retucio.sputnik.ui.hud.elements;

import me.retucio.sputnik.module.modules.client.Hud;
import me.retucio.sputnik.ui.hud.ImageHudElement;
import me.retucio.sputnik.util.ChatUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;


public class ArmorElement extends ImageHudElement {

    private final EquipmentSlot[] armorSlots;
    private List<ItemStack> previewStacks = null;

    public ArmorElement() {
        super("armor", mc.getWindow().getGuiScaledWidth() - 16, (mc.getWindow().getGuiScaledHeight() - 16 * 4) / 2);
        this.w = 16;
        this.h = 16 * 4;

        armorSlots = new EquipmentSlot[]{
                EquipmentSlot.HEAD,
                EquipmentSlot.CHEST,
                EquipmentSlot.LEGS,
                EquipmentSlot.FEET
        };

        reloadTexture();
    }

    @Override
    public void renderInGame(GuiGraphicsExtractor gui, float d, Hud hud) {
        if (!isVisible()) return;

        for (EquipmentSlot slot : List.of(armorSlots)) {
            ItemStack stack = mc.player.getItemBySlot(slot);
            int y = this.y + 16 * (3 - slot.getIndex());
            gui.item(stack, x, y);
            gui.itemBar(stack, x, y + 2);
        }
    }

    @Override
    public void renderInEditor(GuiGraphicsExtractor gui, Hud hud) {
        if (mc.player != null && mc.level != null) {
            drawEditorBackground(gui);
            renderInGame(gui, 0, hud);
            return;
        }

        drawEditorBackground(gui);
        for (ItemStack stack : getPreviewStacks()) {
            int y = this.y + 16 * getPreviewStacks().indexOf(stack);
            gui.item(stack, x, y);
            gui.itemBar(stack, x, y + 2);
        }
    }

    @Override
    protected String getImagePath() { return ""; }

    @Override
    public List<Component> getTooltip() {
        return List.of(Component.translatable("sputnik.hud.element.armor.desc"));
    }

    private List<ItemStack> getPreviewStacks() {
        if (previewStacks == null) {
            try {
                List<ItemStack> stacks = List.of(
                        new ItemStack(Items.DIAMOND_HELMET),
                        new ItemStack(Items.DIAMOND_CHESTPLATE),
                        new ItemStack(Items.DIAMOND_LEGGINGS),
                        new ItemStack(Items.DIAMOND_BOOTS)
                );
                for (ItemStack stack : stacks) {
                    stack.setDamageValue(stack.getMaxDamage() / 2);
                }
                previewStacks = stacks;
            } catch (Exception e) {
                return List.of(); // not ready yet, return empty
            }
        }
        return previewStacks;
    }
}
