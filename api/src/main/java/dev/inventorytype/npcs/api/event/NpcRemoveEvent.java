package dev.inventorytype.npcs.api.event;

import java.util.UUID;
import org.pnfolder.pnlibrary.api.events.Event;
import org.pnfolder.pnlibrary.api.events.bus.DispatchMode;
import org.pnfolder.pnlibrary.api.events.bus.DispatchOnly;

/** NPC удалён. Самого NPC уже нет, поэтому есть только его id и последнее известное имя. Только уведомление. */
@DispatchOnly(DispatchMode.SYNC)
public class NpcRemoveEvent extends Event {

    private final UUID npcId;
    private final String name;

    public NpcRemoveEvent(UUID npcId, String name) {
        this.npcId = npcId;
        this.name = name;
    }

    public UUID getNpcId() {
        return npcId;
    }

    public String getName() {
        return name;
    }
}
