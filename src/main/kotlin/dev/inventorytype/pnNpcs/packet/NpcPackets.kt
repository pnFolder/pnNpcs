package dev.inventorytype.pnNpcs.packet

import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityAnimation
import dev.inventorytype.pnNpcs.model.NpcFlag
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityTeleport
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import java.util.Optional
import com.github.retrooper.packetevents.PacketEvents
import com.github.retrooper.packetevents.protocol.entity.data.EntityData
import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes
import com.github.retrooper.packetevents.protocol.player.ClientVersion
import com.github.retrooper.packetevents.protocol.player.GameMode
import com.github.retrooper.packetevents.protocol.player.TextureProperty
import com.github.retrooper.packetevents.protocol.player.UserProfile
import com.github.retrooper.packetevents.protocol.world.Location
import com.github.retrooper.packetevents.util.Vector3d
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDestroyEntities
import com.github.retrooper.packetevents.protocol.player.Equipment
import com.github.retrooper.packetevents.protocol.player.EquipmentSlot
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityEquipment
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityHeadLook
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityMetadata
import dev.inventorytype.pnNpcs.model.NpcSlot
import io.github.retrooper.packetevents.util.SpigotConversionUtil
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityRotation
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfo
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfoRemove
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfoUpdate
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSpawnEntity
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSpawnPlayer
import dev.inventorytype.pnNpcs.config.NpcSettings
import dev.inventorytype.pnNpcs.model.NpcModel
import io.github.retrooper.packetevents.util.SpigotReflectionUtil
import org.bukkit.entity.Player
import org.bukkit.plugin.java.JavaPlugin
import java.util.EnumSet
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** Отправка пакетов показа и скрытия NPC. Все различия версий клиента спрятаны здесь. */
class NpcPackets(private val plugin: JavaPlugin, private val settings: NpcSettings) {

    private val entityIds = ConcurrentHashMap<UUID, Int>()

    fun entityId(npcId: UUID): Int = entityIds.computeIfAbsent(npcId) { SpigotReflectionUtil.generateEntityId() }

    fun npcByEntity(entityId: Int): UUID? = entityIds.entries.firstOrNull { it.value == entityId }?.key

    fun forget(npcId: UUID) {
        entityIds.remove(npcId)
        hologramIds.remove(npcId)
        hologramLayout.remove(npcId)
    }

    // Номера сущностей строк голограммы: список только растёт, поэтому при смене числа строк
    // старые номера всё равно известны и убираются у тех, кто их видел.
    private val hologramIds = ConcurrentHashMap<UUID, MutableList<Int>>()
    // Высота каждой строки над NPC, чтобы двигать голограмму вместе с ним при падении.
    private val hologramLayout = ConcurrentHashMap<UUID, List<Double>>()

    private fun hologramIdsFor(npcId: UUID, count: Int): List<Int> {
        val ids = hologramIds.computeIfAbsent(npcId) { java.util.Collections.synchronizedList(mutableListOf()) }
        synchronized(ids) {
            while (ids.size < count) ids.add(SpigotReflectionUtil.generateEntityId())
            return ids.take(count)
        }
    }

    private fun spawnHologram(player: Player, npc: NpcModel, version: ClientVersion) {
        if (npc.hologram.isEmpty) {
            hologramLayout.remove(npc.npcId)
            return
        }
        val lines = npc.hologram.lines
        val ids = hologramIdsFor(npc.npcId, lines.size)
        val top = NpcHologramLayout.top(npc)
        val layout = NpcHologramLayout.heights(top, lines.size, npc.hologram.offset)
        hologramLayout[npc.npcId] = layout
        lines.forEachIndexed { i, line ->
            val id = ids[i]
            send(player, WrapperPlayServerSpawnEntity(id, UUID.randomUUID(), EntityTypes.ARMOR_STAND, Location(npc.x, npc.y + layout[i], npc.z, 0f, 0f), 0f, 0, Vector3d.zero()))
            send(player, WrapperPlayServerEntityMetadata(id, NpcMetadata.hologramLine(line.replace("{player}", player.name), version)))
        }
    }

    private fun despawnHologram(player: Player, npcId: UUID) {
        val ids = hologramIds[npcId] ?: return
        val all = synchronized(ids) { ids.toIntArray() }
        if (all.isNotEmpty()) send(player, WrapperPlayServerDestroyEntities(*all))
    }

