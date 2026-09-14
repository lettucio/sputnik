package me.retucio.sputnik.friend;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;


public class Friend {

    private static final Minecraft mc = Minecraft.getInstance();

    private String name;
    private String nick;
    private final UUID uuid;
    private final long befriendedAt;

    private boolean searchMatch;

    public Friend(UUID uuid) {
        this.uuid = uuid;
        this.befriendedAt = System.currentTimeMillis();
    }

    public Friend(UUID uuid, long befriendedAt) {
        this.uuid = uuid;
        this.befriendedAt = befriendedAt;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getNick() {
        return nick;
    }

    public void setNick(String nick) {
        this.nick = nick;
    }

    // apodo si existe, si no el nombre real
    public String getDisplayName() {
        return (nick == null || nick.isBlank()) ? name : nick;
    }

    public UUID getUuid() {
        return uuid;
    }

    public long getBefriendedAt() {
        return befriendedAt;
    }

    public @Nullable Player getPlayer() {
        if (mc.level == null) return null;
        Entity entity = mc.level.getEntity(uuid);
        if (!(entity instanceof Player player)) return null;
        return player;
    }

    public @Nullable PlayerInfo getPlayerInfo() {
        if (mc.getConnection() == null) return null;
        return mc.getConnection().getPlayerInfo(uuid);
    }

    public boolean isSearchMatch() {
        return searchMatch;
    }

    public void setSearchMatch(boolean searchMatch) {
        this.searchMatch = searchMatch;
    }

    public enum Status {
        SUCCESS,
        ALREADY_BEFRIENDED,
        NOT_PLAYER,

        NOT_BEFRIENDED,
        NO_FRIENDS;  // :(
    }
}