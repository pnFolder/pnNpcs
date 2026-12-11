package dev.inventorytype.pnNpcs.api

import dev.inventorytype.npcs.api.Npc
import dev.inventorytype.npcs.api.NpcBuilder
import dev.inventorytype.npcs.api.click.ClickFilter
import dev.inventorytype.npcs.api.click.NpcClick
import dev.inventorytype.npcs.api.model.LookMode as ApiLookMode
import dev.inventorytype.npcs.api.model.NpcActionType as ApiActionType
import dev.inventorytype.npcs.api.model.NpcFlag as ApiFlag
import dev.inventorytype.npcs.api.model.NpcPose as ApiPose
import dev.inventorytype.pnNpcs.model.NpcModel
import dev.inventorytype.pnNpcs.model.NpcTypes
import org.bukkit.ChatColor
import org.bukkit.Location
import org.bukkit.entity.EntityType
import org.bukkit.entity.Player
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.Plugin
import java.util.function.Consumer

internal class NpcBuilderImpl(
private val core: ApiCore,
private val owner: Plugin,
private val name: String,
location: Location,
) : NpcBuilder {

private val npcs = core.npcs

    private var model = NpcModel(
        name = name, world = requireNotNull(location.world) { "У точки нет мира" }.name,
        x = location.x, y = location.y, z = location.z, yaw = location.yaw, pitch = location.pitch,
        type = requireNotNull(NpcTypes.byName("player")), owner = owner.name, persistent = false,
    )
    private val steps = ArrayList<Consumer<Npc>>()

    private fun step(action: Consumer<Npc>): NpcBuilder {
        steps.add(action)
        return this
    }

    override fun type(type: EntityType): NpcBuilder {
        model = model.copy(type = NpcTypes.byName(type.name) ?: throw IllegalArgumentException("Тип $type не поддерживается"))
        return this
    }

    override fun persistent(persistent: Boolean): NpcBuilder {
        model = model.copy(persistent = persistent)
        return this
    }

    override fun skin(playerName: String) = step { it.setSkin(playerName) }
    override fun skin(texture: String, signature: String) = step { it.setSkin(texture, signature) }
    override fun displayName(name: String?) = step { it.displayName = name }
    override fun description(vararg lines: String) = step { it.description = lines.toList() }
    override fun hologram(vararg lines: String) = step { it.hologram = lines.toList() }
    override fun flag(flag: ApiFlag, enabled: Boolean) = step { it.setFlag(flag, enabled) }
    override fun glowColor(color: ChatColor?) = step { it.glowColor = color }
    override fun pose(pose: ApiPose) = step { it.pose = pose }
    override fun equipment(slot: EquipmentSlot, item: ItemStack?) = step { it.setEquipment(slot, item) }
    override fun lookMode(mode: ApiLookMode) = step { it.lookMode = mode }
    override fun lookRange(blocks: Double) = step { it.setLookRange(blocks) }
    override fun viewDistance(blocks: Double) = step { it.setViewDistance(blocks) }
    override fun viewPermission(permission: String?) = step { it.viewPermission = permission }
    override fun onlyFor(vararg players: Player) = step { it.showOnlyTo(*players) }
    override fun clickPermission(permission: String?) = step { it.clickPermission = permission }
    override fun cooldown(millis: Long) = step { it.setCooldown(millis) }
    override fun shop(title: String?) = step { it.setShopTitle(title); it.isShopEnabled = true }
    override fun trade(cost: ItemStack, result: ItemStack) = step { it.addTrade(cost, result) }
    override fun trade(cost1: ItemStack, cost2: ItemStack?, result: ItemStack) = step { it.addTrade(cost1, cost2, result) }
    override fun action(type: ApiActionType, value: String) = step { it.addAction(type, value) }
    override fun onClick(handler: Consumer<NpcClick>) = step { it.onClick(handler) }
    override fun onClick(filter: ClickFilter, handler: Consumer<NpcClick>) = step { it.onClick(filter, handler) }
    override fun configure(configurer: Consumer<Npc>) = step(configurer)

    override fun build(): Npc {
        npcs.add(model)
        val handle = core.handle(model.npcId)
        steps.forEach { it.accept(handle) }
        return handle
    }

    override fun getOrCreate(): Npc = npcs.findByName(name)?.let { core.handle(it.npcId) } ?: build()
}
