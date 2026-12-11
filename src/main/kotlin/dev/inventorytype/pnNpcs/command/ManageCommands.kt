package dev.inventorytype.pnNpcs.command

import dev.inventorytype.pnNpcs.model.NpcModel
import dev.inventorytype.pnNpcs.model.NpcTypes
import org.bukkit.command.CommandSender

/** Создание, список, поиск рядом, информация, перенос и переименование. */
class ManageCommands(context: CommandContext) : CommandGroup(context) {

    fun create(sender: CommandSender, args: Array<String>) {
        val player = playerOrNull(sender) ?: return
        if (args.size < 2) return texts.sendLines(sender, "help")
        val type = if (args.size > 2) NpcTypes.byName(args[2]) ?: return texts.send(sender, "type-unknown", "type" to args[2]) else null
        players.create(player, args[1], type)
    }

    fun list(sender: CommandSender) {
        val all = npcs.all()
        if (all.isEmpty()) return texts.send(sender, "list-empty")
        texts.send(sender, "list-header", "count" to all.size.toString())
        all.forEach {
            texts.send(
                sender, "list-line", "npc" to it.name, "type" to NpcTypes.nameOf(it.type), "world" to it.world,
                "x" to it.x.toInt().toString(), "y" to it.y.toInt().toString(), "z" to it.z.toInt().toString(),
            )
        }
    }

    fun near(sender: CommandSender, args: Array<String>) {
        val player = playerOrNull(sender) ?: return
        val radius = args.getOrNull(1)?.toDoubleOrNull() ?: DEFAULT_NEAR_RADIUS
        val found = players.nearby(player, radius)
        if (found.isEmpty()) return texts.send(sender, "near-empty")
        texts.send(sender, "near-header", "count" to found.size.toString())
        found.forEach { (npc, distance) ->
            texts.send(sender, "near-line", "npc" to npc.name, "type" to NpcTypes.nameOf(npc.type), "distance" to "%.1f".format(distance))
        }
    }

    fun editMode(sender: CommandSender) {
        val player = playerOrNull(sender) ?: return
        texts.send(sender, if (editMode.toggle(player.uniqueId)) "edit-mode-on" else "edit-mode-off")
    }

    fun info(sender: CommandSender, npc: NpcModel) {
        texts.sendLines(
            sender, "info", "npc" to npc.name, "id" to npc.npcId.toString(), "type" to NpcTypes.nameOf(npc.type),
            "world" to npc.world, "x" to "%.1f".format(npc.x), "y" to "%.1f".format(npc.y), "z" to "%.1f".format(npc.z),
            "skin" to texts.raw(if (npc.skin != null) "gui.values.skin-yes" else "gui.values.none"),
            "look" to summaries.look(npc), "visibility" to summaries.visibility(npc),
            "permission" to (npc.permission ?: texts.raw("gui.values.none")),
            "actions" to (npc.actions.size + npc.description.size).toString(),
        )
    }

    fun move(sender: CommandSender, npc: NpcModel) {
        val player = playerOrNull(sender) ?: return
        val here = player.location
        npcs.replace(npc.copy(world = here.world!!.name, x = here.x, y = here.y, z = here.z, yaw = here.yaw, pitch = here.pitch))
        texts.send(sender, "moved", "npc" to npc.name)
    }

    fun rename(sender: CommandSender, npc: NpcModel, args: Array<String>) {
        if (args.size < 3) return texts.sendLines(sender, "help")
        try {
            npcs.replace(npc.copy(name = args[2]))
            texts.send(sender, "renamed", "npc" to args[2])
        } catch (failure: IllegalArgumentException) {
            texts.send(sender, "name-taken", "npc" to args[2])
        }
    }

    private companion object {
        const val DEFAULT_NEAR_RADIUS = 32.0
    }
}
