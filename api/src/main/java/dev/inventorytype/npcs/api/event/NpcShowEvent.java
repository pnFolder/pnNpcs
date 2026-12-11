package dev.inventorytype.npcs.api.event;

import dev.inventorytype.npcs.api.Npc;
import org.bukkit.entity.Player;
import org.pnfolder.pnlibrary.api.events.Event;
import org.pnfolder.pnlibrary.api.events.bus.DispatchMode;
import org.pnfolder.pnlibrary.api.events.bus.DispatchOnly;

/** Игрок начал видеть NPC (подошёл ближе, зашёл на сервер). Только уведомление. */
@DispatchOnly(DispatchMode.SYNC)
public class NpcShowEvent extends Event {

    private final Npc npc;
    private final Player player;

    public NpcShowEvent(Npc npc, Player player) {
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
