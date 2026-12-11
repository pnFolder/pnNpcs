package dev.inventorytype.pnNpcs.command

import dev.inventorytype.pnNpcs.model.DistanceRule
import dev.inventorytype.pnNpcs.model.LookMode
import dev.inventorytype.pnNpcs.model.NpcModel
import java.util.UUID
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player

/** Слежение и видимость: кто видит NPC и за кем он следит. */
class AudienceCommands(context: CommandContext) : CommandGroup(context) {

    fun look(sender: CommandSender, npc: NpcModel, args: Array<String>) {
        val sub = args.getOrNull(2)?.lowercase()
        val raw = args.drop(3).joinToString(" ")
        val updated = when {
            sub == null -> npc.copy(look = npc.look.copy(mode = if (npc.look.mode == LookMode.OFF) LookMode.PERSONAL else LookMode.OFF))
            LookMode.byName(sub) != null -> npc.copy(look = npc.look.copy(mode = LookMode.byName(sub)!!))
            sub == "range" -> npc.copy(look = npc.look.copy(range = if (isClear(raw)) null else raw.toDoubleOrNull()?.coerceIn(1.0, 64.0) ?: return invalid(sender, raw).let { }))
            sub == "permission" || sub == "perm" -> npc.copy(look = npc.look.copy(permission = if (isClear(raw)) null else raw))
            sub == "only" -> npc.copy(look = npc.look.copy(onlyFor = playerSet(sender, npc, "look.only", npc.look.onlyFor, args, 3) ?: return))
            else -> return texts.send(sender, "look-usage")
        }
        npcs.replace(updated)
        texts.send(sender, "look-mode", "npc" to npc.name, "mode" to summaries.look(updated))
    }

    fun vis(sender: CommandSender, npc: NpcModel, args: Array<String>) {
        val v = npc.visibility
        val sub = args.getOrNull(2)?.lowercase() ?: return texts.send(sender, "vis-usage")
        val raw = args.drop(3).joinToString(" ")
        val updated = when (sub) {
            "info" -> return texts.send(sender, "set-ok", "npc" to npc.name, "property" to "visibility", "value" to summaries.visibility(npc))
            "permission", "perm" -> v.copy(permission = if (isClear(raw)) null else raw)
            "hide-permission", "hideperm" -> v.copy(hidePermission = if (isClear(raw)) null else raw)
            "distance" -> v.copy(distance = if (isClear(raw)) null else raw.toDoubleOrNull()?.coerceIn(8.0, 256.0) ?: return invalid(sender, raw).let { })
            "rule" -> v.copy(distanceRules = rule(sender, npc, args) ?: return)
            "only" -> v.copy(onlyFor = playerSet(sender, npc, "vis.only", v.onlyFor, args, 3) ?: return)
            "hide" -> v.copy(hiddenFrom = playerSet(sender, npc, "vis.hide", v.hiddenFrom, args, 3) ?: return)
            else -> return texts.send(sender, "vis-usage")
        }
        npcs.replace(npc.copy(visibility = updated))
        texts.send(sender, "set-ok", "npc" to npc.name, "property" to "visibility", "value" to summaries.visibility(npc.copy(visibility = updated)))
    }

    // rule add <право> <блоки> | remove <право> | clear
    fun rule(sender: CommandSender, npc: NpcModel, args: Array<String>): List<DistanceRule>? {
        val rules = npc.visibility.distanceRules
        return when (args.getOrNull(3)?.lowercase()) {
            "add" -> {
                val permission = args.getOrNull(4) ?: return null.also { texts.send(sender, "rule-invalid") }
                val distance = args.getOrNull(5)?.toDoubleOrNull() ?: return null.also { texts.send(sender, "rule-invalid") }
                texts.send(sender, "rule-added", "npc" to npc.name, "permission" to permission, "distance" to "%.0f".format(distance))
                rules.filter { it.permission != permission } + DistanceRule(permission, distance.coerceIn(8.0, 256.0))
            }
            "remove" -> {
                val permission = args.getOrNull(4) ?: return null.also { texts.send(sender, "rule-invalid") }
                texts.send(sender, "rule-removed", "npc" to npc.name, "permission" to permission)
                rules.filter { it.permission != permission }
            }
            "clear" -> {
                texts.send(sender, "rule-cleared", "npc" to npc.name)
                emptyList()
            }
            else -> null.also { texts.send(sender, "rule-invalid") }
        }
    }

    // add|remove [игрок] | clear. Без имени берётся сам отправитель.
    fun playerSet(sender: CommandSender, npc: NpcModel, list: String, current: Set<UUID>, args: Array<String>, at: Int): Set<UUID>? {
        val action = args.getOrNull(at)?.lowercase()
        if (action == "clear") {
            texts.send(sender, "player-cleared", "npc" to npc.name, "list" to list)
            return emptySet()
        }
        if (action != "add" && action != "remove") return null.also { texts.send(sender, "vis-usage") }
        val name = args.getOrNull(at + 1)
        val target = if (name == null) (sender as? Player)?.uniqueId else lookup(name)
        if (target == null) return null.also { texts.send(sender, "player-unknown", "player" to (name ?: "-")) }
        val shown = name ?: sender.name
        return if (action == "add") {
            texts.send(sender, "player-added", "npc" to npc.name, "list" to list, "player" to shown)
            current + target
        } else {
            texts.send(sender, "player-removed", "npc" to npc.name, "list" to list, "player" to shown)
            current - target
        }
    }
}
