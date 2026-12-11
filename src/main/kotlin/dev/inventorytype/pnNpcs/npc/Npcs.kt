package dev.inventorytype.pnNpcs.npc

import dev.inventorytype.pnNpcs.event.NpcCreatedEvent
import dev.inventorytype.pnNpcs.event.NpcRemovedEvent
import dev.inventorytype.pnNpcs.event.NpcUpdatedEvent
import dev.inventorytype.pnNpcs.model.NpcModel
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** Все NPC в памяти. Каждое изменение объявляется событием, на него подписаны показ, сохранение и лог. */
class Npcs {

    private val byId = ConcurrentHashMap<UUID, NpcModel>()

    fun all(): List<NpcModel> = byId.values.sortedBy { it.name.lowercase() }

    fun get(id: UUID): NpcModel? = byId[id]

    fun findByName(name: String): NpcModel? = byId.values.firstOrNull { it.name.equals(name, ignoreCase = true) }

    /** Ищет по имени или по началу id. */
    fun find(query: String): NpcModel? =
        findByName(query) ?: byId.values.firstOrNull { it.npcId.toString().startsWith(query.lowercase()) }

    fun add(npc: NpcModel) {
        require(findByName(npc.name) == null) { "NPC с именем ${npc.name} уже есть" }
        require(byId.putIfAbsent(npc.npcId, npc) == null) { "NPC с id ${npc.npcId} уже есть" }
        NpcCreatedEvent(npc.npcId).callEvent()
    }

    fun remove(id: UUID): NpcModel? {
        val removed = byId.remove(id) ?: return null
        NpcRemovedEvent(id).callEvent()
        return removed
    }

    fun replace(npc: NpcModel) {
        require(byId.containsKey(npc.npcId)) { "NPC с id ${npc.npcId} нет" }
        val sameName = findByName(npc.name)
        require(sameName == null || sameName.npcId == npc.npcId) { "NPC с именем ${npc.name} уже есть" }
        byId[npc.npcId] = npc
        NpcUpdatedEvent(npc.npcId).callEvent()
    }
}
