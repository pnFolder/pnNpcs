package dev.inventorytype.pnNpcs.command

import dev.inventorytype.pnNpcs.model.NpcAction
import dev.inventorytype.pnNpcs.model.NpcActionType
import dev.inventorytype.pnNpcs.model.NpcModel
import org.bukkit.command.CommandSender

/** Право на клик и действия по клику. */
class ClickCommands(context: CommandContext) : CommandGroup(context) {

    fun perm(sender: CommandSender, npc: NpcModel, args: Array<String>) {
        val permission = args.getOrNull(2)
        npcs.replace(npc.copy(permission = permission))
        if (permission == null) texts.send(sender, "perm-cleared", "npc" to npc.name)
        else texts.send(sender, "perm-set", "npc" to npc.name, "permission" to permission)
    }

    fun action(sender: CommandSender, npc: NpcModel, args: Array<String>) {
        val types = NpcActionType.values().joinToString(", ") { it.name.lowercase() }
        when (args.getOrNull(2)?.lowercase()) {
            "list" -> npc.actions.forEachIndexed { i, a -> sender.sendMessage("§7${i + 1}. §f${a.type} §8(${a.trigger.name.lowercase()}) » §f${a.value}") }
            "remove" -> {
                val index = (args.getOrNull(3)?.toIntOrNull() ?: 0) - 1
                if (index !in npc.actions.indices) return texts.send(sender, "action-usage")
                npcs.replace(npc.copy(actions = npc.actions.filterIndexed { i, _ -> i != index }))
                texts.send(sender, "action-removed", "index" to (index + 1).toString())
            }
            "add" -> {
                val type = NpcActionType.byName(args.getOrNull(3) ?: "") ?: return texts.send(sender, "action-invalid", "types" to types)
                if (args.size < 5) return texts.send(sender, "action-usage")
                npcs.replace(npc.copy(actions = npc.actions + NpcAction(type, args.drop(4).joinToString(" "))))
                texts.send(sender, "action-added", "action" to type.name, "npc" to npc.name)
            }
            else -> texts.send(sender, "action-usage")
        }
    }
}
