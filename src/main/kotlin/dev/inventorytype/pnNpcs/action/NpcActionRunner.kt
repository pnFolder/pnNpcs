package dev.inventorytype.pnNpcs.action

import dev.inventorytype.pnNpcs.config.NpcSettings
import dev.inventorytype.pnNpcs.model.NpcAction
import dev.inventorytype.pnNpcs.model.NpcActionType
import dev.inventorytype.pnNpcs.model.NpcModel
import dev.inventorytype.pnNpcs.text.Colors
import net.md_5.bungee.api.ChatMessageType
import net.md_5.bungee.api.chat.TextComponent
import org.bukkit.entity.Player
import org.bukkit.plugin.java.JavaPlugin

/** Выполняет действия NPC для игрока. Вызывать только из главного потока. */
class NpcActionRunner(private val plugin: JavaPlugin, private val settings: NpcSettings) {

    fun run(player: Player, npc: NpcModel, right: Boolean) {
        npc.description.forEach { player.sendMessage(Colors.color(fill(it, player, npc))) }
        npc.actions.filter { allowed(it, player, right) }.forEach { action ->
            if (action.delayTicks > 0) {
                plugin.server.scheduler.runTaskLater(plugin, Runnable { if (player.isOnline) runOne(player, npc, action) }, action.delayTicks.toLong())
            } else {
                runOne(player, npc, action)
            }
        }
    }

    // Клик подходит, у игрока есть право, он в нужном мире.
    private fun allowed(action: NpcAction, player: Player, right: Boolean): Boolean {
        if (!action.trigger.matches(right, player.isSneaking)) return false
        if (action.permission != null && !player.hasPermission(action.permission)) return false
        return action.world == null || action.world.equals(player.world.name, ignoreCase = true)
    }

    private fun runOne(player: Player, npc: NpcModel, action: NpcAction) {
        val value = fill(action.value, player, npc)
        when (action.type) {
            NpcActionType.MESSAGE -> player.sendMessage(Colors.color(value))
            NpcActionType.TITLE -> title(player, value)
            NpcActionType.ACTIONBAR ->
                player.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent(Colors.color(value)))
            NpcActionType.SOUND -> sound(player, value)
            NpcActionType.PLAYER_COMMAND -> plugin.server.dispatchCommand(player, value.removePrefix("/"))
            NpcActionType.CONSOLE_COMMAND -> console(player, npc, value)
            NpcActionType.SERVER -> connect(player, value.trim())
        }
    }

    // Переход на другой сервер сети через канал BungeeCord (его понимают и BungeeCord, и Velocity).
    private fun connect(player: Player, server: String) {
        val bytes = java.io.ByteArrayOutputStream()
        java.io.DataOutputStream(bytes).apply { writeUTF("Connect"); writeUTF(server) }
        player.sendPluginMessage(plugin, CHANNEL, bytes.toByteArray())
    }

    init {
        plugin.server.messenger.registerOutgoingPluginChannel(plugin, CHANNEL)
    }

    private companion object {
        const val CHANNEL = "BungeeCord"
    }

    private fun console(player: Player, npc: NpcModel, command: String) {
        if (!settings.allowConsoleActions) {
            plugin.logger.warning("Команда от консоли у NPC ${npc.name} не выполнена: allow-console-actions выключено в settings.yml")
            return
        }
        val line = command.removePrefix("/")
        plugin.logger.info("NPC ${npc.name} выполняет от консоли для ${player.name}: $line")
        plugin.server.dispatchCommand(plugin.server.consoleSender, line)
    }

    private fun title(player: Player, value: String) {
        val parts = value.split('|', limit = 2)
        player.sendTitle(Colors.color(parts[0]), Colors.color(parts.getOrElse(1) { "" }), 10, 50, 15)
    }

    // Звук по ключу строкой: перечисление Sound на новых версиях изменилось, строка работает везде.
    private fun sound(player: Player, value: String) {
        val parts = value.split(',')
        val volume = parts.getOrNull(1)?.trim()?.toFloatOrNull() ?: 1f
        val pitch = parts.getOrNull(2)?.trim()?.toFloatOrNull() ?: 1f
        player.playSound(player.location, parts[0].trim(), volume, pitch)
    }

    private fun fill(text: String, player: Player, npc: NpcModel): String =
        text.replace("{player}", player.name).replace("{uuid}", player.uniqueId.toString()).replace("{npc}", npc.name)
            .replace("{world}", player.world.name).replace("{x}", player.location.blockX.toString())
            .replace("{y}", player.location.blockY.toString()).replace("{z}", player.location.blockZ.toString())
}