    fun spawn(player: Player, npc: NpcModel) {
        val version = PacketEvents.getAPI().playerManager.getClientVersion(player)
        val location = Location(npc.x, npc.y, npc.z, npc.yaw, npc.pitch)
        if (npc.type == EntityTypes.PLAYER) {
            spawnPlayer(player, npc, location, version)
            return
        }
        if (npc.type.getId(version) < 0) return
        val id = entityId(npc.npcId)
        send(player, WrapperPlayServerSpawnEntity(id, npc.npcId, npc.type, location, npc.yaw, 0, Vector3d.zero()))
        send(player, WrapperPlayServerEntityHeadLook(id, npc.yaw))
        sendAppearance(player, npc, version)
        spawnHologram(player, npc, version)
    }

    /** Поворачивает голову и тело NPC к точке, только для одного игрока. */
    fun look(player: Player, npcId: UUID, yaw: Float, pitch: Float) {
        val id = entityId(npcId)
        send(player, WrapperPlayServerEntityRotation(id, yaw, pitch, true))
        send(player, WrapperPlayServerEntityHeadLook(id, yaw))
    }

    fun despawn(player: Player, npcId: UUID) {
        val version = PacketEvents.getAPI().playerManager.getClientVersion(player)
        send(player, WrapperPlayServerDestroyEntities(entityId(npcId)))
        despawnHologram(player, npcId)
        send(player, WrapperPlayServerTeams(teamName(npcId), WrapperPlayServerTeams.TeamMode.REMOVE, Optional.empty<WrapperPlayServerTeams.ScoreBoardTeamInfo>()))
        removeFromTab(player, npcId, version)
    }

    private fun spawnPlayer(player: Player, npc: NpcModel, location: Location, version: ClientVersion) {
        val id = entityId(npc.npcId)
        val profile = UserProfile(npc.npcId, profileName(npc), skinProperties(npc))
        addToTab(player, profile, version)
        if (version.isNewerThanOrEquals(ClientVersion.V_1_20_2)) {
            send(player, WrapperPlayServerSpawnEntity(id, npc.npcId, EntityTypes.PLAYER, location, npc.yaw, 0, Vector3d.zero()))
        } else {
            send(player, WrapperPlayServerSpawnPlayer(id, npc.npcId, location, emptyList<EntityData<*>>()))
        }
        send(player, WrapperPlayServerEntityHeadLook(id, npc.yaw))
        sendAppearance(player, npc, version)
        spawnHologram(player, npc, version)
        // До 1.19.3 запись скрыть нельзя, поэтому убираем её из списка игроков чуть позже, когда скин уже загружен.
        if (version.isOlderThan(ClientVersion.V_1_19_3)) {
            plugin.server.scheduler.runTaskLater(plugin, Runnable {
                if (player.isOnline) removeFromTab(player, npc.npcId, version)
            }, settings.tabRemoveDelayTicks.toLong())
        }
    }

    /** Свойства и экипировка: отправляются сразу после появления сущности. */
    private fun sendAppearance(player: Player, npc: NpcModel, version: ClientVersion) {
        val id = entityId(npc.npcId)
        send(player, WrapperPlayServerEntityMetadata(id, NpcMetadata.build(npc, version)))
        val equipment = npc.equipment.mapNotNull { (slot, item) ->
            if (item.type.isAir) null else Equipment(equipmentSlot(slot), SpigotConversionUtil.fromBukkitItemStack(item))
        }
        if (equipment.isNotEmpty()) send(player, WrapperPlayServerEntityEquipment(id, equipment))
        val glow = npc.style.glow?.takeIf { npc.has(NpcFlag.GLOWING) }
        // У NPC-игрока над головой есть ник профиля. Когда есть голограмма, он только мешает: прячем его командой.
        val hideName = npc.type == EntityTypes.PLAYER && !npc.hologram.isEmpty
        if (glow != null || hideName) {
            val info = WrapperPlayServerTeams.ScoreBoardTeamInfo(
                Component.empty(), Component.empty(), Component.empty(),
                if (hideName) WrapperPlayServerTeams.NameTagVisibility.NEVER else WrapperPlayServerTeams.NameTagVisibility.ALWAYS,
                WrapperPlayServerTeams.CollisionRule.ALWAYS,
                NamedTextColor.NAMES.value(glow?.key ?: "white"), WrapperPlayServerTeams.OptionData.NONE,
            )
            send(player, WrapperPlayServerTeams(teamName(npc.npcId), WrapperPlayServerTeams.TeamMode.CREATE, info, listOf(teamEntry(npc))))
        }
    }

