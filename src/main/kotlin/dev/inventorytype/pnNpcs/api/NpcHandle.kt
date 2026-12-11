package dev.inventorytype.pnNpcs.api

import dev.inventorytype.npcs.api.Npc
import dev.inventorytype.npcs.api.Registration
import dev.inventorytype.npcs.api.click.ClickFilter
import dev.inventorytype.npcs.api.click.ClickType
import dev.inventorytype.npcs.api.click.NpcClick
import dev.inventorytype.npcs.api.model.LookMode as ApiLookMode
import dev.inventorytype.npcs.api.model.NpcActionType as ApiActionType
import dev.inventorytype.npcs.api.model.NpcAnimation
import dev.inventorytype.npcs.api.model.NpcFlag as ApiFlag
import dev.inventorytype.npcs.api.model.NpcLimb
import dev.inventorytype.npcs.api.model.NpcPose as ApiPose
import dev.inventorytype.npcs.api.model.NpcPosePreset
import dev.inventorytype.pnNpcs.model.Angle
import dev.inventorytype.pnNpcs.model.ClickTrigger
import dev.inventorytype.pnNpcs.model.DistanceRule
import dev.inventorytype.pnNpcs.model.GlowColor
import dev.inventorytype.pnNpcs.model.Limb
import dev.inventorytype.pnNpcs.model.LookMode
import dev.inventorytype.pnNpcs.model.NpcAction
import dev.inventorytype.pnNpcs.model.NpcActionType
import dev.inventorytype.pnNpcs.model.NpcFlag
import dev.inventorytype.pnNpcs.model.NpcHologram
import dev.inventorytype.pnNpcs.model.NpcModel
import dev.inventorytype.pnNpcs.model.NpcPose
import dev.inventorytype.pnNpcs.model.NpcSkin
import dev.inventorytype.pnNpcs.model.NpcSlot
import dev.inventorytype.pnNpcs.model.NpcTrade
import dev.inventorytype.pnNpcs.model.NpcTypes
import dev.inventorytype.pnNpcs.model.PosePreset
import dev.inventorytype.pnNpcs.packet.NpcShopWindow
import org.bukkit.ChatColor
import org.bukkit.Location
import org.bukkit.entity.EntityType
import org.bukkit.entity.Player
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.ItemStack
import kotlin.math.atan2
import kotlin.math.sqrt
import java.util.OptionalDouble
import java.util.OptionalLong
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.function.Consumer

internal class NpcHandle(private val core: ApiCore, private val id: UUID) : Npc {

private val self = core.self
private val npcs = core.npcs
private val npcViewers = core.npcViewers
private val packets = core.packets
private val skins = core.skins
private val walks = core.walks
private val handlers = core.handlers
private val data = core.data

    private fun model(): NpcModel? = npcs.get(id)

    private fun update(edit: (NpcModel) -> NpcModel) {
        model()?.let { npcs.replace(edit(it)) }
    }

    private fun viewerList(): List<Player> = self.server.onlinePlayers.filter { npcViewers.isShown(it.uniqueId, id) }

    // --- кто это ---
    override fun getId(): UUID = id
    override fun getName(): String = model()?.name ?: ""
    override fun getOwner(): String? = model()?.owner
    override fun isValid(): Boolean = model() != null
    override fun isPersistent(): Boolean = model()?.persistent ?: false
    override fun remove() { npcs.remove(id) }

    override fun rename(name: String): Boolean {
        val npc = model() ?: return false
        return try {
            npcs.replace(npc.copy(name = name))
            true
        } catch (failure: IllegalArgumentException) {
            false
        }
    }

    // --- внешность ---
    override fun getType(): EntityType? {
        val npc = model() ?: return null
        return try {
            EntityType.valueOf(NpcTypes.nameOf(npc.type).uppercase())
        } catch (failure: IllegalArgumentException) {
            null
        }
    }

    override fun setType(type: EntityType): Boolean {
        val converted = NpcTypes.byName(type.name) ?: return false
        update { it.copy(type = converted) }
        return true
    }

    override fun setSkin(playerName: String) {
        skins.load(playerName) { skin -> if (skin != null) update { it.copy(skin = skin) } }
    }

    override fun setSkin(texture: String, signature: String) = update { it.copy(skin = NpcSkin(texture, signature)) }
    override fun clearSkin() = update { it.copy(skin = null) }
    override fun hasSkin(): Boolean = model()?.skin != null
    override fun setFlag(flag: ApiFlag, enabled: Boolean) = update { it.with(NpcFlag.valueOf(flag.name), enabled) }
    override fun hasFlag(flag: ApiFlag): Boolean = model()?.has(NpcFlag.valueOf(flag.name)) ?: false

