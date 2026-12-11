package dev.inventorytype.pnNpcs.text

import org.bukkit.command.CommandSender
import org.pnfolder.pnlibrary.api.config.ConfigComment
import org.pnfolder.pnlibrary.api.config.ConfigDocument
import org.pnfolder.pnlibrary.api.config.ManagedConfig

/** Содержимое texts.yml: все сообщения и тексты меню. Цвета: `&#RRGGBB` и `&`-коды. */
class TextsFile(
    @ConfigComment("Сообщения и тексты меню. Плейсхолдеры в фигурных скобках. {prefix} подставляется сам.")
    var texts: ConfigDocument = ConfigDocument(DefaultTexts.build()),
)

/** Доступ к текстам по пути вида `messages.created` с подстановкой значений и цветами. */
class Texts(private val config: ManagedConfig<TextsFile>) {

    fun reload() {
        config.reload()
    }

    fun raw(path: String): String = config.get().texts.getString(path, "<$path>")

    fun text(path: String, vararg values: Pair<String, String>): String = Colors.color(fill(raw(path), values))

    fun lines(path: String, vararg values: Pair<String, String>): List<String> =
        config.get().texts.getStrings(path).map { Colors.color(fill(it, values)) }

    fun send(sender: CommandSender, path: String, vararg values: Pair<String, String>) {
        sender.sendMessage(text("messages.$path", *values))
    }

    fun sendLines(sender: CommandSender, path: String, vararg values: Pair<String, String>) {
        lines("messages.$path", *values).forEach(sender::sendMessage)
    }

    private fun fill(template: String, values: Array<out Pair<String, String>>): String {
        var result = template.replace("{prefix}", config.get().texts.getString("prefix", ""))
        values.forEach { (key, value) -> result = result.replace("{$key}", value) }
        return result
    }
}
