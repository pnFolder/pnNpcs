package dev.inventorytype.npcs.api;

import dev.inventorytype.npcs.api.click.ClickFilter;
import dev.inventorytype.npcs.api.click.NpcClick;
import dev.inventorytype.npcs.api.model.LookMode;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Точка входа в API pnNpcs. Добавьте {@code depend: [pnNpcs]} (или {@code softdepend}) в plugin.yml.
 *
 * <pre>{@code
 * PnNpcs npcs = PnNpcs.get();
 * Npc guide = npcs.create(this, "guide", location)
 *         .type(EntityType.VILLAGER)
 *         .displayName("&bГид")
 *         .lookMode(LookMode.PERSONAL)
 *         .build();
 * guide.onRightClick(click -> click.getPlayer().sendMessage("Привет!"));
 * guide.onClick(ClickFilter.SHIFT_RIGHT, click -> click.getPlayer().sendMessage("Со Shift!"));
 *
 * // События pnLibrary (пакет dev.inventorytype.npcs.api.event): NpcClickEvent (можно запретить),
 * // NpcCreateEvent, NpcRemoveEvent, NpcUpdateEvent, NpcShowEvent, NpcHideEvent.
 * }</pre>
 */
public interface PnNpcs {

    /** Версия API. Растёт при несовместимых изменениях. */
    int API_VERSION = 1;

    /** Доступен ли API: плагин pnNpcs включён. */
    static boolean isAvailable() {
        return Bukkit.getServicesManager().getRegistration(PnNpcs.class) != null;
    }

    /**
     * Возвращает API.
     *
     * @throws IllegalStateException если pnNpcs не включён
     */
    static PnNpcs get() {
        RegisteredServiceProvider<PnNpcs> provider = Bukkit.getServicesManager().getRegistration(PnNpcs.class);
        if (provider == null) {
            throw new IllegalStateException("pnNpcs не включён: добавьте его в depend в plugin.yml");
        }
        return provider.getProvider();
    }

    int getApiVersion();

    /**
     * Начинает создание NPC. NPC принадлежит плагину {@code owner}: пока он не сохраняется,
     * он удаляется вместе с выключением этого плагина.
     */
    NpcBuilder create(Plugin owner, String name, Location location);

    /** Ищет NPC по имени или по началу id. */
    Optional<Npc> find(String nameOrId);

    Optional<Npc> byId(UUID id);

    List<Npc> all();

    /** NPC, созданные этим плагином. */
    List<Npc> ownedBy(Plugin owner);

    /** Ближайший к точке NPC в пределах радиуса. */
    Optional<Npc> nearest(Location location, double radius);

    /** NPC в радиусе, от ближайшего к дальнему. */
    List<Npc> nearby(Location location, double radius);

    /** NPC, на которого смотрит игрок (в пределах 12 блоков), если такой есть. */
    Optional<Npc> lookedAt(Player player);

    List<Npc> inWorld(World world);

    /** Есть ли NPC с таким именем. */
    boolean exists(String name);

    int count();

    /** Обработчик кликов по любым NPC (в том числе созданным другими плагинами). */
    Registration onClick(Consumer<NpcClick> handler);

    /** Удаляет все несохраняемые NPC плагина. Возвращает, сколько удалено. */
    int removeAll(Plugin owner);
}
