package dev.inventorytype.pnNpcs.command

import dev.inventorytype.pnNpcs.menu.NpcMenus
import dev.inventorytype.pnNpcs.npc.EditMode
import dev.inventorytype.pnNpcs.npc.NpcPlayers
import dev.inventorytype.pnNpcs.npc.NpcSummaries
import dev.inventorytype.pnNpcs.npc.Npcs
import dev.inventorytype.pnNpcs.skin.SkinLoader
import dev.inventorytype.pnNpcs.text.Texts
import java.util.UUID
import org.bukkit.command.Command
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player

/** Всё, что нужно группам команд: хранилище, тексты, помощники для чисел и игроков. */
class CommandContext(
    val npcs: Npcs,
    val texts: Texts,
    val skins: SkinLoader,
    val menus: NpcMenus,
    val players: NpcPlayers,
    val summaries: NpcSummaries,
    val editMode: EditMode,
)

/** База группы команд: общие поля и помощники. */
abstract class CommandGroup(context: CommandContext) {
    protected val npcs = context.npcs
    protected val texts = context.texts
    protected val skins = context.skins
    protected val menus = context.menus
    protected val players = context.players
    protected val summaries = context.summaries
    protected val editMode = context.editMode

    // `~` берёт значение у игрока, `~5` добавляет к текущему значению NPC.
    protected fun number(sender: CommandSender, text: String, here: Double?, current: Double): Double? {
        if (text == "~") return here ?: current
        if (text.startsWith("~")) {
            val delta = text.drop(1).toDoubleOrNull() ?: return invalid(sender, text)
            return current + delta
        }
        return text.toDoubleOrNull() ?: invalid(sender, text)
    }

    protected fun invalid(sender: CommandSender, text: String): Double? {
        texts.send(sender, "number-invalid", "value" to text)
        return null
    }

    protected fun isClear(raw: String) = raw.isEmpty() || raw.equals("off", true) || raw.equals("none", true) || raw.equals("reset", true)

    protected fun playerOrNull(sender: CommandSender): Player? =
        sender as? Player ?: run {
            texts.send(sender, "only-player")
            null
        }

    protected fun lookup(name: String): UUID? {
        val online = org.bukkit.Bukkit.getPlayerExact(name)
        if (online != null) return online.uniqueId
        // Только кэш: getOfflinePlayer(String) для незнакомого ника блокирует основной поток запросом в Mojang.
        val offline = org.bukkit.Bukkit.getOfflinePlayerIfCached(name) ?: return null
        return if (offline.hasPlayedBefore()) offline.uniqueId else null
    }
}
