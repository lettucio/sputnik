package me.retucio.sputnik.event.render;

import com.github.retucio.neutrino.Event;
import net.minecraft.client.resources.model.cuboid.ItemTransform;


public class ApplyTransformationEvent extends Event {

    private final ItemTransform transformation;
    private final boolean leftHanded;

    public ApplyTransformationEvent(ItemTransform transformation, boolean leftHanded) {
        this.transformation = transformation;
        this.leftHanded = leftHanded;
    }

    public ItemTransform getTransformation() {
        return transformation;
    }

    public boolean isLeftHanded() {
        return leftHanded;
    }
}
