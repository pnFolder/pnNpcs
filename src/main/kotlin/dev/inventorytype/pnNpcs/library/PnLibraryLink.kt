package dev.inventorytype.pnNpcs.library

import org.bukkit.plugin.java.JavaPlugin
import org.pnfolder.pnlibrary.api.plugin.ModuleContext
import org.pnfolder.pnlibrary.api.plugin.ModuleId
import org.pnfolder.pnlibrary.api.plugin.PluginRegistration
import org.pnfolder.pnlibrary.api.runtime.PnLibraryProvider

/** Подключение pnNpcs к pnLibrary: проверка версии, регистрация плагина и модуля `main`. */
class PnLibraryLink private constructor(
    private val registration: PluginRegistration,
    val module: ModuleContext,
) : AutoCloseable {

    override fun close() {
        if (!registration.isClosed) registration.close()
    }

    companion object {
        const val MINIMUM_VERSION = "0.1.0-dev.10"

        fun connect(owner: JavaPlugin): PnLibraryLink {
            val library = PnLibraryProvider.get()
            check(library.isAtLeastVersion(MINIMUM_VERSION)) {
                "pnNpcs требует pnLibrary $MINIMUM_VERSION или новее, установлена ${library.version}"
            }
            val registration = library.plugins.register(owner)
            try {
                return PnLibraryLink(registration, registration.registerModule(ModuleId.of("main")))
            } catch (failure: RuntimeException) {
                registration.close()
                throw failure
            }
        }
    }
}
