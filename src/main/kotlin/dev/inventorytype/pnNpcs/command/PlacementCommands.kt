package dev.inventorytype.pnNpcs.command

import dev.inventorytype.pnNpcs.model.NpcModel
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player

/** Точное положение и поворот. */
class PlacementCommands(context: CommandContext) : CommandGroup(context) {

    fun pos(sender: CommandSender, npc: NpcModel, args: Array<String>) {
        val player = sender as? Player
        if (args.size < 5) return texts.send(sender, "pos-usage")
        val x = number(sender, args[2], player?.location?.x, npc.x) ?: return
        val y = number(sender, args[3], player?.location?.y, npc.y) ?: return
        val z = number(sender, args[4], player?.location?.z, npc.z) ?: return
        val yaw = if (args.size > 5) number(sender, args[5], player?.location?.yaw?.toDouble(), npc.yaw.toDouble()) ?: return else npc.yaw.toDouble()
        val pitch = if (args.size > 6) number(sender, args[6], player?.location?.pitch?.toDouble(), npc.pitch.toDouble()) ?: return else npc.pitch.toDouble()
        val world = args.getOrNull(7) ?: npc.world
        npcs.replace(npc.copy(world = world, x = x, y = y, z = z, yaw = yaw.toFloat(), pitch = pitch.coerceIn(-90.0, 90.0).toFloat()))
        texts.send(
            sender, "pos-set", "npc" to npc.name, "world" to world, "x" to "%.2f".format(x), "y" to "%.2f".format(y),
            "z" to "%.2f".format(z), "yaw" to "%.0f".format(yaw), "pitch" to "%.0f".format(pitch),
        )
    }

    fun face(sender: CommandSender, npc: NpcModel) {
        val player = playerOrNull(sender) ?: return
        npcs.replace(players.facing(player, npc))
        texts.send(sender, "face-done", "npc" to npc.name)
    }
}
