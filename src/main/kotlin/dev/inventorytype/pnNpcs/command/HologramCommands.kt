package dev.inventorytype.pnNpcs.command

import dev.inventorytype.pnNpcs.model.NpcHologram
import dev.inventorytype.pnNpcs.model.NpcModel
import dev.inventorytype.pnNpcs.text.Colors
import org.bukkit.command.CommandSender

/** Голограмма над NPC: строки с цветами и смещение по высоте. */
class HologramCommands(context: CommandContext) : CommandGroup(context) {

    fun hologram(sender: CommandSender, npc: NpcModel, args: Array<String>) {
        val lines = npc.hologram.lines
        when (args.getOrNull(2)?.lowercase()) {
            "list" -> {
                if (lines.isEmpty()) return texts.send(sender, "hologram-empty", "npc" to npc.name)
                lines.forEachIndexed { i, line -> sender.sendMessage("§7${i + 1}. §r${Colors.color(line.ifEmpty { "§8(пустая строка)" })}") }
                sender.sendMessage("§7Смещение по высоте: §f${npc.hologram.offset}")
            }
            "add" -> {
                val text = lineText(args, 3) ?: return texts.send(sender, "hologram-usage")
                if (lines.size >= NpcHologram.MAX_LINES) return texts.send(sender, "hologram-limit", "max" to NpcHologram.MAX_LINES.toString())
                save(sender, npc, lines + text)
            }
            "insert" -> {
                val index = (args.getOrNull(3)?.toIntOrNull() ?: 0) - 1
                val text = lineText(args, 4) ?: return texts.send(sender, "hologram-usage")
                if (index !in 0..lines.size) return texts.send(sender, "hologram-usage")
                if (lines.size >= NpcHologram.MAX_LINES) return texts.send(sender, "hologram-limit", "max" to NpcHologram.MAX_LINES.toString())
                save(sender, npc, lines.toMutableList().also { it.add(index, text) })
            }
            "set" -> {
                val index = (args.getOrNull(3)?.toIntOrNull() ?: 0) - 1
                val text = lineText(args, 4) ?: return texts.send(sender, "hologram-usage")
                if (index !in lines.indices) return texts.send(sender, "hologram-usage")
                save(sender, npc, lines.mapIndexed { i, old -> if (i == index) text else old })
            }
            "remove" -> {
                val index = (args.getOrNull(3)?.toIntOrNull() ?: 0) - 1
                if (index !in lines.indices) return texts.send(sender, "hologram-usage")
                save(sender, npc, lines.filterIndexed { i, _ -> i != index })
            }
            "clear" -> save(sender, npc, emptyList())
            "offset" -> {
                val raw = args.getOrNull(3) ?: return texts.send(sender, "hologram-usage")
                val value = if (isClear(raw)) 0.0 else number(sender, raw, null, npc.hologram.offset) ?: return
                npcs.replace(npc.copy(hologram = npc.hologram.copy(offset = value.coerceIn(-NpcHologram.MAX_OFFSET, NpcHologram.MAX_OFFSET))))
                texts.send(sender, "hologram-offset", "npc" to npc.name, "offset" to value.toString())
            }
            else -> texts.send(sender, "hologram-usage")
        }
    }

    // Текст строки из остальных аргументов. `_` значит пустая строка (отступ между блоками текста).
    private fun lineText(args: Array<String>, from: Int): String? {
        if (args.size <= from) return null
        val text = args.drop(from).joinToString(" ")
        return if (text == "_") "" else text
    }

    private fun save(sender: CommandSender, npc: NpcModel, lines: List<String>) {
        npcs.replace(npc.copy(hologram = npc.hologram.copy(lines = lines)))
        texts.send(sender, "hologram-saved", "npc" to npc.name, "count" to lines.size.toString())
    }
}
