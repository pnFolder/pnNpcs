package dev.inventorytype.npcs.api.click;

import dev.inventorytype.npcs.api.Npc;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Клик игрока по NPC. Обработчики вызываются в основном потоке сервера. */
public final class NpcClick {

    private final Npc npc;
    private final Player player;
    private final ClickType clickType;

    public NpcClick(Npc npc, Player player, ClickType clickType) {
        this.npc = npc;
        this.player = player;
        this.clickType = clickType;
    }

    public Npc getNpc() {
        return npc;
    }

    public Player getPlayer() {
        return player;
    }

    /** Точный тип клика: левая или правая кнопка, с Shift или без. */
    public ClickType getClickType() {
        return clickType;
    }

    public boolean isRightClick() {
        return clickType.isRight();
    }

    public boolean isLeftClick() {
        return clickType.isLeft();
    }

    /** Нажат ли Shift в момент клика. */
    public boolean isSneaking() {
        return clickType.isShift();
    }

    /** Предмет в основной руке игрока (может быть воздухом). */
    public ItemStack getItemInHand() {
        return player.getInventory().getItemInMainHand();
    }

    /** Расстояние от игрока до NPC в блоках. {@code NaN}, если они в разных мирах. */
    public double getDistance() {
        Location location = npc.getLocation();
        if (location == null || location.getWorld() == null || !location.getWorld().equals(player.getWorld())) {
            return Double.NaN;
        }
        return location.distance(player.getLocation());
    }
}
