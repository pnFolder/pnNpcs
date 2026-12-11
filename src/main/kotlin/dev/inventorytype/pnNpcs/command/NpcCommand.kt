package dev.inventorytype.pnNpcs.command

import dev.inventorytype.pnNpcs.menu.NpcMenus
import dev.inventorytype.pnNpcs.model.GlowColor
import dev.inventorytype.pnNpcs.model.Limb
import dev.inventorytype.pnNpcs.model.LookMode
import dev.inventorytype.pnNpcs.model.NpcActionType
import dev.inventorytype.pnNpcs.model.NpcFlag
import dev.inventorytype.pnNpcs.model.NpcModel
import dev.inventorytype.pnNpcs.model.NpcPose
import dev.inventorytype.pnNpcs.model.NpcSlot
import dev.inventorytype.pnNpcs.model.NpcTypes
import dev.inventorytype.pnNpcs.model.PosePreset
import dev.inventorytype.pnNpcs.model.ShopTemplate
import dev.inventorytype.pnNpcs.npc.EditMode
import dev.inventorytype.pnNpcs.npc.NpcPlayers
import dev.inventorytype.pnNpcs.npc.NpcSummaries
import dev.inventorytype.pnNpcs.npc.Npcs
import dev.inventorytype.pnNpcs.skin.SkinLoader
import dev.inventorytype.pnNpcs.text.Texts
import org.bukkit.command.Command
import org.bukkit.command.CommandExecutor
import org.bukkit.command.CommandSender
import org.bukkit.command.TabCompleter
import org.bukkit.entity.Player

