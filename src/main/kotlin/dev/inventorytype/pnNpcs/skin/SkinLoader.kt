package dev.inventorytype.pnNpcs.skin

import dev.inventorytype.pnNpcs.model.NpcSkin
import org.bukkit.plugin.java.JavaPlugin
import java.net.HttpURLConnection
import java.net.URL

/** Загружает скин игрока у Mojang в фоне и отдаёт результат в главном потоке. `null`, если не вышло. */
class SkinLoader(private val plugin: JavaPlugin) {

    fun load(playerName: String, then: (NpcSkin?) -> Unit) {
        plugin.server.scheduler.runTaskAsynchronously(plugin, Runnable {
            val skin = try {
                fetch(playerName)
            } catch (failure: Exception) {
                plugin.logger.warning("Скин $playerName не загрузился: ${failure.message}")
                null
            }
            plugin.server.scheduler.runTask(plugin, Runnable { then(skin) })
        })
    }

    private fun fetch(playerName: String): NpcSkin? {
        val id = ID.find(get("https://api.mojang.com/users/profiles/minecraft/$playerName") ?: return null)
            ?.groupValues?.get(1) ?: return null
        val profile = get("https://sessionserver.mojang.com/session/minecraft/profile/$id?unsigned=false") ?: return null
        val value = VALUE.find(profile)?.groupValues?.get(1) ?: return null
        val signature = SIGNATURE.find(profile)?.groupValues?.get(1) ?: return null
        return NpcSkin(value, signature)
    }

    private fun get(address: String): String? {
        val connection = URL(address).openConnection() as HttpURLConnection
        connection.connectTimeout = 5000
        connection.readTimeout = 5000
        if (connection.responseCode != 200) return null
        return connection.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
    }

    private companion object {
        val ID = Regex("\"id\"\\s*:\\s*\"([0-9a-fA-F]{32})\"")
        val VALUE = Regex("\"value\"\\s*:\\s*\"([^\"]+)\"")
        val SIGNATURE = Regex("\"signature\"\\s*:\\s*\"([^\"]+)\"")
    }
}
