package me.retucio.sputnik.util;

import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** 26.4 eliminó {@code SoundEvents.EMPTY}, así que mantenemos un evento sin sonido propio. */
public class Sounds {

    public static final SoundEvent EMPTY = SoundEvent.createVariableRangeEvent(
            Identifier.withDefaultNamespace("intentionally_empty")
    );
}
