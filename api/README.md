# pnNpcs API

Java API для других плагинов. Kotlin и PacketEvents для него не нужны.

```kotlin
// build.gradle.kts
repositories { mavenLocal() }
dependencies { compileOnly("dev.inventorytype:pnnpcs-api:1.0.0") }
```

В `plugin.yml` вашего плагина: `depend: [pnNpcs]`.

## Быстрый старт

```java
PnNpcs npcs = PnNpcs.get();

Npc guide = npcs.create(this, "guide", location)
        .type(EntityType.VILLAGER)
        .displayName("&bГид")
        .lookMode(LookMode.PERSONAL)          // смотрит на каждого игрока
        .glowColor(ChatColor.AQUA)
        .viewDistance(40)
        .onClick(ClickFilter.RIGHT, c -> c.getPlayer().sendMessage("Привет!"))
        .onClick(ClickFilter.SHIFT_RIGHT, c -> c.getPlayer().sendMessage("Со Shift!"))
        .build();
```

## Какой был клик

```java
guide.onClick(click -> {
    ClickType type = click.getClickType();   // LEFT, RIGHT, SHIFT_LEFT, SHIFT_RIGHT
    click.isRightClick();  click.isLeftClick();  click.isSneaking();
    click.getPlayer();     click.getItemInHand(); click.getDistance();
});
```

Фильтры `ClickFilter`: `ANY, LEFT, RIGHT, PLAIN_LEFT, PLAIN_RIGHT, SHIFT_LEFT, SHIFT_RIGHT, SHIFT, NO_SHIFT`.
Любой обработчик возвращает `Registration` с `unregister()`. Обработчик на все NPC сервера: `PnNpcs.onClick(...)`.

## События (через pnLibrary)

Все события идут через нашу библиотеку, пакет `dev.inventorytype.npcs.api.event`. Подписка в вашем модуле:

```java
context.events().subscribe(NpcClickEvent.class, event -> {
    if (event.getClickType() == ClickType.SHIFT_RIGHT && !event.getPlayer().hasPermission("my.perm")) {
        event.setResult(ResultedEvent.ComponentResult.denied(Component.text("Нет права")));
    }
});
```

| Событие | Когда |
|---|---|
| `NpcClickEvent` | клик по NPC; `setResult(denied(причина))` запрещает клик, игрок увидит причину |
| `NpcCreateEvent`, `NpcRemoveEvent`, `NpcUpdateEvent` | создан, удалён, изменён |
| `NpcShowEvent`, `NpcHideEvent` | игрок начал или перестал видеть NPC |

Порядок при клике: `NpcClickEvent`, потом встроенные действия и торговля, потом обработчики из кода.
Модулю нужна pnLibrary (`compileOnly("io.github.pnfolder:pnlibrary-api:0.1.0-dev.14")`).

## Пакеты API

| Пакет | Что внутри |
|---|---|
| `api` | `PnNpcs`, `Npc`, `NpcBuilder`, `Registration` |
| `api.click` | `ClickType`, `ClickFilter`, `NpcClick` |
| `api.model` | `NpcFlag`, `LookMode`, `NpcPose`, `NpcLimb`, `NpcPosePreset`, `NpcActionType`, `NpcAnimation` |
| `api.event` | события pnLibrary |

## Что умеет `Npc`

- Внешность: тип, скин, флаги (гравитация, свечение, присед, огонь), имя над головой, цвет свечения, поза, повороты частей стойки, готовые позы, экипировка.
- Место: `teleport`, `faceTowards`, `walkTo(точка, блоков/сек, onArrive)`, `stopWalking`.
- Слежение: режим, дальность, право, «только за этими игроками», `lookAt(игрок, точка)` (виден только ему), `resetLook`.
- Видимость: дальность, право на просмотр, право-скрыватель, дальность по правам, `showOnlyTo`, `hideFrom`, `getViewers`, `isViewedBy`, `refresh`.
- Клики: право, пауза, обработчики по типу клика, встроенные действия `addAction` (сохраняются с NPC).
- Торговля: `setShopEnabled`, `addTrade`, `removeTrade`, `openShop(игрок)`.
- Анимации: `playAnimation(NpcAnimation)`.
- Свои данные: `setData / getData / removeData` (в памяти, исчезают с NPC).

## Поиск

`find`, `byId`, `all`, `ownedBy(плагин)`, `nearest`, `nearby`, `lookedAt(игрок)`, `inWorld`, `exists`, `count`.

## Жизнь NPC

- По умолчанию NPC из API не сохраняется в `npcs.yml`: он исчезает при выключении плагина-владельца или сервера.
- `persistent(true)` сохраняет его; после перезапуска берите его через `getOrCreate()`.
- Обработчики кликов, данные и ходьба живут в памяти: после перезапуска добавьте их заново.
- Если имя занято, `build()` бросает `IllegalArgumentException`; `getOrCreate()` вернёт существующего.
- Вызывайте API из основного потока сервера.
- Всё, чего нет в `NpcBuilder`, делается через `configure(npc -> ...)`.
