package dev.inventorytype.pnNpcs.event

import org.pnfolder.pnlibrary.api.events.Event
import org.pnfolder.pnlibrary.api.events.bus.DispatchMode
import org.pnfolder.pnlibrary.api.events.bus.DispatchOnly
import java.util.UUID

/** У NPC изменились данные (позиция, скин, тип, описание). Уведомление: запретить нельзя. */
@DispatchOnly(DispatchMode.SYNC)
class NpcUpdatedEvent(val npcId: UUID) : Event()
