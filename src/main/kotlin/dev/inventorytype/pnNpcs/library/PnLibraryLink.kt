package dev.inventorytype.pnNpcs.library

import org.bukkit.plugin.java.JavaPlugin
import org.pnfolder.pnlibrary.api.diagnostics.DiagnosticConfiguration
import org.pnfolder.pnlibrary.api.diagnostics.report.DiagnosticContainer
import org.pnfolder.pnlibrary.api.diagnostics.report.DiagnosticLevel
import org.pnfolder.pnlibrary.api.plugin.ModuleContext
import org.pnfolder.pnlibrary.api.plugin.ModuleId
import org.pnfolder.pnlibrary.api.plugin.PluginRegistration
import org.pnfolder.pnlibrary.api.runtime.PnLibrary
import org.pnfolder.pnlibrary.api.runtime.PnLibraryProvider
import java.util.concurrent.atomic.AtomicInteger
import java.util.function.Supplier

/**
 * Всё, что pnNpcs просит у pnLibrary, в одном месте: проверка версии, регистрация плагина и модуля `main`,
 * автообновление с GitHub, диагностика (`/pn debug pnNpcs`), метрики bStats и FastStats, строка о запуске.
 */
class PnLibraryLink private constructor(
    private val owner: JavaPlugin,
    private val library: PnLibrary,
    private val registration: PluginRegistration,
    val module: ModuleContext,
    private val stats: Stats,
) : AutoCloseable {

    /** Числа для графиков и диагностики. Плагин задаёт их, когда хранилище NPC уже создано. */
    class Stats {
        @Volatile var npcCount: () -> Int = { 0 }
        @Volatile var withActions: () -> Int = { 0 }
        @Volatile var withShop: () -> Int = { 0 }
        @Volatile var commonType: () -> String = { "none" }
        @Volatile var consoleActions: () -> Boolean = { true }
    }

    private val reported = AtomicInteger()

    /** Сообщает библиотеке о запуске: строка в консоли и состояние для диагностики. */
    fun started(npcCount: Int, packetEventsVersion: String, consoleActions: Boolean) {
        library.diagnostics.status(owner.name, "npcs", "READY", "NPC загружены", mapOf("count" to npcCount))
        library.diagnostics.status(owner.name, "packetevents", "CONNECTED", "PacketEvents $packetEventsVersion", emptyMap())
        val box = module.lifecycle.enabled()
            .ok("Конфигурация", "settings.yml, texts.yml, npcs.yml")
            .ok("NPC", "загружено: $npcCount")
            .ok("PacketEvents", packetEventsVersion)
            .ok("Автообновление", "GitHub pnFolder/pnNpcs, настраивается в pnLibrary")
            .ok("Метрики", "bStats $BSTATS_PROJECT_ID, FastStats")
            .ok("Диагностика", "/pn debug pnNpcs")
        if (consoleActions) box.warn("Команды от консоли", "включены: allow-console-actions в settings.yml")
        else box.skip("Команды от консоли", "выключены")
        box.show()
    }

    /** Записывает ошибку в диагностику библиотеки. */
    fun reportError(context: String, failure: Throwable, fields: Map<String, Any?> = emptyMap()) {
        reported.incrementAndGet()
        val code = context.uppercase().replace(Regex("[^A-Z0-9]+"), "_").trim('_').take(60).ifEmpty { "ERROR" }
        library.diagnostics.record(owner.name, DiagnosticLevel.ERROR, "runtime", "PNNPCS_$code", context, failure, fields)
    }

    override fun close() {
        if (!registration.isClosed) registration.close()
    }

    companion object {
        const val MINIMUM_VERSION = "0.1.0-dev.14"
        private const val BSTATS_PROJECT_ID = 35995
        private const val FASTSTATS_TOKEN = "2d29fe2aa3704fecb1f59fa9c8b28767"
        private const val REPOSITORY_OWNER = "pnFolder"
        private const val REPOSITORY_NAME = "pnNpcs"
        private const val API_VERSION = 3

        fun connect(owner: JavaPlugin, stats: Stats): PnLibraryLink {
            val library = PnLibraryProvider.get()
            check(library.isAtLeastVersion(MINIMUM_VERSION)) {
                "pnNpcs требует pnLibrary $MINIMUM_VERSION или новее, установлена ${library.version}"
            }
            val registration = library.plugins.register(owner)
            try {
                val module = registration.registerModule(ModuleId.of("main")) { setup ->
                    setup.metrics { metrics ->
                        metrics.bStats(BSTATS_PROJECT_ID).fastStats(FASTSTATS_TOKEN).charts { charts ->
                            charts.singleLineChart("npc_count") { stats.npcCount() }
                            charts.singleLineChart("npcs_with_actions") { stats.withActions() }
                            charts.singleLineChart("npcs_with_shop") { stats.withShop() }
                            charts.simplePie("common_npc_type") { stats.commonType() }
                            charts.simplePie("console_actions") { stats.consoleActions().toString() }
                        }
                    }
                    setup.diagnostics(owner.dataFolder.toPath(), DiagnosticContainer.builder("pnnpcs")
                        .snapshot(Supplier {
                            mapOf(
                                "version" to owner.description.version,
                                "npcs" to stats.npcCount(),
                                "npcsWithActions" to stats.withActions(),
                                "npcsWithShop" to stats.withShop(),
                                "consoleActions" to stats.consoleActions(),
                                "server" to owner.server.version,
                            )
                        })
                        .configuration("settings.yml")
                        .configuration("texts.yml")
                        .build())
                    // Автообновление: канал и автозагрузку выбирает администратор в pnLibrary.
                    setup.updates(REPOSITORY_OWNER, REPOSITORY_NAME) { updater -> updater.supportedApi(API_VERSION, API_VERSION) }
                }
                return PnLibraryLink(owner, library, registration, module, stats)
            } catch (failure: RuntimeException) {
                registration.close()
                throw failure
            }
        }
    }
}
