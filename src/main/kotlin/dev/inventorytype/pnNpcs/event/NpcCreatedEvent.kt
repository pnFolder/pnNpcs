package dev.inventorytype.pnNpcs.event

import org.pnfolder.pnlibrary.api.events.Event
import org.pnfolder.pnlibrary.api.events.bus.DispatchMode
import org.pnfolder.pnlibrary.api.events.bus.DispatchOnly
import java.util.UUID

/** NPC создан и добавлен в хранилище. Уведомление: запретить нельзя. */
@DispatchOnly(DispatchMode.SYNC)
class NpcCreatedEvent(val npcId: UUID) : Event()