/** Команда `/npc`. Без аргументов открывает меню, остальное то же, что в меню, но текстом. Разбирает цель и раздаёт группам. */
class NpcCommand(
    private val npcs: Npcs,
    private val texts: Texts,
    skins: SkinLoader,
    private val menus: NpcMenus,
    private val players: NpcPlayers,
    summaries: NpcSummaries,
    editMode: EditMode,
    private val reload: () -> Unit,
) : CommandExecutor, TabCompleter {

    private val context = CommandContext(npcs, texts, skins, menus, players, summaries, editMode)
    private val manage = ManageCommands(context)
    private val appearance = AppearanceCommands(context)
    private val placement = PlacementCommands(context)
    private val audience = AudienceCommands(context)
    private val shop = ShopCommands(context)
    private val click = ClickCommands(context)
    private val hologram = HologramCommands(context)

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<String>): Boolean {
        if (args.isEmpty()) {
            val player = sender as? Player
            if (player != null) menus.open(player) else texts.sendLines(sender, "help")
            return true
        }
        when (args[0].lowercase()) {
            "menu" -> (sender as? Player)?.let(menus::open) ?: texts.send(sender, "only-player")
            "create" -> manage.create(sender, args)
            "remove" -> withNpc(sender, args) { npc -> npcs.remove(npc.npcId); texts.send(sender, "removed", "npc" to npc.name) }
            "list" -> manage.list(sender)
            "near" -> manage.near(sender, args)
            "editmode" -> manage.editMode(sender)
            "info" -> withNpc(sender, args) { manage.info(sender, it) }
            "move" -> withNpc(sender, args) { manage.move(sender, it) }
            "tp" -> withNpc(sender, args) { npc -> (sender as? Player)?.let { players.teleport(it, npc) } ?: texts.send(sender, "only-player") }
            "rename" -> withNpc(sender, args) { manage.rename(sender, it, args) }
            "skin" -> withNpc(sender, args) { appearance.skin(sender, it, args) }
            "type" -> withNpc(sender, args) { appearance.type(sender, it, args) }
            "types" -> texts.send(sender, "actions-types", "types" to NpcTypes.names().joinToString(", "))
            "desc" -> withNpc(sender, args) { appearance.desc(sender, it, args) }
            "look" -> withNpc(sender, args) { audience.look(sender, it, args) }
            "vis" -> withNpc(sender, args) { audience.vis(sender, it, args) }
            "glow" -> withNpc(sender, args) { appearance.glow(sender, it, args) }
            "pose" -> withNpc(sender, args) { appearance.pose(sender, it, args) }
            "limb" -> withNpc(sender, args) { appearance.limb(sender, it, args) }
            "preset" -> withNpc(sender, args) { appearance.preset(sender, it, args) }
            "shop" -> withNpc(sender, args) { shop.shop(sender, it, args) }
            "pos" -> withNpc(sender, args) { placement.pos(sender, it, args) }
            "face" -> withNpc(sender, args) { placement.face(sender, it) }
            "flag" -> withNpc(sender, args) { appearance.flag(sender, it, args) }
            "set" -> withNpc(sender, args) { appearance.set(sender, it, args) }
            "equip" -> withNpc(sender, args) { appearance.equip(sender, it, args) }
            "clone" -> withNpc(sender, args) { npc -> (sender as? Player)?.let { players.clone(it, npc, args.getOrNull(2)) } ?: texts.send(sender, "only-player") }
            "hologram", "holo" -> withNpc(sender, args) { hologram.hologram(sender, it, args) }
            "perm" -> withNpc(sender, args) { click.perm(sender, it, args) }
            "action" -> withNpc(sender, args) { click.action(sender, it, args) }
            "reload" -> { reload(); texts.send(sender, "reloaded") }
            else -> texts.sendLines(sender, "help")
        }
        return true
    }

    // Имя NPC, начало id, `@near` (ближайший) или `@look` (тот, на кого смотрит игрок).
    private fun withNpc(sender: CommandSender, args: Array<String>, then: (NpcModel) -> Unit) {
        if (args.size < 2) return texts.send(sender, "name-required")
        val npc = target(sender, args[1]) ?: return
        then(npc)
    }

    private fun target(sender: CommandSender, query: String): NpcModel? {
        val player = sender as? Player
        val special = when (query.lowercase()) {
            "@near" -> player?.let(players::nearest)
            "@look" -> player?.let(players::lookedAt)
            else -> null
        }
        if (special != null) return special
        if (query.startsWith("@")) {
            texts.send(sender, "no-target", "target" to query)
            return null
        }
        return npcs.find(query) ?: run {
            texts.send(sender, "not-found", "npc" to query)
            null
        }
    }

    override fun onTabComplete(sender: CommandSender, command: Command, alias: String, args: Array<String>): List<String> {
        val sub = args.getOrNull(0)?.lowercase()
        val options = when {
            args.size == 1 -> SUBCOMMANDS
            args.size == 2 && sub in NEEDS_NPC -> listOf("@near", "@look") + npcs.all().map { it.name }
            args.size == 3 -> thirdArgument(sub, args)
            args.size == 4 -> fourthArgument(sub, args)
            else -> emptyList()
        }
        return options.filter { it.startsWith(args.last(), ignoreCase = true) }
    }

    private fun thirdArgument(sub: String?, args: Array<String>): List<String> = when (sub) {
        "type", "create" -> NpcTypes.names()
        "action" -> listOf("add", "list", "remove", "set")
        "hologram", "holo" -> listOf("add", "insert", "set", "remove", "clear", "list", "offset")
        "shop" -> listOf("on", "off", "list", "clear", "add", "remove", "title", "template", "copy", "open")
        "glow" -> GlowColor.values().map { it.key } + "off"
        "pose" -> NpcPose.values().map { it.name.lowercase() }
        "limb" -> Limb.values().map { it.name.lowercase() }
        "preset" -> PosePreset.values().map { it.name.lowercase() }
        "flag" -> NpcFlag.values().map { it.name.lowercase() }
        "equip" -> NpcSlot.values().map { it.name.lowercase() }
        "set" -> listOf("displayname", "cooldown", "permission")
        "look" -> LookMode.values().map { it.name.lowercase() } + listOf("range", "permission", "only")
        "vis" -> listOf("info", "permission", "hide-permission", "distance", "rule", "only", "hide")
        else -> emptyList()
    }

    private fun fourthArgument(sub: String?, args: Array<String>): List<String> = when {
        sub == "flag" -> listOf("on", "off")
        sub == "shop" && args[2].equals("template", true) -> ShopTemplate.values().map { it.name.lowercase() }
        sub == "shop" && args[2].equals("copy", true) -> npcs.all().map { it.name }
        sub == "equip" -> listOf("hand", "clear")
        sub == "action" && args[2].equals("add", true) -> NpcActionType.values().map { it.name.lowercase() }
        sub == "look" && args[2].equals("only", true) -> listOf("add", "remove", "clear")
        sub == "vis" && args[2].lowercase() in setOf("only", "hide") -> listOf("add", "remove", "clear")
        sub == "vis" && args[2].equals("rule", true) -> listOf("add", "remove", "clear")
        else -> emptyList()
    }

    private fun playerOrNull(sender: CommandSender): Player? =
        sender as? Player ?: run {
            texts.send(sender, "only-player")
            null
        }

    private companion object {
        val SUBCOMMANDS = listOf(
            "menu", "create", "remove", "list", "near", "editmode", "info", "move", "tp", "rename", "skin", "type", "types",
            "desc", "look", "vis", "shop", "glow", "pose", "limb", "preset", "pos", "face", "flag", "set", "equip", "clone", "perm", "action", "hologram", "reload",
        )
        val NEEDS_NPC = setOf(
            "remove", "info", "move", "tp", "rename", "skin", "type", "desc", "look", "vis", "shop", "glow", "pose", "limb", "preset", "pos", "face", "flag",
            "set", "equip", "clone", "perm", "action", "hologram", "holo",
        )
    }
}