    override fun getFlags(): Set<ApiFlag> =
        (model()?.flags ?: emptySet()).mapNotNull { runCatching { ApiFlag.valueOf(it.name) }.getOrNull() }.toSet()

    override fun setDisplayName(name: String?) = update { it.copy(displayName = name) }
    override fun getDisplayName(): String? = model()?.displayName
    override fun getDescription(): List<String> = model()?.description ?: emptyList()
    override fun setDescription(lines: List<String>) = update { it.copy(description = lines.toList()) }
    override fun getHologram(): List<String> = model()?.hologram?.lines ?: emptyList()
    override fun setHologram(lines: List<String>) = update { it.copy(hologram = it.hologram.copy(lines = lines.take(NpcHologram.MAX_LINES))) }
    override fun getHologramOffset(): Double = model()?.hologram?.offset ?: 0.0
    override fun setHologramOffset(offset: Double) = update {
        it.copy(hologram = it.hologram.copy(offset = offset.coerceIn(-NpcHologram.MAX_OFFSET, NpcHologram.MAX_OFFSET)))
    }

    override fun setGlowColor(color: ChatColor?) = update {
        val glow = color?.let { c -> GlowColor.byName(c.name) }
        it.copy(style = it.style.copy(glow = glow), flags = if (glow != null) it.flags + NpcFlag.GLOWING else it.flags)
    }

    override fun getGlowColor(): ChatColor? = model()?.style?.glow?.let { runCatching { ChatColor.valueOf(it.name) }.getOrNull() }
    override fun setPose(pose: ApiPose) = update { it.copy(style = it.style.copy(pose = NpcPose.valueOf(pose.name))) }
    override fun getPose(): ApiPose = model()?.style?.pose?.let { ApiPose.valueOf(it.name) } ?: ApiPose.STANDING

    override fun setLimbAngle(limb: NpcLimb, x: Float, y: Float, z: Float) = update {
        it.copy(style = it.style.copy(limbs = it.style.limbs + (Limb.valueOf(limb.name) to Angle(x, y, z))), flags = it.flags + NpcFlag.ARMS)
    }

    override fun getLimbAngle(limb: NpcLimb): FloatArray {
        val a = model()?.style?.limbs?.get(Limb.valueOf(limb.name)) ?: Angle()
        return floatArrayOf(a.x, a.y, a.z)
    }

    override fun clearLimbs() = update { it.copy(style = it.style.copy(limbs = emptyMap())) }

    override fun applyPreset(preset: NpcPosePreset) = update {
        val p = PosePreset.valueOf(preset.name)
        it.copy(style = it.style.copy(limbs = p.limbs), flags = if (p.arms) it.flags + NpcFlag.ARMS else it.flags)
    }

    override fun getEquipment(slot: EquipmentSlot): ItemStack? = npcSlot(slot)?.let { model()?.equipment?.get(it)?.clone() }

    override fun setEquipment(slot: EquipmentSlot, item: ItemStack?) {
        val mapped = npcSlot(slot) ?: return
        update { it.copy(equipment = if (item == null || item.type.isAir) it.equipment - mapped else it.equipment + (mapped to item.clone())) }
    }

    private fun npcSlot(slot: EquipmentSlot): NpcSlot? = when (slot) {
        EquipmentSlot.HAND -> NpcSlot.MAIN_HAND
        EquipmentSlot.OFF_HAND -> NpcSlot.OFF_HAND
        EquipmentSlot.HEAD -> NpcSlot.HEAD
        EquipmentSlot.CHEST -> NpcSlot.CHEST
        EquipmentSlot.LEGS -> NpcSlot.LEGS
        EquipmentSlot.FEET -> NpcSlot.FEET
        else -> null
    }

    // --- место и движение ---
    override fun getLocation(): Location? {
        val npc = model() ?: return null
        val world = self.server.getWorld(npc.world) ?: return null
        return Location(world, npc.x, npc.y, npc.z, npc.yaw, npc.pitch)
    }

    override fun teleport(location: Location) {
        walks.remove(id)?.task?.cancel()
        update {
            it.copy(world = location.world?.name ?: it.world, x = location.x, y = location.y, z = location.z, yaw = location.yaw, pitch = location.pitch)
        }
    }

    override fun faceTowards(target: Location) = update {
        val (yaw, pitch) = angles(it.x, it.y + EYES, it.z, target.x, target.y, target.z)
        it.copy(yaw = yaw, pitch = pitch)
    }

