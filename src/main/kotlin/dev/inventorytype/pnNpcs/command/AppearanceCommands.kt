package dev.inventorytype.pnNpcs.command

import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes
import dev.inventorytype.pnNpcs.model.Angle
import dev.inventorytype.pnNpcs.model.GlowColor
import dev.inventorytype.pnNpcs.model.Limb
import dev.inventorytype.pnNpcs.model.NpcFlag
import dev.inventorytype.pnNpcs.model.NpcModel
import dev.inventorytype.pnNpcs.model.NpcPose
import dev.inventorytype.pnNpcs.model.NpcSlot
import dev.inventorytype.pnNpcs.model.NpcTypes
import dev.inventorytype.pnNpcs.model.PosePreset
import org.bukkit.command.CommandSender

/** Внешность: скин, тип, флаги, имя, экипировка, цвет свечения, поза, части тела. */
class AppearanceCommands(context: CommandContext) : CommandGroup(context) {

    fun skin(sender: CommandSender, npc: NpcModel, args: Array<String>) {
        if (args.size < 3) return texts.sendLines(sender, "help")
        if (npc.type != EntityTypes.PLAYER) {
            return texts.send(sender, "skin-only-player", "type" to NpcTypes.nameOf(EntityTypes.PLAYER))
        }
        texts.send(sender, "skin-loading", "player" to args[2])
        skins.load(args[2]) { skin ->
            val current = npcs.get(npc.npcId) ?: return@load
            if (skin == null) return@load texts.send(sender, "skin-failed", "player" to args[2])
            npcs.replace(current.copy(skin = skin))
            texts.send(sender, "skin-set", "player" to args[2], "npc" to current.name)
        }
    }

    fun type(sender: CommandSender, npc: NpcModel, args: Array<String>) {
        if (args.size < 3) return texts.sendLines(sender, "help")
        val type = NpcTypes.byName(args[2]) ?: return texts.send(sender, "type-unknown", "type" to args[2])
        npcs.replace(npc.copy(type = type))
        texts.send(sender, "type-set", "npc" to npc.name, "type" to NpcTypes.nameOf(type))
    }

    fun desc(sender: CommandSender, npc: NpcModel, args: Array<String>) {
        if (args.size < 3) return texts.sendLines(sender, "help")
        if (args[2].equals("clear", ignoreCase = true)) {
            npcs.replace(npc.copy(description = emptyList()))
        } else {
            npcs.replace(npc.copy(description = npc.description + args.drop(2).joinToString(" ")))
        }
    }

    fun flag(sender: CommandSender, npc: NpcModel, args: Array<String>) {
        val flag = NpcFlag.byName(args.getOrNull(2) ?: "") ?: return texts.send(
            sender, "set-usage", "properties" to NpcFlag.values().joinToString(", ") { it.name.lowercase() },
        )
        val enabled = when (args.getOrNull(3)?.lowercase()) {
            "on", "true", "yes", "да" -> true
            "off", "false", "no", "нет" -> false
            else -> !npc.has(flag)
        }
        npcs.replace(npc.with(flag, enabled))
        texts.send(sender, if (enabled) "flag-on" else "flag-off", "npc" to npc.name, "flag" to flag.name.lowercase())
    }

    fun set(sender: CommandSender, npc: NpcModel, args: Array<String>) {
        val properties = listOf("displayname", "cooldown", "permission")
        val property = args.getOrNull(2)?.lowercase()?.replace("-", "")
        val raw = args.drop(3).joinToString(" ")
        val clear = isClear(raw)
        if (property == null || property !in properties) {
            return texts.send(sender, "set-usage", "properties" to properties.joinToString(", "))
        }
        val updated = when (property) {
            "displayname" -> npc.copy(displayName = if (clear) null else raw)
            "permission" -> npc.copy(permission = if (clear) null else raw)
            else -> {
                val millis = if (clear) null else raw.toLongOrNull()?.coerceIn(0, MAX_COOLDOWN) ?: return invalid(sender, raw).let { }
                npc.copy(cooldownMillis = millis)
            }
        }
        npcs.replace(updated)
        if (clear) texts.send(sender, "set-cleared", "npc" to npc.name, "property" to property)
        else texts.send(sender, "set-ok", "npc" to npc.name, "property" to property, "value" to raw)
    }

