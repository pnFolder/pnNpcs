package dev.inventorytype.pnNpcs.menu.kit

import dev.inventorytype.pnNpcs.text.Colors
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.player.AsyncPlayerChatEvent
import org.bukkit.event.player.PlayerQuitEvent
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Ввод текста через чат. Меню закрывается, игрок пишет значение в чат, следующее сообщение
 * не уходит в общий чат, а попадает сюда. Слово «отмена» выходит из ввода.
 * Наковальня не подошла: результат в ней стоит уровень опыта, и без него клиент не даёт на него нажать.
 */
class TextInput(private val kit: MenuKit) : Listener {

    private class Pending(val onText: (String) -> Unit, val onCancel: () -> Unit)

    private val pending = ConcurrentHashMap<UUID, Pending>()

    init {
        kit.plugin.server.pluginManager.registerEvents(this, kit.plugin)
    }

    /** Спрашивает текст. `onCancel` вызывается при отмене (обычно возвращает игрока в меню). */
    fun ask(player: Player, titlePath: String, initial: String, onCancel: () -> Unit = {}, onText: (String) -> Unit) {
        pending[player.uniqueId] = Pending(onText, onCancel)
        kit.plugin.server.scheduler.runTask(kit.plugin, Runnable {
            player.closeInventory()
            // Закрытие меню не должно сбросить ввод.
            pending[player.uniqueId] ?: return@Runnable
            kit.texts.send(player, "input-prompt", "title" to Colors.strip(kit.texts.text(titlePath)), "current" to initial.ifBlank { "-" })
        })
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    fun onChat(event: AsyncPlayerChatEvent) {
        val waiting = pending.remove(event.player.uniqueId) ?: return
        event.isCancelled = true
        val text = event.message.trim()
        val player = event.player
        kit.plugin.server.scheduler.runTask(kit.plugin, Runnable {
            when {
                text.equals("отмена", ignoreCase = true) || text.equals("cancel", ignoreCase = true) -> {
                    kit.texts.send(player, "input-cancelled")
                    waiting.onCancel()
                }
                text.isEmpty() -> kit.texts.send(player, "input-empty")
                else -> waiting.onText(text)
            }
        })
    }

    @EventHandler
    fun onQuit(event: PlayerQuitEvent) {
        pending.remove(event.player.uniqueId)
    }
}
