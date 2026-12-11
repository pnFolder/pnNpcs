package dev.inventorytype.pnNpcs.npc

import dev.inventorytype.pnNpcs.config.NpcSettings
import dev.inventorytype.pnNpcs.model.LookMode
import dev.inventorytype.pnNpcs.model.NpcFlag
import dev.inventorytype.pnNpcs.model.NpcModel
import dev.inventorytype.pnNpcs.text.Texts

/** Короткие описания правил видимости и слежения для меню и команд. */
class NpcSummaries(private val texts: Texts, private val settings: NpcSettings) {

    fun modeName(mode: LookMode): String = texts.raw("gui.look.mode-names.${mode.name}")

    fun visibility(npc: NpcModel): String {
        if (!npc.has(NpcFlag.VISIBLE)) return texts.raw("gui.values.hidden")
        val v = npc.visibility
        val parts = mutableListOf("%.0f блоков".format(v.distance ?: settings.viewDistance))
        if (v.onlyFor.isNotEmpty()) parts.add("личный (${v.onlyFor.size})")
        if (v.hiddenFrom.isNotEmpty()) parts.add("скрыт от ${v.hiddenFrom.size}")
        if (v.permission != null) parts.add("право ${v.permission}")
        if (v.distanceRules.isNotEmpty()) parts.add("правил: ${v.distanceRules.size}")
        return parts.joinToString(", ")
    }

    fun look(npc: NpcModel): String {
        val l = npc.look
        if (l.mode == LookMode.OFF) return modeName(l.mode)
        val parts = mutableListOf(modeName(l.mode), "%.0f блоков".format(l.range ?: settings.lookRange))
        if (l.onlyFor.isNotEmpty()) parts.add("только за ${l.onlyFor.size}")
        if (l.permission != null) parts.add("право ${l.permission}")
        return parts.joinToString(", ")
    }

    fun rules(npc: NpcModel): String =
        npc.visibility.distanceRules.joinToString(", ") { "${it.permission}:${"%.0f".format(it.distance)}" }
            .ifEmpty { texts.raw("gui.values.none") }
}