    fun equip(sender: CommandSender, npc: NpcModel, args: Array<String>) {
        val slots = NpcSlot.values().joinToString(", ") { it.name.lowercase() }
        val slot = NpcSlot.byName(args.getOrNull(2) ?: "") ?: return texts.send(sender, "equip-usage", "slots" to slots)
        when (args.getOrNull(3)?.lowercase()) {
            "clear" -> {
                npcs.replace(npc.copy(equipment = npc.equipment - slot))
                texts.send(sender, "equip-cleared", "npc" to npc.name, "slot" to slot.name.lowercase())
            }
            "hand" -> {
                val player = playerOrNull(sender) ?: return
                val item = player.inventory.itemInMainHand
                if (item.type.isAir) return texts.send(sender, "equip-empty-hand")
                npcs.replace(npc.copy(equipment = npc.equipment + (slot to item.clone().also { it.amount = 1 })))
                texts.send(sender, "equip-set", "npc" to npc.name, "slot" to slot.name.lowercase(), "item" to item.type.name.lowercase())
            }
            else -> texts.send(sender, "equip-usage", "slots" to slots)
        }
    }

    fun glow(sender: CommandSender, npc: NpcModel, args: Array<String>) {
        val arg = args.getOrNull(2) ?: return texts.send(sender, "glow-usage", "colors" to GlowColor.values().joinToString(", ") { it.key })
        if (isClear(arg)) {
            npcs.replace(npc.copy(style = npc.style.copy(glow = null)))
            return texts.send(sender, "glow-off", "npc" to npc.name)
        }
        val color = GlowColor.byName(arg) ?: return texts.send(sender, "glow-usage", "colors" to GlowColor.values().joinToString(", ") { it.key })
        npcs.replace(npc.copy(style = npc.style.copy(glow = color), flags = npc.flags + NpcFlag.GLOWING))
        texts.send(sender, "glow-set", "npc" to npc.name, "color" to color.key)
    }

    fun pose(sender: CommandSender, npc: NpcModel, args: Array<String>) {
        val pose = NpcPose.byName(args.getOrNull(2) ?: "") ?: return texts.send(sender, "pose-usage", "poses" to NpcPose.values().joinToString(", ") { it.name.lowercase() })
        npcs.replace(npc.copy(style = npc.style.copy(pose = pose)))
        texts.send(sender, "pose-set", "npc" to npc.name, "pose" to pose.name.lowercase())
    }

    fun limb(sender: CommandSender, npc: NpcModel, args: Array<String>) {
        val parts = Limb.values().joinToString(", ") { it.name.lowercase() }
        if (npc.type != EntityTypes.ARMOR_STAND) return texts.send(sender, "armor-only")
        val limb = Limb.byName(args.getOrNull(2) ?: "") ?: return texts.send(sender, "limb-usage", "limbs" to parts)
        if (args.getOrNull(3).equals("reset", true)) {
            npcs.replace(npc.copy(style = npc.style.copy(limbs = npc.style.limbs - limb)))
            return texts.send(sender, "limb-set", "npc" to npc.name, "limb" to limb.name.lowercase(), "angle" to "0 0 0")
        }
        val old = npc.style.limbs[limb] ?: Angle()
        val x = number(sender, args.getOrNull(3) ?: return texts.send(sender, "limb-usage", "limbs" to parts), null, old.x.toDouble()) ?: return
        val y = number(sender, args.getOrNull(4) ?: "~", null, old.y.toDouble()) ?: return
        val z = number(sender, args.getOrNull(5) ?: "~", null, old.z.toDouble()) ?: return
        npcs.replace(npc.copy(style = npc.style.copy(limbs = npc.style.limbs + (limb to Angle(x.toFloat(), y.toFloat(), z.toFloat()))), flags = npc.flags + NpcFlag.ARMS))
        texts.send(sender, "limb-set", "npc" to npc.name, "limb" to limb.name.lowercase(), "angle" to "%.0f %.0f %.0f".format(x, y, z))
    }

    fun preset(sender: CommandSender, npc: NpcModel, args: Array<String>) {
        if (npc.type != EntityTypes.ARMOR_STAND) return texts.send(sender, "armor-only")
        val preset = PosePreset.byName(args.getOrNull(2) ?: "") ?: return texts.send(sender, "preset-usage", "presets" to PosePreset.values().joinToString(", ") { it.name.lowercase() })
        npcs.replace(npc.copy(style = npc.style.copy(limbs = preset.limbs), flags = if (preset.arms) npc.flags + NpcFlag.ARMS else npc.flags))
        texts.send(sender, "preset-set", "npc" to npc.name, "preset" to preset.name.lowercase())
    }

    private companion object {
        const val MAX_COOLDOWN = 5000L
    }
}
