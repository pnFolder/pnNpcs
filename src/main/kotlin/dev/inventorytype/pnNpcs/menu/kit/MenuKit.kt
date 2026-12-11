package dev.inventorytype.pnNpcs.menu.kit

import dev.inventorytype.pnNpcs.text.Texts
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.inventory.ClickType
import org.bukkit.inventory.ItemFlag
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.java.JavaPlugin
import org.pnfolder.pnlibrary.bukkit.inventory.Menu
import org.pnfolder.pnlibrary.bukkit.inventory.MenuBuilder
import org.pnfolder.pnlibrary.bukkit.inventory.MenuClick
import org.pnfolder.pnlibrary.bukkit.inventory.MenuService

/** Общие мелочи для всех меню: открытие, предметы с текстами из texts.yml, рамка. */
class MenuKit(val plugin: JavaPlugin, private val service: MenuService, val texts: Texts) {

    /** Открывает меню на следующем тике: безопасно вызывать прямо из обработчика клика. */
    fun open(player: Player, menu: Menu) {
        plugin.server.scheduler.runTask(plugin, Runnable {
            if (player.isOnline) service.open(plugin, player, menu)
        })
    }

    fun item(material: Material, path: String, vararg values: Pair<String, String>): ItemStack {
        val stack = ItemStack(material)
        val meta = stack.itemMeta ?: return stack
        meta.setDisplayName(texts.text("$path.name", *values))
        meta.lore = texts.lines("$path.lore", *values)
        meta.addItemFlags(*ItemFlag.values())
        stack.itemMeta = meta
        return stack
    }

    fun named(material: Material, name: String): ItemStack {
        val stack = ItemStack(material)
        val meta = stack.itemMeta ?: return stack
        meta.setDisplayName(name)
        meta.addItemFlags(*ItemFlag.values())
        stack.itemMeta = meta
        return stack
    }

    fun frame(builder: MenuBuilder): MenuBuilder = builder.border(named(Material.GRAY_STAINED_GLASS_PANE, " "))

    fun close(): ItemStack = item(Material.BARRIER, "gui.common.close")

    fun back(): ItemStack = item(Material.ARROW, "gui.common.back")

    /** Слоты для содержимого списка: 4 ряда по 7 внутри рамки шестирядного меню. */
    val listSlots: List<Int> = (1..4).flatMap { row -> (1..7).map { row * 9 + it } }

    fun pages(total: Int, size: Int): Int = maxOf(1, (total + size - 1) / size)

    fun nav(builder: MenuBuilder, page: Int, pages: Int, previous: () -> Unit, next: () -> Unit): MenuBuilder {
        val values = arrayOf("page" to (page + 1).toString(), "pages" to pages.toString())
        if (page > 0) builder.button(45, item(Material.ARROW, "gui.common.previous", *values)) { previous() }
        if (page + 1 < pages) builder.button(53, item(Material.ARROW, "gui.common.next", *values)) { next() }
        return builder
    }

    fun isRight(click: MenuClick): Boolean = click.click.isRightClick

    fun isDrop(click: MenuClick): Boolean = click.click == ClickType.DROP || click.click == ClickType.CONTROL_DROP

    /** Сдвиг по клику: ЛКМ плюс, ПКМ минус, Shift умножает шаг на `shiftFactor`. */
    fun delta(click: MenuClick, step: Double, shiftFactor: Double): Double {
        val sign = if (click.click.isRightClick) -1.0 else 1.0
        return sign * step * (if (click.click.isShiftClick) shiftFactor else 1.0)
    }

    /** Иконка по имени материала: на старых версиях нужного может не быть, тогда бумага. */
    fun material(name: String): Material = Material.matchMaterial(name) ?: Material.PAPER
}
