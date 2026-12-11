package dev.inventorytype.npcs.api;

import dev.inventorytype.npcs.api.click.ClickFilter;
import dev.inventorytype.npcs.api.click.NpcClick;
import dev.inventorytype.npcs.api.model.LookMode;
import dev.inventorytype.npcs.api.model.NpcActionType;
import dev.inventorytype.npcs.api.model.NpcFlag;
import dev.inventorytype.npcs.api.model.NpcPose;
import org.bukkit.ChatColor;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import java.util.function.Consumer;

/**
 * Создание NPC. Получается из {@link PnNpcs#create}. Всё, кроме имени и места, необязательно.
 * Для всего, чего нет здесь, есть {@link #configure(Consumer)}: там доступен весь {@link Npc}.
 */
public interface NpcBuilder {

    /** Тип NPC. По умолчанию игрок. */
    NpcBuilder type(EntityType type);

    /** Скин по нику игрока (для NPC-игрока). */
    NpcBuilder skin(String playerName);

    NpcBuilder skin(String texture, String signature);

    NpcBuilder displayName(String name);

    NpcBuilder description(String... lines);

    /** Голограмма над NPC: строки сверху вниз, цвета {@code &a} и {@code &#RRGGBB}. */
    NpcBuilder hologram(String... lines);

    NpcBuilder flag(NpcFlag flag, boolean enabled);

    NpcBuilder glowColor(ChatColor color);

    NpcBuilder pose(NpcPose pose);

    NpcBuilder equipment(EquipmentSlot slot, ItemStack item);

    NpcBuilder lookMode(LookMode mode);

    NpcBuilder lookRange(double blocks);

    NpcBuilder viewDistance(double blocks);

    NpcBuilder viewPermission(String permission);

    /** Показывать NPC только этим игрокам. */
    NpcBuilder onlyFor(Player... players);

    NpcBuilder clickPermission(String permission);

    NpcBuilder cooldown(long millis);

    /** Включает торговлю с этим названием окна. */
    NpcBuilder shop(String title);

    NpcBuilder trade(ItemStack cost, ItemStack result);

    NpcBuilder trade(ItemStack cost1, ItemStack cost2, ItemStack result);

    /** Встроенное действие на любой клик. */
    NpcBuilder action(NpcActionType type, String value);

    NpcBuilder onClick(Consumer<NpcClick> handler);

    NpcBuilder onClick(ClickFilter filter, Consumer<NpcClick> handler);

    /** Любые другие настройки: выполняется сразу после создания. */
    NpcBuilder configure(Consumer<Npc> configurer);

    /**
     * Сохранять ли NPC в файл. По умолчанию {@code false}: NPC живёт до выключения сервера или
     * плагина-владельца. С {@code true} он переживает перезапуск, и его нужно получать через
     * {@link PnNpcs#find} или {@link #getOrCreate()}.
     */
    NpcBuilder persistent(boolean persistent);

    /**
     * Создаёт NPC.
     *
     * @throws IllegalArgumentException если NPC с таким именем уже есть
     */
    Npc build();

    /** Возвращает уже существующего NPC с таким именем или создаёт нового. */
    Npc getOrCreate();
}
