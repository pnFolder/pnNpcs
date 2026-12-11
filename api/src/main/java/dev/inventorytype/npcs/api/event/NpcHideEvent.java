package dev.inventorytype.npcs.api.event;

import dev.inventorytype.npcs.api.Npc;
import org.bukkit.entity.Player;
import org.pnfolder.pnlibrary.api.events.Event;
import org.pnfolder.pnlibrary.api.events.bus.DispatchMode;
import org.pnfolder.pnlibrary.api.events.bus.DispatchOnly;

/** Игрок перестал видеть NPC (отошёл дальше, потерял право). Только уведомление. */
@DispatchOnly(DispatchMode.SYNC)
public class NpcHideEvent extends Event {

    private final Npc npc;
    private final Player player;

    public NpcHideEvent(Npc npc, Player player) {
        this.npc = npc;
        this.player = player;
    }

    public Npc getNpc() {
        return npc;
    }

    public Player getPlayer() {
        return player;
    }
}
