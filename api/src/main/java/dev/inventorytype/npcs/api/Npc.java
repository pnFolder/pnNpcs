package dev.inventorytype.npcs.api;

import dev.inventorytype.npcs.api.click.ClickFilter;
import dev.inventorytype.npcs.api.click.ClickType;
import dev.inventorytype.npcs.api.click.NpcClick;
import dev.inventorytype.npcs.api.model.LookMode;
import dev.inventorytype.npcs.api.model.NpcActionType;
import dev.inventorytype.npcs.api.model.NpcAnimation;
import dev.inventorytype.npcs.api.model.NpcFlag;
import dev.inventorytype.npcs.api.model.NpcLimb;
import dev.inventorytype.npcs.api.model.NpcPose;
import dev.inventorytype.npcs.api.model.NpcPosePreset;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalLong;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Живая ссылка на NPC. Все изменения сразу применяются и показываются игрокам.
 * Если NPC удалён, {@link #isValid()} вернёт {@code false}, а изменения ничего не делают.
 * Вызывайте методы из основного потока сервера.
 */
public interface Npc {

    // ---------- Кто это ----------

    UUID getId();

    String getName();

    /** Переименовывает NPC. Возвращает {@code false}, если имя занято. */
    boolean rename(String name);

    /** Имя плагина-владельца или {@code null}, если NPC создан игроком или командой. */
    String getOwner();

    /** Существует ли NPC ещё. */
    boolean isValid();

    /** Сохраняется ли NPC в файл и переживает ли перезапуск. */
    boolean isPersistent();

    /** Удаляет NPC. */
    void remove();

    // ---------- Тип, внешность ----------

    /** Текущий тип или {@code null}, если в этой версии Bukkit такого типа нет. */
    EntityType getType();

    /** Меняет тип. Возвращает {@code false}, если такой тип NPC быть не может. */
    boolean setType(EntityType type);

    /** Скин по нику игрока. Загружается в фоне и применяется, когда готов. Только для NPC-игрока. */
    void setSkin(String playerName);

    /** Готовый скин: значение и подпись текстуры. */
    void setSkin(String texture, String signature);

    void clearSkin();

    boolean hasSkin();

    void setFlag(NpcFlag flag, boolean enabled);

    boolean hasFlag(NpcFlag flag);

    /** Все включённые флаги. */
    Set<NpcFlag> getFlags();

    /** Имя над головой моба. Цвета через {@code &} и {@code &#RRGGBB}. {@code null} убирает. */
    void setDisplayName(String name);

    String getDisplayName();

    /** Строки описания: показываются игроку в чате при клике. */
    List<String> getDescription();

    void setDescription(List<String> lines);

    /**
     * Голограмма над NPC: строки текста с цветами ({@code &a}, {@code &#RRGGBB}), сверху вниз. {@code {player}}
     * заменяется на ник того, кто смотрит. Пустая строка делает отступ.
     */
    List<String> getHologram();

    void setHologram(List<String> lines);

    /** Смещение голограммы по высоте в блоках (от -5 до 5), 0 по умолчанию. */
    double getHologramOffset();

    void setHologramOffset(double offset);

    /** Цвет контура свечения. Включает свечение. {@code null} убирает цвет. */
    void setGlowColor(ChatColor color);

    ChatColor getGlowColor();

    void setPose(NpcPose pose);

    NpcPose getPose();

    /** Поворот части тела стойки в градусах. Только для стойки для брони. */
    void setLimbAngle(NpcLimb limb, float x, float y, float z);

    /** Угол части тела: массив {x, y, z}. */
    float[] getLimbAngle(NpcLimb limb);

    void clearLimbs();

    /** Применяет готовую позу стойки. */
    void applyPreset(NpcPosePreset preset);

    /** Предмет в слоте или {@code null}. {@code null} при записи очищает слот. */
    ItemStack getEquipment(EquipmentSlot slot);

    void setEquipment(EquipmentSlot slot, ItemStack item);

    // ---------- Место и движение ----------

    /** Текущее положение или {@code null}, если мир не загружен. */
    Location getLocation();

    void teleport(Location location);

    /** Поворачивает NPC (насовсем) к точке. */
    void faceTowards(Location target);

    /**
     * Идёт к точке по прямой с заданной скоростью (блоков в секунду), потом закрепляется там.
     * Новый вызов или {@link #teleport} отменяет прошлую ходьбу.
     *
     * @param onArrive что выполнить на месте, может быть {@code null}
     */
    void walkTo(Location target, double blocksPerSecond, Runnable onArrive);

    boolean isWalking();

    /** Останавливает ходьбу там, где NPC сейчас. */
    void stopWalking();

    // ---------- Слежение ----------

    void setLookMode(LookMode mode);

    LookMode getLookMode();

    /** Дальность слежения. Пусто: берётся из settings.yml. */
    OptionalDouble getLookRange();

    void setLookRange(double blocks);

    void resetLookRange();

    /** Следит только за игроками с этим правом. {@code null} снимает ограничение. */
    void setLookPermission(String permission);

    /** Следит только за этими игроками. Пустой список снимает ограничение. */
    void lookOnlyAt(Player... players);

    /** Разворачивает NPC к точке только для одного игрока, пока слежение не вернёт его назад. */
    void lookAt(Player viewer, Location target);

    /** Разворачивает NPC к точке для всех, кто его видит. */
    void lookAt(Location target);

    /** Возвращает исходный поворот всем, кто его видит. */
    void resetLook();

    // ---------- Видимость ----------

    /** Дальность видимости. Пусто: берётся из settings.yml. */
    OptionalDouble getViewDistance();

    void setViewDistance(double blocks);

    void resetViewDistance();

    /** Без этого права NPC игроку не виден. {@code null} убирает ограничение. */
    void setViewPermission(String permission);

    String getViewPermission();

    /** С этим правом NPC игроку не виден. {@code null} убирает. */
    void setHidePermission(String permission);

    /** Игроки с правом видят NPC на этой дальности (например, vip: 30 блоков). */
    void setViewDistanceForPermission(String permission, double blocks);

    void clearViewDistanceRules();

    /** Показывать NPC только этим игрокам. Остальные его не видят. */
    void showOnlyTo(Player... players);

    /** Скрыть NPC от этих игроков. */
    void hideFrom(Player... players);

    /** Сбрасывает списки «только для» и «скрыть от». */
    void clearAudience();

    /** Видит ли игрок NPC сейчас по-настоящему (NPC показан у него на экране). */
    boolean isViewedBy(Player player);

    /** Игроки, у которых NPC сейчас на экране. */
    List<Player> getViewers();

    /** Показывает NPC заново всем, кто его видит. */
    void refresh();

    // ---------- Клики ----------

    /** Без этого права клик по NPC ничего не делает. {@code null} убирает ограничение. */
    void setClickPermission(String permission);

    String getClickPermission();

    /** Пауза между кликами одного игрока в миллисекундах. Пусто: берётся из settings.yml. */
    OptionalLong getCooldown();

    void setCooldown(long millis);

    void resetCooldown();

    /** Обработчик любого клика. Можно добавить несколько. Исчезает вместе с NPC. */
    Registration onClick(Consumer<NpcClick> handler);

    /** Обработчик только на подходящие клики. */
    Registration onClick(ClickFilter filter, Consumer<NpcClick> handler);

    default Registration onLeftClick(Consumer<NpcClick> handler) {
        return onClick(ClickFilter.LEFT, handler);
    }

    default Registration onRightClick(Consumer<NpcClick> handler) {
        return onClick(ClickFilter.RIGHT, handler);
    }

    /** Клик с зажатым Shift любой кнопкой. */
    default Registration onShiftClick(Consumer<NpcClick> handler) {
        return onClick(ClickFilter.SHIFT, handler);
    }

    void clearClickHandlers();

    /** Встроенное действие на любой клик. Сохраняется вместе с NPC. */
    void addAction(NpcActionType type, String value);

    /** Встроенное действие только на один тип клика. */
    void addAction(NpcActionType type, String value, ClickType only);

    void clearActions();

    int getActionCount();

    // ---------- Торговля ----------

    boolean isShopEnabled();

    /** Включает торговлю: клик открывает окно торговли, как у жителя. */
    void setShopEnabled(boolean enabled);

    void setShopTitle(String title);

    /** Добавляет сделку: игрок отдаёт {@code cost}, получает {@code result}. */
    void addTrade(ItemStack cost, ItemStack result);

    /** Добавляет сделку с двумя ценами. {@code cost2} может быть {@code null}. */
    void addTrade(ItemStack cost1, ItemStack cost2, ItemStack result);

    /** Удаляет сделку по номеру (с нуля). */
    void removeTrade(int index);

    void clearTrades();

    int getTradeCount();

    /** Открывает игроку окно торговли этого NPC, не дожидаясь клика. */
    void openShop(Player player);

    // ---------- Анимации и данные ----------

    /** Проигрывает анимацию всем, кто видит NPC. */
    void playAnimation(NpcAnimation animation);

    void playAnimation(Player viewer, NpcAnimation animation);

    /** Свои данные плагина, привязанные к NPC. Хранятся в памяти и исчезают с NPC. */
    void setData(String key, Object value);

    Object getData(String key);

    void removeData(String key);
}