    override fun walkTo(target: Location, blocksPerSecond: Double, onArrive: Runnable?) {
        val start = model() ?: return
        walks.remove(id)?.task?.cancel()
        if (target.world?.name != start.world) {
            teleport(target)
            onArrive?.run()
            return
        }
        val step = blocksPerSecond.coerceIn(0.1, 40.0) / 20.0
        var state: Walk? = null
        val task = self.server.scheduler.runTaskTimer(self, Runnable {
            val walk = state ?: return@Runnable
            if (!isValid) {
                walk.task.cancel()
                walks.remove(id)
                return@Runnable
            }
            val dx = target.x - walk.x
            val dy = target.y - walk.y
            val dz = target.z - walk.z
            val dist = sqrt(dx * dx + dy * dy + dz * dz)
            val done = dist <= step
            if (done) {
                walk.x = target.x
                walk.y = target.y
                walk.z = target.z
            } else {
                walk.x += dx / dist * step
                walk.y += dy / dist * step
                walk.z += dz / dist * step
            }
            if (dx != 0.0 || dz != 0.0) walk.yaw = Math.toDegrees(atan2(-dx, dz)).toFloat()
            viewerList().forEach { packets.teleport(it, id, walk.x, walk.y, walk.z, walk.yaw, 0f) }
            if (done) {
                walk.task.cancel()
                walks.remove(id)
                update { it.copy(x = walk.x, y = walk.y, z = walk.z, yaw = walk.yaw) }
                onArrive?.run()
            }
        }, 1L, 1L)
        state = Walk(task, start.x, start.y, start.z, start.yaw)
        walks[id] = state
    }

    override fun isWalking(): Boolean = walks.containsKey(id)

    override fun stopWalking() {
        val walk = walks.remove(id) ?: return
        walk.task.cancel()
        update { it.copy(x = walk.x, y = walk.y, z = walk.z, yaw = walk.yaw) }
    }

    // --- слежение ---
    override fun setLookMode(mode: ApiLookMode) = update { it.copy(look = it.look.copy(mode = LookMode.valueOf(mode.name))) }
    override fun getLookMode(): ApiLookMode = model()?.look?.mode?.let { ApiLookMode.valueOf(it.name) } ?: ApiLookMode.OFF
    override fun getLookRange(): OptionalDouble = model()?.look?.range?.let { OptionalDouble.of(it) } ?: OptionalDouble.empty()
    override fun setLookRange(blocks: Double) = update { it.copy(look = it.look.copy(range = blocks.coerceIn(1.0, 64.0))) }
    override fun resetLookRange() = update { it.copy(look = it.look.copy(range = null)) }
    override fun setLookPermission(permission: String?) = update { it.copy(look = it.look.copy(permission = permission)) }
    override fun lookOnlyAt(vararg players: Player) = update { it.copy(look = it.look.copy(onlyFor = players.map { p -> p.uniqueId }.toSet())) }

    override fun lookAt(viewer: Player, target: Location) {
        val npc = model() ?: return
        val (yaw, pitch) = angles(npc.x, npc.y + EYES, npc.z, target.x, target.y, target.z)
        packets.look(viewer, id, yaw, pitch)
    }

    override fun lookAt(target: Location) = viewerList().forEach { lookAt(it, target) }

    override fun resetLook() {
        val npc = model() ?: return
        viewerList().forEach { packets.look(it, id, npc.yaw, npc.pitch) }
    }

    private fun angles(x: Double, y: Double, z: Double, tx: Double, ty: Double, tz: Double): Pair<Float, Float> {
        val dx = tx - x
        val dy = ty - y
        val dz = tz - z
        val yaw = Math.toDegrees(atan2(-dx, dz)).toFloat()
        val pitch = Math.toDegrees(-atan2(dy, sqrt(dx * dx + dz * dz))).toFloat()
        return yaw to pitch.coerceIn(-90f, 90f)
    }

    // --- видимость ---
    override fun getViewDistance(): OptionalDouble = model()?.visibility?.distance?.let { OptionalDouble.of(it) } ?: OptionalDouble.empty()
    override fun setViewDistance(blocks: Double) = update { it.copy(visibility = it.visibility.copy(distance = blocks.coerceIn(8.0, 256.0))) }
    override fun resetViewDistance() = update { it.copy(visibility = it.visibility.copy(distance = null)) }
    override fun setViewPermission(permission: String?) = update { it.copy(visibility = it.visibility.copy(permission = permission)) }
    override fun getViewPermission(): String? = model()?.visibility?.permission
    override fun setHidePermission(permission: String?) = update { it.copy(visibility = it.visibility.copy(hidePermission = permission)) }

