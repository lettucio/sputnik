package me.retucio.sputnik.event.render;

import com.github.retucio.neutrino.Event;
import com.mojang.blaze3d.vertex.PoseStack;
import me.retucio.sputnik.mixinterfaces.IEntityRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.world.entity.item.ItemEntity;

public class RenderItemEntityEvent extends Event {

    public final ItemEntity itemEntity;
    public final ItemEntityRenderState renderState;
    public final PoseStack matrixStack;
    public final SubmitNodeCollector renderCommandQueue;
    public final int light;

    public RenderItemEntityEvent(ItemEntityRenderState renderState, PoseStack matrixStack, SubmitNodeCollector renderCommandQueue, int light) {
        this.itemEntity = (ItemEntity) ((IEntityRenderState) renderState).sputnik$getEntity();
        this.renderState = renderState;
        this.matrixStack = matrixStack;
        this.renderCommandQueue = renderCommandQueue;
        this.light = light;
    }
}