package dev.inventorytype.pnNpcs.event

import org.pnfolder.pnlibrary.api.events.Event
import org.pnfolder.pnlibrary.api.events.bus.DispatchMode
import org.pnfolder.pnlibrary.api.events.bus.DispatchOnly
import java.util.UUID

/** NPC удалён. Уведомление: запретить нельзя. */
@DispatchOnly(DispatchMode.SYNC)
class NpcRemovedEvent(val npcId: UUID) : Event()
