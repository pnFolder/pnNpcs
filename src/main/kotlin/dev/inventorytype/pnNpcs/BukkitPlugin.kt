package dev.inventorytype.pnNpcs

import dev.inventorytype.npcs.api.PnNpcs
import dev.inventorytype.pnNpcs.api.NpcApi
import org.bukkit.plugin.ServicePriority
import com.github.retrooper.packetevents.PacketEvents
import dev.inventorytype.pnNpcs.action.NpcActionRunner
import dev.inventorytype.pnNpcs.command.NpcCommand
import dev.inventorytype.pnNpcs.config.NpcSettings
import dev.inventorytype.pnNpcs.menu.kit.MenuKit
import dev.inventorytype.pnNpcs.menu.NpcMenus
import dev.inventorytype.pnNpcs.npc.EditMode
import dev.inventorytype.pnNpcs.npc.NpcPlayers
import dev.inventorytype.pnNpcs.npc.NpcSummaries
import dev.inventorytype.pnNpcs.runtime.NpcGravity
import dev.inventorytype.pnNpcs.runtime.NpcLooks
import dev.inventorytype.pnNpcs.text.Texts
import dev.inventorytype.pnNpcs.text.TextsFile
import org.pnfolder.pnlibrary.api.runtime.PnLibraryProvider
import org.pnfolder.pnlibrary.bukkit.api.BukkitPlatform
import org.pnfolder.pnlibrary.api.platform.PlatformProvider
import java.util.function.Supplier
import dev.inventorytype.pnNpcs.event.NpcCreatedEvent
import dev.inventorytype.pnNpcs.event.NpcRemovedEvent
import dev.inventorytype.pnNpcs.event.NpcUpdatedEvent
import dev.inventorytype.pnNpcs.library.PnLibraryLink
import dev.inventorytype.pnNpcs.npc.NpcFile
import dev.inventorytype.pnNpcs.npc.Npcs
import dev.inventorytype.pnNpcs.runtime.NpcClicks
import dev.inventorytype.pnNpcs.packet.NpcPackets
import dev.inventorytype.pnNpcs.runtime.NpcViewers
import dev.inventorytype.pnNpcs.skin.SkinLoader
import org.bukkit.plugin.java.JavaPlugin
import org.pnfolder.pnlibrary.bukkit.bootstrap.PnLibraryBootstrap
import java.io.File
import java.util.logging.Level

class BukkitPlugin : JavaPlugin() {

    private var libraryReady = false
    private var library: PnLibraryLink? = null
    private val stats = PnLibraryLink.Stats()
    private var viewers: NpcViewers? = null
    private var clicks: NpcClicks? = null
    private var looks: NpcLooks? = null
    private var gravity: NpcGravity? = null
    private var apiLink: NpcApi? = null

    override fun onLoad() {
        libraryReady = try {
            PnLibraryBootstrap.ensureInstalled(this, PnLibraryLink.MINIMUM_VERSION)
        } catch (failure: Throwable) {
            logger.log(Level.SEVERE, "Не удалось подготовить pnLibrary", failure)
            false
        }
    }

    override fun onEnable() {
        if (!libraryReady) {
            logger.severe("pnLibrary не подготовлена: проверьте доступ к GitHub и ошибку выше.")
            server.pluginManager.disablePlugin(this)
            return
        }
        val link = try {
            PnLibraryLink.connect(this, stats)
        } catch (failure: Throwable) {
            logger.log(Level.SEVERE, "Не удалось подключиться к pnLibrary", failure)
            server.pluginManager.disablePlugin(this)
            return
        }
        library = link

        val file = NpcFile(File(dataFolder, "npcs.yml"), logger)
        val npcs = Npcs()
        stats.npcCount = { npcs.all().size }
        stats.withActions = { npcs.all().count { it.actions.isNotEmpty() } }
        stats.withShop = { npcs.all().count { it.shop.enabled } }
        stats.commonType = { npcs.all().groupingBy { it.type }.eachCount().maxByOrNull { it.value }?.key?.name?.toString() ?: "none" }
        file.load().forEach { npcs.add(it) }

        val settingsConfig = link.module.configs.yaml("settings.yml", NpcSettings::class.java, Supplier { NpcSettings() })
        val settings = settingsConfig.loadValue()
        stats.consoleActions = { settings.allowConsoleActions }
        val textsConfig = link.module.configs.yaml("texts.yml", TextsFile::class.java, Supplier { TextsFile() })
        textsConfig.loadValue()
        val texts = Texts(textsConfig)

        val skins = SkinLoader(this)
        val players = NpcPlayers(this, npcs, texts)
        val summaries = NpcSummaries(texts, settings)
        val editMode = EditMode()
        val menuService = PlatformProvider.of(PnLibraryProvider.get(), BukkitPlatform::class.java).menus
        val menus = NpcMenus(MenuKit(this, menuService, texts), npcs, skins, players, settings, summaries)

        val packets = NpcPackets(this, settings)
        val npcViewers = NpcViewers(this, npcs, packets, settings)
        val api = NpcApi(this, npcs, skins, packets, npcViewers, players)
        api.track(npcs.all())
        npcViewers.onShow = { player, id -> api.shown(player, id) }
        npcViewers.onHide = { player, id -> api.hidden(player, id) }
        apiLink = api
        val npcClicks = NpcClicks(this, npcs, packets, settings, NpcActionRunner(this, settings), texts, editMode, api::beforeClick, api::fire) { player, id ->
            menus.edit.open(player, id)
        }
        val npcLooks = NpcLooks(this, npcs, packets, npcViewers, settings)
        val npcGravity = NpcGravity(this, npcs, packets, npcViewers)
        viewers = npcViewers
        clicks = npcClicks
        looks = npcLooks
        gravity = npcGravity

        val events = link.module.events
        events.subscribe(NpcCreatedEvent::class.java) { logger.info("NPC создан: ${it.npcId}") }
        events.subscribe(NpcRemovedEvent::class.java) { logger.info("NPC удалён: ${it.npcId}") }
        events.subscribe(NpcCreatedEvent::class.java) { npcViewers.respawn(it.npcId); file.save(npcs.all()); api.created(it.npcId) }
        events.subscribe(NpcUpdatedEvent::class.java) { npcViewers.respawn(it.npcId); file.save(npcs.all()); api.updated(it.npcId) }
        events.subscribe(NpcRemovedEvent::class.java) { api.removed(it.npcId); npcViewers.hideEverywhere(it.npcId); file.save(npcs.all()) }

        PacketEvents.getAPI().eventManager.registerListener(npcClicks)
        server.pluginManager.registerEvents(npcViewers, this)
        server.pluginManager.registerEvents(api, this)
        server.servicesManager.register(PnNpcs::class.java, api, this, ServicePriority.Normal)
        npcViewers.start()
        npcLooks.start()
        npcGravity.start()

        val command = NpcCommand(npcs, texts, skins, menus, players, summaries, editMode) {
            settingsConfig.reload()
            texts.reload()
        }
        getCommand("npc")?.let {
            it.setExecutor(command)
            it.tabCompleter = command
        }
        link.started(npcs.all().size, PacketEvents.getAPI().version.toString(), settings.allowConsoleActions)
    }

    override fun onDisable() {
        looks?.close()
        looks = null
        apiLink?.close()
        apiLink = null
        gravity?.close()
        gravity = null
        viewers?.close()
        viewers = null
        clicks?.let { PacketEvents.getAPI().eventManager.unregisterListener(it) }
        clicks = null
        library?.close()
        library = null
    }
}