    override fun setViewDistanceForPermission(permission: String, blocks: Double) = update {
        val rules = it.visibility.distanceRules.filter { r -> r.permission != permission } + DistanceRule(permission, blocks.coerceIn(8.0, 256.0))
        it.copy(visibility = it.visibility.copy(distanceRules = rules))
    }

    override fun clearViewDistanceRules() = update { it.copy(visibility = it.visibility.copy(distanceRules = emptyList())) }
    override fun showOnlyTo(vararg players: Player) = update { it.copy(visibility = it.visibility.copy(onlyFor = players.map { p -> p.uniqueId }.toSet())) }
    override fun hideFrom(vararg players: Player) = update { it.copy(visibility = it.visibility.copy(hiddenFrom = it.visibility.hiddenFrom + players.map { p -> p.uniqueId })) }
    override fun clearAudience() = update { it.copy(visibility = it.visibility.copy(onlyFor = emptySet(), hiddenFrom = emptySet())) }
    override fun isViewedBy(player: Player): Boolean = npcViewers.isShown(player.uniqueId, id)
    override fun getViewers(): List<Player> = viewerList()
    override fun refresh() = npcViewers.respawn(id)

    // --- клики ---
    override fun setClickPermission(permission: String?) = update { it.copy(permission = permission) }
    override fun getClickPermission(): String? = model()?.permission
    override fun getCooldown(): OptionalLong = model()?.cooldownMillis?.let { OptionalLong.of(it) } ?: OptionalLong.empty()
    override fun setCooldown(millis: Long) = update { it.copy(cooldownMillis = millis.coerceIn(0, 5000)) }
    override fun resetCooldown() = update { it.copy(cooldownMillis = null) }

    override fun onClick(handler: Consumer<NpcClick>): Registration = onClick(ClickFilter.ANY, handler)

    override fun onClick(filter: ClickFilter, handler: Consumer<NpcClick>): Registration {
        val entry = ClickEntry(filter, handler)
        val list = handlers.computeIfAbsent(id) { CopyOnWriteArrayList() }
        list.add(entry)
        return Registration { list.remove(entry) }
    }

    override fun clearClickHandlers() {
        handlers.remove(id)
    }

    override fun addAction(type: ApiActionType, value: String) = addAction(type, value, null)

    override fun addAction(type: ApiActionType, value: String, only: ClickType?) = update {
        val trigger = if (only == null) ClickTrigger.ANY else ClickTrigger.valueOf(only.name)
        it.copy(actions = it.actions + NpcAction(NpcActionType.valueOf(type.name), value, trigger))
    }

    override fun clearActions() = update { it.copy(actions = emptyList()) }
    override fun getActionCount(): Int = model()?.actions?.size ?: 0

    // --- торговля ---
    override fun isShopEnabled(): Boolean = model()?.shop?.enabled ?: false
    override fun setShopEnabled(enabled: Boolean) = update { it.copy(shop = it.shop.copy(enabled = enabled)) }
    override fun setShopTitle(title: String?) = update { it.copy(shop = it.shop.copy(title = title)) }
    override fun addTrade(cost: ItemStack, result: ItemStack) = addTrade(cost, null, result)

    override fun addTrade(cost1: ItemStack, cost2: ItemStack?, result: ItemStack) = update {
        it.copy(shop = it.shop.copy(trades = it.shop.trades + NpcTrade(cost1.clone(), cost2?.clone(), result.clone())))
    }

    override fun removeTrade(index: Int) = update { it.copy(shop = it.shop.copy(trades = it.shop.trades.filterIndexed { i, _ -> i != index })) }
    override fun clearTrades() = update { it.copy(shop = it.shop.copy(trades = emptyList())) }
    override fun getTradeCount(): Int = model()?.shop?.trades?.size ?: 0

    override fun openShop(player: Player) {
        val npc = model() ?: return
        if (npc.shop.trades.any { it.complete }) NpcShopWindow.open(player, npc)
    }

    // --- анимации и данные ---
    override fun playAnimation(animation: NpcAnimation) = viewerList().forEach { packets.animate(it, id, animation.name) }
    override fun playAnimation(viewer: Player, animation: NpcAnimation) = packets.animate(viewer, id, animation.name)
    override fun setData(key: String, value: Any) { data.computeIfAbsent(id) { ConcurrentHashMap() }[key] = value }
    override fun getData(key: String): Any? = data[id]?.get(key)
    override fun removeData(key: String) { data[id]?.remove(key) }

    override fun equals(other: Any?): Boolean = other is NpcHandle && other.id == id
    override fun hashCode(): Int = id.hashCode()

    private companion object {
        const val EYES = 1.6
    }
}
