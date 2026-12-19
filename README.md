<img width="1672" height="941" alt="изображение" src="https://github.com/user-attachments/assets/f3467374-e3b3-4c87-8b8d-422ae740aae1" />

<img width="1024" height="1024" alt="изображение" src="https://github.com/user-attachments/assets/4e742c7d-aef2-4fd1-b2fa-3b428bf78be3" />



# OreMine Dimension

**OreMine Dimension** — мод для Minecraft на NeoForge, который добавляет в игру **Вектор-маяк**: карманный
маяк-телепорт, открывающий дорогу на **Марс** и **Луну**. Никаких порталов и «комнат с рудой»: маяк в руке,
25 минут на планете, гигантские кратеры с залежами руды — и обязательная эвакуация домой.

| | |
|---|---|
| Загрузчик | NeoForge |
| Версии игры | Minecraft **26.1 – 26.4.1** (под каждую ветку свой файл — см. [Поддерживаемые версии](#поддерживаемые-версии)) |
| Версия мода | 1.0.1 |
| Лицензия | GPL-3.0 |
| Репозиторий | https://github.com/dvytvs/OreMine-Dimension |

## Содержание

<img width="1920" height="1080" alt="изображение" src="https://github.com/user-attachments/assets/bc5a02e7-3e00-4b79-90d0-8706f6889fc2" />


* [Что добавляет мод](#что-добавляет-мод)
* [Поддерживаемые версии](#поддерживаемые-версии)
* [Как играть](#как-играть)
* [Крафт](#крафт)
* [Вектор-маяк: красный и синий](#вектор-маяк-красный-и-синий)
* [Марс](#марс)
* [Луна](#луна)
* [Таймер, предупреждения и откат](#таймер-предупреждения-и-откат)
* [Скриншоты](#скриншоты)
* [Установка](#установка)
* [FAQ](#faq)
* [Сборка из исходников](#сборка-из-исходников)
* [Как это устроено](#как-это-устроено)
* [Авторы и лицензия](#авторы-и-лицензия)
* [English](#-english)

## Что добавляет мод

* **Вектор-маяк** — новый предмет. Не ставится в мире, работает из рук: ПКМ открывает меню выбора планеты.
* **Измерение Марс** — жёлтое небо, слабая гравитация, огромные кратеры и каньоны, лавовые озёра.
  Руды: только древние обломки и незерская золотая руда.
* **Измерение Луна** — тёмное звёздное небо, ещё более слабая гравитация, кратеры и каньоны.
  Руды: алмазы, железо, золото, изумруды (по всей Луне) и уголь. Ни воды, ни лавы.
* **Экспедиция на 25 минут** с предупреждениями за 5 и за 3 минуты, таймером в ActionBar и
  принудительной эвакуацией.
* **Откат маяка** после возврата: 3 минуты за короткую вылазку и 10 минут, если задержался.
* Мобы на обеих планетах не спавнятся вообще — планеты только для добычи и исследования.
* Никаких OpenGL-вызовов и кастомных шейдеров: мод одинаково работает на OpenGL, на новом рендерере 26.2+
  и с VulkanMod.

  <img width="1920" height="1080" alt="изображение" src="https://github.com/user-attachments/assets/6f5275ce-7fd1-4a24-a431-2d594e937aa6" />


## Поддерживаемые версии

Мод собирается в нескольких вариантах из одного исходного кода. Это вынужденно: между 26.1 и 26.4 Mojang
переписывал и API генератора чанков, и GUI-рендер (`Screen.extractRenderState`, `GuiGraphicsExtractor`,
`ChunkGenerator.fillFromNoise → buildTerrain`), поэтому один jar физически не может работать на всех ветках
сразу. Берёшь файл под свою версию игры:

| Minecraft | NeoForge | Файл |
|---|---|---|
| 26.1 – 26.1.2 | 26.1.x | `oremine_dimension-mc26.1-1.0.1.jar` |
| 26.2 | 26.2.x | `oremine_dimension-mc26.2-1.0.1.jar` |
| 26.3 | 26.3.x | `oremine_dimension-mc26.3-1.0.1.jar` |
| 26.4 – 26.4.1+ | 26.4.x | `oremine_dimension-mc26.4-1.0.1.jar` |

Если файл не совпадает с версией игры, NeoForge честно напишет: `Mod oremine_dimension requires minecraft ...` —
просто возьми jar для своей ветки.

## Как играть

1. **Скрафти Вектор-маяк** (рецепт ниже) или возьми его в креативе — вкладка «Инструменты и полезное»
   (Tools & Utilities).
2. **Возьми маяк в руку и нажми ПКМ** — откроется меню с двумя кнопками: **Марс** и **Луна**.
3. Выбираешь планету — тебя телепортирует на случайную точку высадки (на безопасную площадку 3×3),
   а **маяк в инвентаре становится синим**.
4. На планете идёт таймер: 25 минут. В ActionBar над хотбаром видно, сколько осталось.
5. **ПКМ синим маяком** → «Вы точно хотите покинуть \[Марс / Луну\]?» → **Да** — возврат ровно в ту точку,
   откуда ты стартовал, маяк снова красный.
6. Если не вернуться самому — по истечении 25 минут сработает принудительная эвакуация.
7. После возврата маяк уходит на откат (3 или 10 минут, см. ниже). Пока идёт откат, при попытке улететь
   в чат пишется, сколько ждать.

Каждый новый полёт — новые координаты: точка высадки на планете сдвигается на **15 000–30 000 блоков**
от предыдущей. Первый полёт — в радиусе 6 000 блоков от нуля. Так что вокруг всегда нетронутая генерация.

## Крафт

Верстак 3×3, строго по сетке. В нижних углах — **обычные древние обломки** (не переплавленные в слитки).

| | | |
|:--:|:--:|:--:|
| Эндер-жемчуг | Незеритовая кирка | Эндер-жемчуг |
| Алмаз | Звезда Незера | Алмаз |
| Древние обломки | Плачущий обсидиан | Древние обломки |

```
  [Эндер-жемчуг]  [Незеритовая кирка]  [Эндер-жемчуг]
  [Алмаз]         [Звезда Незера]      [Алмаз]
  [Древний обломок] [Плачущий обсидиан] [Древний обломок]
```

ID предмета: `oremine_dimension:beacon_vector`

![Крафт Вектор-маяка](docs/img/craft.png)
<!-- ↑ docs/img/craft.png -->

## Вектор-маяк: красный и синий

Это **один предмет** с двумя состояниями (data-компонент `oremine_dimension:beacon_bound`):

* **красный** (компонента нет) — обычное состояние после крафта. ПКМ → меню выбора планеты;
* **синий** (компонент есть) — пока идёт экспедиция. ПКМ → окно подтверждения выхода.

Состояние переключает сервер в момент телепорта туда и обратно, поэтому цвет в инвентаре всегда совпадает
с тем, что происходит с игроком. В тултипе у синего маяка есть подсказка «Привязан к экспедиции».

![Вектор-маяк (красный)](docs/img/beacon_red.png)
<!-- ↑ docs/img/beacon_red.png -->

![Вектор-маяк (синий)](docs/img/beacon_blue.png)
<!-- ↑ docs/img/beacon_blue.png -->

## Марс

![Марс](docs/img/mars.png)
<!-- ↑ docs/img/mars.png -->

| | |
|---|---|
| Небо и туман | Песчано-жёлтые, облаков нет, время зафиксировано (вечный день) |
| Гравитация | −55 % (`minecraft:gravity`), прыжок выше, безопасное падение +12 блоков, урон от падения ×0.4 |
| Породы | Незерак, чернит, базальт — пластами, их видно в стенках кратеров |
| Рельеф | Кратеры трёх размеров (до ~160 блоков радиусом), глубокие извилистые каньоны |
| Лава | Ниже Y = 24 кратеры и каньоны залиты лавой, плюс ванильные лавовые источники |
| Мобы | Не спавнятся вообще |
| Руды | **Древние обломки** (около 30 блоков на чанк, в том числе на открытом воздухе) и **незерская золотая руда** (~40 на чанк). Алмазов и прочих руд нет |

## Луна

![Луна](docs/img/moon.png)
<!-- ↑ docs/img/moon.png -->

| | |
|---|---|
| Небо и туман | Тёмное космическое небо со звёздами, холодный серо-голубой туман |
| Гравитация | −72 %, прыжок заметно выше, безопасное падение +20 блоков, урон от падения ×0.2 |
| Породы | Камень, андезит, диорит, туф, гравий; ниже Y = 20 (в самых глубоких кратерах) — глубинный сланец |
| Рельеф | Те же огромные кратеры и открытые каньоны |
| Вода и лава | Нет вообще |
| Мобы | Не спавнятся |
| Руды | Алмазы, железо, золото, **изумруды по всей Луне** и уголь; в глубоком слое — `deepslate_*` варианты. Древних обломков нет |

## Таймер, предупреждения и откат

| Что происходит | Когда |
|---|---|
| Старт экспедиции | 25 минут (30 000 тиков) |
| «Внимание! До принудительной эвакуации осталось 5 минут!» | В чат + большим заголовком по центру + звук колокола |
| «Осталось 3 минуты до возврата в мир!» | То же самое, ещё раз |
| Таймер в ActionBar | `Марс \| 24:59` — всё время на планете |
| Принудительная эвакуация | 00:00 — возврат в точку старта, маяк краснеет |
| Откат 3 минуты | если пробыл на планете **5 минут и меньше** |
| Откат 10 минут | если пробыл **дольше 5 минут** (хоть на секунду) |

Пока идёт откат, при попытке улететь в чат пишется оставшееся время, например
«Вектор-маяк перезаряжается. Подождите 04:12 до следующего полёта.».

## Скриншоты

![Меню выбора планеты](docs/img/planet_menu.png)
<!-- ↑ docs/img/planet_menu.png -->

![Подтверждение выхода](docs/img/leave_confirm.png)
<!-- ↑ docs/img/leave_confirm.png -->

![Марс](docs/img/mars_wide.png)
<!-- ↑ docs/img/mars_wide.png -->

![Луна](docs/img/moon_wide.png)
<!-- ↑ docs/img/moon_wide.png -->

## Установка

1. Поставь **NeoForge** для своей версии игры (https://neoforged.net).
2. Положи в папку `mods` файл мода **для своей версии Minecraft** (таблица в разделе
   [Поддерживаемые версии](#поддерживаемые-версии)).
3. Запусти игру. Мод работает и в одиночной игре, и на сервере (клиент + сервер должны иметь одинаковый jar).

## FAQ

**Почему мод не запускается и пишет «requires minecraft 26.4.1 or above»?**
Взят jar не для той ветки. Для 26.3 нужен `...-mc26.3-1.0.1.jar`, для 26.1–26.1.2 — `...-mc26.1-1.0.1.jar` и т.д.

**Мобы правда не спавнятся?**
Да, на Марсе и Луне их нет совсем — ни враждебных, ни мирных. Планеты для добычи и исследования.

**Почему маяк не ставится в мире?**
Он и не должен: это карманный предмет, работает только из рук — ПКМ открывает меню.

**Можно ли поставить маяк на сервере для нескольких игроков?**
Да, у каждого игрока свои координаты высадки, таймер и откат — состояние хранится в данных игрока.

**А если умереть на планете?**
Экспедиция завершится, маяк снова станет красным, а откат — по общим правилам.

**Работает ли на Vulkan / VulkanMod?**
Да. В моде нет прямых вызовов OpenGL и кастомных шейдеров — только ванильные JSON-модели, иконки,
data-driven атрибуты среды и стандартный `GuiGraphicsExtractor` NeoForge.

**Где найти предмет в креативе?**
Вкладка «Инструменты и полезное» (Tools & Utilities), или командой
`/give @s oremine_dimension:beacon_vector`.

## Сборка из исходников

Нужны JDK 25 и интернет (Gradle сам скачает нужную версию Minecraft/NeoForge).

```bash
# собрать jar под конкретную ветку Minecraft
./gradlew build -PmcSeries=26.1     # → build/libs/oremine_dimension-mc26.1-1.0.1.jar
./gradlew build -PmcSeries=26.2     # → build/libs/oremine_dimension-mc26.2-1.0.1.jar
./gradlew build -PmcSeries=26.3     # → build/libs/oremine_dimension-mc26.3-1.0.1.jar
./gradlew build -PmcSeries=26.4     # → build/libs/oremine_dimension-mc26.4-1.0.1.jar (по умолчанию)

# запустить игру из исходников (использует выбранную ветку)
./gradlew runClient -PmcSeries=26.4
./gradlew runServer -PmcSeries=26.4
```

Иконки предмета пересобираются из `red.png` / `blue.png` в корне проекта, иконки планет — процедурно:

```bash
python3 tools/make_item_textures.py   # текстуры маяка 16×16 (нужен Pillow)
python3 tools/generate_textures.py    # иконки Марса и Луны для GUI
```

### Структура проекта

```
src/main/java/com/oreminedimension/          общий код для всех версий
    OreMineDimension.java                    главный класс мода
    ModItems.java, ModComponents.java        предмет и data-компонент beacon_bound
    BeaconVectorItem.java                    сам маяк (состояния, тултип)
    ModDimensions.java                       ключи измерений + регистрация генератора
    ModPayloads.java                         серверные пакеты (выбор планеты / выход)
    ExpeditionManager.java                   телепорт, таймер, откат, гравитация, переключение маяка
    ExpeditionEvents.java                    тик игрока + перехват ПКМ
    world/CraterTerrain.java                 математика рельефа, слои породы, лава, руды
src/versions/<26.1|26.2|26.3|26.4>/java/     тонкие адаптеры под конкретную ветку API
    world/CraterChunkGenerator.java          обёртка ChunkGenerator (fillFromNoise / buildTerrain)
    client/PlanetSelectScreen.java           GUI выбора планеты
    client/LeaveConfirmScreen.java           GUI подтверждения выхода
    client/PlanetButton.java                 кнопка с иконкой планеты
    client/ClientBeaconEvents.java           открытие GUI по ПКМ
src/main/resources/assets/…                  item-определение, модели, текстуры, языки
src/main/resources/data/…                    измерения, биомы, рецепт
```

Вся логика (рельеф, руды, экспедиция) лежит в `src/main` и одинакова для всех версий. В `src/versions`
только то, что реально поменялось в API между 26.1 и 26.4: способ отрисовки экранов и методы
`ChunkGenerator`.

### Как это устроено

* **Один предмет, два вида.** `BeaconVectorItem` + data-компонент `oremine_dimension:beacon_bound`.
  Компонента нет — красный, есть — синий. Модель выбирается item-определением
  (`assets/oremine_dimension/items/beacon_vector.json`, `minecraft:condition` + `minecraft:has_component`),
  так что это один и тот же стак, а не два предмета.
* **Сеть.** Два серверных payload'а: `planet_select` и `leave_planet`. Координаты, таймер, откат и
  переключение маяка — всё на сервере, клиент только рисует GUI.
* **Генератор.** Свой `ChunkGenerator` (`oremine_dimension:crater`): fbm-шум, кратеры по сетке ячеек
  (три масштаба), каньоны по нулевой линии шума, пласты породы с искажением, лавовые озёра и рудные жилы.
  Всё детерминировано (seed в JSON измерения), параметры — в `data/oremine_dimension/dimension/*.json`.
  Руды генерируются прямо в генераторе, а не ванильными фичами: формат ore-фич менялся между 26.2 и 26.3,
  а так данные одинаковые на всех версиях.
* **Атмосфера и гравитация.** Цвета неба/тумана, звёзды, частицы и запрет мобов — через ванильные
  data-driven атрибуты среды (`minecraft:visual/*`), без кода рендера. Гравитация — модификаторы атрибута
  `minecraft:gravity` игрока (плюс `safe_fall_distance`, `fall_damage_multiplier`, `jump_strength`),
  навешиваются при входе в измерение и снимаются при выходе.
* **Рендер.** Ни одного вызова OpenGL/GlStateManager, ни одного своего шейдера. GUI — стандартный
  `GuiGraphicsExtractor` (`fill`, `outline`, `blit`, `centeredText`) и ванильные `Button`.

## Авторы и лицензия

* **dvytvs** — https://github.com/dvytvs
* **Ilreqs** — https://github.com/Ilreqs
* Репозиторий: https://github.com/dvytvs/OreMine-Dimension
* Лицензия: **GPL-3.0-only** (файл `LICENSE` в корне и внутри jar)

### О разработке (честно)

Код мода написан с помощью ИИ — ассистентом в роли разработчика. Это не скрывается: дальше с модом
работали живые люди — собирали, запускали в игре, ловили баги, присылали правки и скриншоты.
Все игровые скриншоты в README сделаны людьми, а не сгенерированы.

Баги и предложения: https://github.com/dvytvs/OreMine-Dimension/issues

---

## 🇬🇧 English

**OreMine Dimension** is a NeoForge mod for Minecraft that adds the **Beacon Vector** — a pocket beacon
that opens the way to **Mars** and the **Moon**. No portals: a lantern in your hand, 25 minutes on a planet,
huge craters full of ore and a forced trip back home.

| | |
|---|---|
| Loader | NeoForge |
| Game versions | Minecraft **26.1 – 26.4.1** (one jar per branch, see below) |
| Mod version | 1.0.1 |
| License | GPL-3.0 |

### Supported versions

Minecraft changed its chunk generator API and GUI rendering between 26.1 and 26.4, so the mod is built as
several jars from the same source code. Pick the file matching your game version:

| Minecraft | NeoForge | File |
|---|---|---|
| 26.1 – 26.1.2 | 26.1.x | `oremine_dimension-mc26.1-1.0.1.jar` |
| 26.2 | 26.2.x | `oremine_dimension-mc26.2-1.0.1.jar` |
| 26.3 | 26.3.x | `oremine_dimension-mc26.3-1.0.1.jar` |
| 26.4 – 26.4.1+ | 26.4.x | `oremine_dimension-mc26.4-1.0.1.jar` |

### How to play

1. **Craft the Beacon Vector** (recipe below) or grab it from the creative *Tools & Utilities* tab.
2. **Hold it and right click** — the planet menu opens (Mars / Moon).
3. After the jump you land on a safe 3×3 platform and the **lantern in your inventory turns blue**.
4. A 25 minute timer starts; the ActionBar shows the time left.
5. **Right click the blue lantern** → "Are you sure you want to leave \[Mars / Moon\]?" → **Yes** puts you
   back exactly where you started and turns the lantern red again.
6. Or just wait: after 25 minutes you are evacuated automatically.
7. Returning puts the lantern on cooldown — 3 minutes after a trip of 5 minutes or less, 10 minutes otherwise.

Every flight lands you 15 000–30 000 blocks away from the previous landing spot on that planet
(the first flight is within 6 000 blocks of the origin), so the terrain around you is always fresh.

### Recipe

Crafting table 3×3, raw ancient debris in the bottom corners:

| | | |
|:--:|:--:|:--:|
| Ender Pearl | Netherite Pickaxe | Ender Pearl |
| Diamond | Nether Star | Diamond |
| Ancient Debris | Crying Obsidian | Ancient Debris |

Item ID: `oremine_dimension:beacon_vector`

### Mars

* Sandy yellow sky and fog, no clouds, eternal day, no mob spawning at all.
* Gravity −55 %, higher jumps, safe fall distance +12, fall damage ×0.4.
* Netherrack, blackstone and basalt in visible strata; craters up to ~160 blocks radius and deep canyons.
* Lava lakes below Y = 24 plus vanilla lava springs.
* Ores: **ancient debris** (~30 blocks per chunk, allowed to be exposed) and **nether gold ore** (~40 per
  chunk). Nothing else, no diamonds.

### Moon

* Dark starry sky, cold grey-blue fog, no water, no lava, no mob spawning.
* Gravity −72 %, safe fall distance +20, fall damage ×0.2.
* Stone, andesite, diorite, tuff, gravel; deepslate below Y = 20 in the deepest craters.
* Ores: diamond, iron, gold, emerald (everywhere on the Moon) and coal, switching to the `deepslate_*`
  variants in the deep layer. No ancient debris.

### Timer, warnings and cooldown

| Event | What happens |
|---|---|
| Start | 25 minutes (30 000 ticks) |
| 5 minutes left | Chat message + big title + bell sound |
| 3 minutes left | Same warning again |
| All the time | ActionBar countdown `Mars \| 24:59` |
| 00:00 | Forced evacuation home, the lantern turns red |
| Cooldown | 3 minutes after a trip of ≤ 5 minutes, 10 minutes otherwise |

Trying to fly during the cooldown prints the remaining time into the chat.

### Installation

1. Install **NeoForge** for your game version (https://neoforged.net).
2. Drop the mod jar **for your Minecraft version** into the `mods` folder.
3. Works in singleplayer and on servers (client and server need the same jar).

### FAQ

**The game says the mod "requires minecraft 26.4.1 or above"** — you took a jar for another branch,
see the table above.

**Do mobs really not spawn?** Correct, Mars and Moon have no natural mob spawning at all.

**Why can't the beacon be placed?** It is a pocket item and only works from the hand (right click).

**Vulkan / VulkanMod?** Yes. No raw OpenGL calls and no custom shaders — vanilla JSON models, icons,
data-driven environment attributes and the standard NeoForge `GuiGraphicsExtractor`.

**Creative tab** — Tools & Utilities, or `/give @s oremine_dimension:beacon_vector`.

### Building from source

```bash
./gradlew build -PmcSeries=26.1   # or 26.2 / 26.3 / 26.4 (default)
./gradlew runClient -PmcSeries=26.4
```

The shared code lives in `src/main`, the thin per-version adapters (`ChunkGenerator` and the GUI classes)
in `src/versions/<version>`.

### Authors and license

* **dvytvs** — https://github.com/dvytvs
* **Ilreqs** — https://github.com/Ilreqs
* Repository: https://github.com/dvytvs/OreMine-Dimension
* License: **GPL-3.0-only**

### About development

The mod code was written with the help of AI (a coding assistant), and we are upfront about it.
Afterwards the mod was built, run and tested by real people who reported bugs, requested fixes and
made the in-game screenshots.


