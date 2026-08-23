package me.retucio.sputnik.event.interact;

import com.github.retucio.neutrino.Event;
import net.minecraft.world.item.ItemStack;

import java.util.List;


public class UpdateInventoryEvent extends Event {

    private final List<ItemStack> prev;

    public UpdateInventoryEvent(List<ItemStack> prev) {
        this.prev = prev;
    }

    public List<ItemStack> getPrev() {
        return prev;
    }

}
