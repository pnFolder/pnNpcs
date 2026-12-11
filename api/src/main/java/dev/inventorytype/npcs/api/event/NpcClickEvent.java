package dev.inventorytype.npcs.api.event;

import dev.inventorytype.npcs.api.Npc;
import dev.inventorytype.npcs.api.click.ClickType;
import dev.inventorytype.npcs.api.click.NpcClick;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.pnfolder.pnlibrary.api.events.ResultedEvent;
import org.pnfolder.pnlibrary.api.events.bus.DispatchMode;
import org.pnfolder.pnlibrary.api.events.bus.DispatchOnly;

/**
 * Игрок кликнул по NPC. Вызывается до встроенных действий, торговли и обработчиков кода.
 * Слушатель может запретить клик: {@code event.setResult(ComponentResult.denied(причина))}.
 * Причину игрок увидит в чате. Право на клик и пауза между кликами уже проверены.
 */
@DispatchOnly(DispatchMode.SYNC)
public class NpcClickEvent extends ResultedEvent<ResultedEvent.ComponentResult> {

    private final NpcClick click;
    private ComponentResult result = ComponentResult.allowed();

    public NpcClickEvent(NpcClick click) {
        this.click = click;
    }

    public NpcClick getClick() {
        return click;
    }

    public Npc getNpc() {
        return click.getNpc();
    }

    public Player getPlayer() {
        return click.getPlayer();
    }

    public ClickType getClickType() {
        return click.getClickType();
    }

    @NotNull
    @Override
    public ComponentResult getResult() {
        return result;
    }

    @Override
    public void setResult(@NotNull ComponentResult result) {
        this.result = result;
    }
}
