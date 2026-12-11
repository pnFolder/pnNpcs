package dev.inventorytype.pnNpcs.npc

import dev.inventorytype.pnNpcs.model.ClickTrigger
import dev.inventorytype.pnNpcs.model.NpcAction
import dev.inventorytype.pnNpcs.model.Angle
import dev.inventorytype.pnNpcs.model.NpcShop
import dev.inventorytype.pnNpcs.model.NpcTrade
import dev.inventorytype.pnNpcs.model.DistanceRule
import dev.inventorytype.pnNpcs.model.GlowColor
import dev.inventorytype.pnNpcs.model.Limb
import dev.inventorytype.pnNpcs.model.NpcPose
import dev.inventorytype.pnNpcs.model.NpcStyle
import dev.inventorytype.pnNpcs.model.LookMode
import dev.inventorytype.pnNpcs.model.NpcFlag
import dev.inventorytype.pnNpcs.model.NpcHologram
import dev.inventorytype.pnNpcs.model.NpcLook
import dev.inventorytype.pnNpcs.model.NpcVisibility
import dev.inventorytype.pnNpcs.model.NpcSlot
import dev.inventorytype.pnNpcs.model.NpcActionType
import dev.inventorytype.pnNpcs.model.NpcModel
import dev.inventorytype.pnNpcs.model.NpcSkin
import dev.inventorytype.pnNpcs.model.NpcTypes
import org.bukkit.configuration.file.YamlConfiguration
import java.io.File
import java.util.UUID
import java.util.logging.Logger

/** Хранение NPC в `npcs.yml`. Битая запись пропускается с записью в лог, остальные грузятся. */
class NpcFile(private val file: File, private val logger: Logger) {

    fun load(): List<NpcModel> {
        if (!file.exists()) return emptyList()
        val section = YamlConfiguration.loadConfiguration(file).getConfigurationSection("npcs") ?: return emptyList()
        return section.getKeys(false).mapNotNull { key ->
            try {
                read(key, section.getConfigurationSection(key)!!)
            } catch (failure: Exception) {
                logger.warning("NPC $key пропущен: ${failure.message}")
                null
            }
        }
    }

    fun save(npcs: List<NpcModel>) {
        val yaml = YamlConfiguration()
        npcs.filter { it.persistent }.forEach { write(yaml, it) }
        file.parentFile.mkdirs()
        yaml.save(file)
    }

    private fun read(key: String, s: org.bukkit.configuration.ConfigurationSection): NpcModel {
        val typeName = s.getString("type") ?: error("нет типа")
        val skinValue = s.getString("skin.value")
        val skinSignature = s.getString("skin.signature")
        return NpcModel(
            npcId = UUID.fromString(key),
            name = s.getString("name") ?: error("нет имени"),
            description = s.getStringList("description"),
            type = NpcTypes.byName(typeName) ?: error("неизвестный тип $typeName"),
            world = s.getString("world") ?: error("нет мира"),
            x = s.getDouble("x"), y = s.getDouble("y"), z = s.getDouble("z"),
            yaw = s.getDouble("yaw").toFloat(), pitch = s.getDouble("pitch").toFloat(),
            skin = if (skinValue != null && skinSignature != null) NpcSkin(skinValue, skinSignature) else null,
            flags = if (s.contains("flags")) s.getStringList("flags").mapNotNull { NpcFlag.byName(it) }.toSet() else NpcFlag.DEFAULTS,
            displayName = s.getString("display-name"),
            permission = s.getString("permission"),
            cooldownMillis = if (s.contains("cooldown")) s.getLong("cooldown") else null,
            visibility = readVisibility(s.getConfigurationSection("visibility")),
            look = readLook(s.getConfigurationSection("look")),
            style = readStyle(s.getConfigurationSection("style")),
            shop = readShop(s.getConfigurationSection("shop")),
            owner = s.getString("owner"),
            equipment = readEquipment(s),
            actions = s.getMapList("actions").mapNotNull { readAction(it) },
            hologram = NpcHologram(s.getStringList("hologram.lines"), s.getDouble("hologram.offset")),
        )
    }

    private fun readVisibility(s: org.bukkit.configuration.ConfigurationSection?): NpcVisibility {
        if (s == null) return NpcVisibility()
        return NpcVisibility(
            distance = if (s.contains("distance")) s.getDouble("distance") else null,
            permission = s.getString("permission"),
            hidePermission = s.getString("hide-permission"),
            onlyFor = uuids(s, "only-for"),
            hiddenFrom = uuids(s, "hidden-from"),
            distanceRules = s.getMapList("distance-rules").mapNotNull { rule ->
                val permission = rule["permission"]?.toString() ?: return@mapNotNull null
                val distance = rule["distance"]?.toString()?.toDoubleOrNull() ?: return@mapNotNull null
                DistanceRule(permission, distance)
            },
        )
    }

    private fun readShop(s: org.bukkit.configuration.ConfigurationSection?): NpcShop {
        if (s == null) return NpcShop()
        val trades = s.getConfigurationSection("trades")?.getKeys(false)?.sortedBy { it.toIntOrNull() ?: 0 }?.map { key ->
            NpcTrade(s.getItemStack("trades.$key.cost1"), s.getItemStack("trades.$key.cost2"), s.getItemStack("trades.$key.result"))
        } ?: emptyList()
        return NpcShop(s.getBoolean("enabled"), s.getString("title"), trades)
    }