    // Цвет контура свечения задаёт команда: у игрока в ней имя профиля, у остальных UUID.
    private fun teamName(npcId: UUID): String = "pnn" + npcId.toString().replace("-", "").take(13)

    private fun teamEntry(npc: NpcModel): String = if (npc.type == EntityTypes.PLAYER) profileName(npc) else npc.npcId.toString()

    /** Короткая анимация NPC для одного игрока. Имя берётся из NpcAnimation в API. */
    fun animate(player: Player, npcId: UUID, animation: String) {
        val kind = WrapperPlayServerEntityAnimation.EntityAnimationType.valueOf(
            when (animation) {
                "SWING_OFF_HAND" -> "SWING_OFF_HAND"
                "HURT" -> "HURT"
                "CRITICAL_HIT" -> "CRITICAL_HIT"
                "MAGIC_CRITICAL_HIT" -> "MAGIC_CRITICAL_HIT"
                else -> "SWING_MAIN_ARM"
            },
        )
        send(player, WrapperPlayServerEntityAnimation(entityId(npcId), kind))
    }

    /** Плавно перемещает NPC для одного игрока (падение). */
    fun teleport(player: Player, npcId: UUID, x: Double, y: Double, z: Double, yaw: Float, pitch: Float) {
        send(player, WrapperPlayServerEntityTeleport(entityId(npcId), Vector3d(x, y, z), yaw, pitch, false))
        val layout = hologramLayout[npcId] ?: return
        val ids = hologramIds[npcId] ?: return
        layout.forEachIndexed { i, offset ->
            val id = synchronized(ids) { ids.getOrNull(i) } ?: return@forEachIndexed
            send(player, WrapperPlayServerEntityTeleport(id, Vector3d(x, y + offset, z), 0f, 0f, false))
        }
    }

    private fun equipmentSlot(slot: NpcSlot): EquipmentSlot = when (slot) {
        NpcSlot.HEAD -> EquipmentSlot.HELMET
        NpcSlot.CHEST -> EquipmentSlot.CHEST_PLATE
        NpcSlot.LEGS -> EquipmentSlot.LEGGINGS
        NpcSlot.FEET -> EquipmentSlot.BOOTS
        NpcSlot.MAIN_HAND -> EquipmentSlot.MAIN_HAND
        NpcSlot.OFF_HAND -> EquipmentSlot.OFF_HAND
    }

    private fun addToTab(player: Player, profile: UserProfile, version: ClientVersion) {
        if (version.isNewerThanOrEquals(ClientVersion.V_1_19_3)) {
            val info = WrapperPlayServerPlayerInfoUpdate.PlayerInfo(profile)
            info.isListed = false
            info.gameMode = GameMode.CREATIVE
            info.latency = 0
            val actions = EnumSet.of(
                WrapperPlayServerPlayerInfoUpdate.Action.ADD_PLAYER,
                WrapperPlayServerPlayerInfoUpdate.Action.UPDATE_LISTED,
            )
            send(player, WrapperPlayServerPlayerInfoUpdate(actions, listOf(info)))
        } else {
            val data = WrapperPlayServerPlayerInfo.PlayerData(null, profile, GameMode.CREATIVE, 0)
            send(player, WrapperPlayServerPlayerInfo(WrapperPlayServerPlayerInfo.Action.ADD_PLAYER, listOf(data)))
        }
    }

    private fun removeFromTab(player: Player, npcId: UUID, version: ClientVersion) {
        if (version.isNewerThanOrEquals(ClientVersion.V_1_19_3)) {
            send(player, WrapperPlayServerPlayerInfoRemove(listOf(npcId)))
        } else {
            val data = WrapperPlayServerPlayerInfo.PlayerData(null, UserProfile(npcId, "npc"), GameMode.CREATIVE, 0)
            send(player, WrapperPlayServerPlayerInfo(WrapperPlayServerPlayerInfo.Action.REMOVE_PLAYER, listOf(data)))
        }
    }

    private fun skinProperties(npc: NpcModel): List<TextureProperty> =
        npc.skin?.let { listOf(TextureProperty("textures", it.value, it.signature)) } ?: emptyList()

    // Имя профиля до 16 знаков из разрешённых символов, иначе клиент отвергнет пакет.
    private fun profileName(npc: NpcModel): String =
        npc.name.replace(Regex("[^A-Za-z0-9_]"), "_").take(16).ifEmpty { "npc" }

    private fun send(player: Player, wrapper: com.github.retrooper.packetevents.wrapper.PacketWrapper<*>) {
        PacketEvents.getAPI().playerManager.sendPacket(player, wrapper)
    }

}
