package dev.inventorytype.pnNpcs.config

import org.pnfolder.pnlibrary.api.config.ConfigComment
import org.pnfolder.pnlibrary.api.config.ConfigKey
import org.pnfolder.pnlibrary.api.config.ConfigRange

/** Содержимое settings.yml. */
class NpcSettings(
    @ConfigKey("view-distance")
    @ConfigComment("С какого расстояния (в блоках) игрок видит NPC.")
    @ConfigRange(min = 8.0, max = 256.0)
    var viewDistance: Double = 48.0,

    @ConfigKey("look-range")
    @ConfigComment("На каком расстоянии NPC с включённым слежением поворачивается к игроку.")
    @ConfigRange(min = 1.0, max = 64.0)
    var lookRange: Double = 8.0,

    @ConfigKey("look-interval-ticks")
    @ConfigComment("Как часто NPC обновляет поворот к игроку, в тиках (20 тиков = 1 секунда).")
    @ConfigRange(min = 1.0, max = 40.0)
    var lookIntervalTicks: Int = 3,

    @ConfigKey("click-cooldown-millis")
    @ConfigComment("Минимальная пауза между кликами одного игрока по NPC, в миллисекундах.")
    @ConfigRange(min = 0.0, max = 5000.0)
    var clickCooldownMillis: Long = 250,

    @ConfigKey("tab-remove-delay-ticks")
    @ConfigComment("До 1.19.3 NPC-игрок убирается из списка игроков через это число тиков, когда скин уже загружен.")
    @ConfigRange(min = 1.0, max = 100.0)
    var tabRemoveDelayTicks: Int = 20,

    @ConfigKey("allow-console-actions")
    @ConfigComment("Разрешить действия «команда от консоли». Выключите, если не доверяете тем, кто настраивает NPC.")
    var allowConsoleActions: Boolean = true,
)
