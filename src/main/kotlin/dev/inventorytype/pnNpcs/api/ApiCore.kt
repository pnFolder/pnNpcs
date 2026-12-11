package dev.inventorytype.pnNpcs.api

import dev.inventorytype.npcs.api.click.ClickFilter
import dev.inventorytype.npcs.api.click.NpcClick
import dev.inventorytype.pnNpcs.npc.Npcs
import dev.inventorytype.pnNpcs.packet.NpcPackets
import dev.inventorytype.pnNpcs.runtime.NpcViewers
import dev.inventorytype.pnNpcs.skin.SkinLoader
import org.bukkit.plugin.Plugin
import org.bukkit.scheduler.BukkitTask
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.function.Consumer

/** Обработчик клика с фильтром. */
internal class ClickEntry(val filter: ClickFilter, val handler: Consumer<NpcClick>)

/** Идущий к точке NPC: задача и текущее место. */
internal class Walk(val task: BukkitTask, var x: Double, var y: Double, var z: Double, var yaw: Float)

/** Общее состояние API: хранилище NPC, пакеты и всё, что живёт в памяти (обработчики, ходьба, данные). */
internal class ApiCore(
    val self: Plugin,
    val npcs: Npcs,
    val skins: SkinLoader,
    val packets: NpcPackets,
    val npcViewers: NpcViewers,
    val players: dev.inventorytype.pnNpcs.npc.NpcPlayers,
) {
    val handlers = ConcurrentHashMap<UUID, CopyOnWriteArrayList<ClickEntry>>()
    val globalHandlers = CopyOnWriteArrayList<ClickEntry>()
    val walks = ConcurrentHashMap<UUID, Walk>()
    val data = ConcurrentHashMap<UUID, ConcurrentHashMap<String, Any>>()
    val names = ConcurrentHashMap<UUID, String>()

    fun handle(id: UUID): NpcHandle = NpcHandle(this, id)
}
