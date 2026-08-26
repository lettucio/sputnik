package me.retucio.sputnik.mixinterfaces;

public interface IGuiMessageLine extends IGuiMessage {

    boolean sputnik$isStartOfEntry();
    void sputnik$setStartOfEntry(boolean start);
}