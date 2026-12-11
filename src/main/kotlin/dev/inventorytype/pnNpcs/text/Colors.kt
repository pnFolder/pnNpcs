package dev.inventorytype.pnNpcs.text

import org.bukkit.ChatColor

/** Превращает `&#RRGGBB` и `&`-коды в цвета Minecraft. Hex работает с 1.16. */
object Colors {

    private val HEX = Regex("&#([0-9a-fA-F]{6})")

    fun color(text: String): String {
        val hexed = HEX.replace(text) { match -> "§x" + match.groupValues[1].map { "§$it" }.joinToString("") }
        return ChatColor.translateAlternateColorCodes('&', hexed)
    }

    fun strip(text: String): String = ChatColor.stripColor(color(text)) ?: text
}