    private fun readStyle(s: org.bukkit.configuration.ConfigurationSection?): NpcStyle {
        if (s == null) return NpcStyle()
        val limbs = HashMap<Limb, Angle>()
        s.getConfigurationSection("limbs")?.getKeys(false)?.forEach { key ->
            val limb = Limb.byName(key) ?: return@forEach
            val v = s.getDoubleList("limbs.$key")
            if (v.size == 3) limbs[limb] = Angle(v[0].toFloat(), v[1].toFloat(), v[2].toFloat())
        }
        return NpcStyle(
            glow = s.getString("glow")?.let(GlowColor::byName),
            pose = NpcPose.byName(s.getString("pose") ?: "") ?: NpcPose.STANDING,
            limbs = limbs,
        )
    }

    private fun readLook(s: org.bukkit.configuration.ConfigurationSection?): NpcLook {
        if (s == null) return NpcLook()
        return NpcLook(
            mode = LookMode.byName(s.getString("mode") ?: "") ?: LookMode.OFF,
            range = if (s.contains("range")) s.getDouble("range") else null,
            permission = s.getString("permission"),
            onlyFor = uuids(s, "only-for"),
        )
    }

    private fun uuids(s: org.bukkit.configuration.ConfigurationSection, key: String): Set<UUID> =
        s.getStringList(key).mapNotNull { runCatching { UUID.fromString(it) }.getOrNull() }.toSet()

    private fun writeVisibility(yaml: YamlConfiguration, path: String, v: NpcVisibility) {
        yaml.set("$path.distance", v.distance)
        yaml.set("$path.permission", v.permission)
        yaml.set("$path.hide-permission", v.hidePermission)
        yaml.set("$path.only-for", v.onlyFor.map { it.toString() })
        yaml.set("$path.hidden-from", v.hiddenFrom.map { it.toString() })
        yaml.set("$path.distance-rules", v.distanceRules.map { mapOf("permission" to it.permission, "distance" to it.distance) })
    }

    private fun writeLook(yaml: YamlConfiguration, path: String, l: NpcLook) {
        yaml.set("$path.mode", l.mode.name)
        yaml.set("$path.range", l.range)
        yaml.set("$path.permission", l.permission)
        yaml.set("$path.only-for", l.onlyFor.map { it.toString() })
    }

    private fun readEquipment(s: org.bukkit.configuration.ConfigurationSection): Map<NpcSlot, org.bukkit.inventory.ItemStack> {
        val section = s.getConfigurationSection("equipment") ?: return emptyMap()
        return section.getKeys(false).mapNotNull { key ->
            val slot = NpcSlot.byName(key) ?: return@mapNotNull null
            val item = section.getItemStack(key) ?: return@mapNotNull null
            slot to item
        }.toMap()
    }

    private fun actionMap(a: NpcAction): Map<String, Any?> {
        val map = linkedMapOf<String, Any?>("type" to a.type.name, "value" to a.value, "trigger" to a.trigger.name)
        if (a.permission != null) map["permission"] = a.permission
        if (a.delayTicks > 0) map["delay"] = a.delayTicks
        if (a.world != null) map["world"] = a.world
        return map
    }

    private fun readAction(map: Map<*, *>): NpcAction? {
        val type = NpcActionType.byName(map["type"]?.toString() ?: return null) ?: return null
        return NpcAction(
            type, map["value"]?.toString() ?: return null, ClickTrigger.byName(map["trigger"]?.toString()),
            permission = map["permission"]?.toString(), delayTicks = map["delay"]?.toString()?.toIntOrNull() ?: 0,
            world = map["world"]?.toString(),
        )
    }

    private fun write(yaml: YamlConfiguration, npc: NpcModel) {
        val path = "npcs.${npc.npcId}"
        yaml.set("$path.name", npc.name)
        yaml.set("$path.description", npc.description)
        yaml.set("$path.type", NpcTypes.nameOf(npc.type))
        yaml.set("$path.world", npc.world)
        yaml.set("$path.x", npc.x)
        yaml.set("$path.y", npc.y)
        yaml.set("$path.z", npc.z)
        yaml.set("$path.yaw", npc.yaw.toDouble())
        yaml.set("$path.pitch", npc.pitch.toDouble())
        yaml.set("$path.flags", npc.flags.map { it.name })
        yaml.set("$path.display-name", npc.displayName)
        yaml.set("$path.cooldown", npc.cooldownMillis)
        writeVisibility(yaml, "$path.visibility", npc.visibility)
        writeLook(yaml, "$path.look", npc.look)
        yaml.set("$path.owner", npc.owner)
        yaml.set("$path.shop.enabled", npc.shop.enabled)
        yaml.set("$path.shop.title", npc.shop.title)
        npc.shop.trades.forEachIndexed { i, t ->
            yaml.set("$path.shop.trades.$i.cost1", t.cost1)
            yaml.set("$path.shop.trades.$i.cost2", t.cost2)
            yaml.set("$path.shop.trades.$i.result", t.result)
        }
        yaml.set("$path.style.glow", npc.style.glow?.name)
        yaml.set("$path.style.pose", npc.style.pose.name)
        npc.style.limbs.forEach { (limb, a) -> yaml.set("$path.style.limbs.${limb.name}", listOf(a.x, a.y, a.z)) }
        npc.equipment.forEach { (slot, item) -> yaml.set("$path.equipment.${slot.name}", item) }
        yaml.set("$path.permission", npc.permission)
        if (!npc.hologram.isEmpty) {
            yaml.set("$path.hologram.lines", npc.hologram.lines)
            if (npc.hologram.offset != 0.0) yaml.set("$path.hologram.offset", npc.hologram.offset)
        }
        yaml.set("$path.actions", npc.actions.map { actionMap(it) })
        npc.skin?.let {
            yaml.set("$path.skin.value", it.value)
            yaml.set("$path.skin.signature", it.signature)
        }
    }
}
