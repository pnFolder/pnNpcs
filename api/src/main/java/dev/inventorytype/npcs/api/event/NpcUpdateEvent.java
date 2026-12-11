package dev.inventorytype.npcs.api.event;

import dev.inventorytype.npcs.api.Npc;
import org.pnfolder.pnlibrary.api.events.Event;
import org.pnfolder.pnlibrary.api.events.bus.DispatchMode;
import org.pnfolder.pnlibrary.api.events.bus.DispatchOnly;

/** Настройки NPC изменились. Приходит на каждое изменение. Только уведомление. */
@DispatchOnly(DispatchMode.SYNC)
public class NpcUpdateEvent extends Event {

    private final Npc npc;

    public NpcUpdateEvent(Npc npc) {
        this.npc = npc;
    }

    public Npc getNpc() {
        return npc;
    }
}
