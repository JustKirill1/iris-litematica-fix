# Iris Litematica Shader Fix

Client-side Fabric-аддон для Minecraft **26.4 / 26.4.1**, устраняющий пропадание и поломку
рендера схем Litematica при включённом шейдерпаке Iris.

Не является официальным проектом Iris или Litematica; авторство этих модов не затрагивается.

## Проблема

При активном шейдерпаке Iris рисует террейн (и пайплайны, назначенные на его программы)
в расширенном вершинном формате `IrisVertexFormats.TERRAIN` (52 байта на вершину) вместо
ванильного `BLOCK` (28 байт). `BufferBuilder` переключается на расширенный формат только при
одновременном выполнении условий:

- `Iris.isPackInUseQuick()` — шейдерпак включён;
- `ImmediateState.isRenderingLevel == true` (`net.irisshaders.iris.mixin.vertices.MixinBufferBuilder#iris$extendFormat`).

В Iris 1.12.5 (`iris-fabric-1.12.5+mc26.4.1`) флаг `isRenderingLevel` выставляется **только**
в `LevelRenderer.render` (HEAD) и сбрасывается в RETURN (`net.irisshaders.iris.mixin.vertices.immediate.MixinLevelRenderer`).

Litematica 0.30.2 строит меши схем **раньше** — внутри `LevelExtractor.extract(...)`:
её `MixinLevelExtractor` вызывает `LitematicaRenderer.piecewisePrepare/piecewiseUpdate`, а
`ChunkRenderDispatcherLitematica` синхронно строит чанки в `LevelExtractor.extract` (отдельного
потока там нет). В этот момент `isRenderingLevel == false`, поэтому буферы схем создаются в
формате `BLOCK` (28 байт), а рисуются пайплайнами `LitematicaPipelines.LEGACY_*`, которые
`Litematica compat IrisCompat.registerPipelines()` назначил на программы Iris
(`IrisApi.assignPipeline` → `ShaderKey.TERRAIN_SOLID/CUTOUT/TRANSLUCENT`). В результате GPU
читает вершины с неверным шагом: блоки схемы не видны, появляются чёрные полосы/артефакты.

Вторая часть той же проблемы: в Iris 1.12.5 флаг остаётся `true` для модов, рисующих в
`LevelRenderer.render` RETURN с меньшим приоритетом миксина, чем у Iris (например, world-last
рендер MaLiLib / MiniHUD): они получают расширенный формат пайплайна при ванильных буферах.

Это подтверждается двумя открытыми upstream-PR Iris:

- [IrisShaders/Iris#3425](https://github.com/IrisShaders/Iris/pull/3425) — `fix: scope isRenderingLevel to level extraction and rendering state`
- [IrisShaders/Iris#3578](https://github.com/IrisShaders/Iris/pull/3578) — порт #3425 на ветку `26.4` (на 27.12.2026 ещё не влит; в релизе 1.12.5 баг воспроизводится)

## Мыльные текстуры блоков схемы (1.1.0)

После исправления формата вершины схемы видны, но их текстуры выглядят размытыми (билинейное
размытие вместо пиксельной графики). Причина — сэмплер:

- `Litematica 0.30.2` (`WorldRendererSchematic.getGpuSampler()`) привязывает к `Sampler0` свой
  сэмплер `LINEAR/LINEAR`. Её собственный шейдер `litematica:core/legacy_terrain` вызывает
  `sampleNearest(...)` и вручную прижимает UV к центрам текселей, поэтому LINEAR ему не мешает.
- При включённом шейдерпаке Iris подменяет программу пайплайна схемы на terrain-шейдер пака
  (`ShaderKey.TERRAIN_SOLID/CUTOUT/TRANSLUCENT`, см. `IrisApi.assignPipeline`). Тот сэмплирует
  атлас обычным `texture(...)`/`textureAF(...)` — и LINEAR-фильтрация даёт билинейное размытие.
- Обычный террейн при этом чёткий: Sodium создаёт свой `chunkLayerSampler` с
  `FilterMode.NEAREST` (`SodiumOptions.QualitySettings.pixelFilteringMode`, по умолчанию `NEAREST`).

Фикс: `mixin/WorldRendererSchematicMixin.java` при активном шейдерпаке возвращает из
`getGpuSampler()` кэшированный `SamplerCache.getClampToEdge(FilterMode.NEAREST)` (NEAREST и для
min, и для mag; мип-уровни по-прежнему выбираются GPU). С выключенными шейдерами поведение
Litematica не меняется.

## Что делает аддон

Аддон не патчит jar Iris/Litematica и не бандлит чужие классы; это три миксина:

1. `mixin/LevelExtractorMixin.java` — оборачивает `LevelExtractor.extract(DeltaTracker, Camera, float)`
   через MixinExtras `@WrapMethod`: сохраняет прежнее значение `ImmediateState.isRenderingLevel`,
   ставит `true` на время извлечения кадра и восстанавливает в `finally`. Все буферы, построенные
   во время извлечения (меши схем Litematica, глифы и т.п.), получают тот же формат, с которым
   их потом читает шейдер Iris.
2. `mixin/IrisRenderingPipelineMixin.java` — в `IrisRenderingPipeline.finalizeLevelRendering()`
   (RETURN) сбрасывает `isRenderingLevel = false`, чтобы моды, рисующие в `LevelRenderer.render`
   RETURN (MaLiLib world-last, MiniHUD), работали в ванильном формате, как и задумано.
3. `mixin/WorldRendererSchematicMixin.java` — подменяет сэмплер `Sampler0` схемы на `NEAREST`,
   пока активен шейдерпак Iris (см. раздел выше).

Поведение без шейдерпака не меняется: `MixinBufferBuilder` проверяет `Iris.isPackInUseQuick()`,
поэтому при выключенных шейдерах флаг ни на что не влияет. При переключении шейдеров Iris сам
пересоздаёт пайплайн и вызывает `levelExtractor.allChanged()`, Litematica перестраивает меши
(её миксин на `allChanged`) — переключение «выкл → вкл → выкл» работает без дополнительных
костылей.

Почему не нужны правки в Litematica/MaLiLib:

- `Litematica 0.30.2` уже корректно регистрирует свои пайплайны в `IrisCompat.registerPipelines()`;
- `ShaderKey.findBestMatch` в Iris 1.12.5 исключает `Patch.SODIUM`, поэтому прозрачные пайплайны
  Litematica попадают на `TERRAIN_TRANSLUCENT`, а не на `SODIUM_TERRAIN_TRANSLUCENT`;
- `MaLiLib 0.31.1` уже содержит фикс #192 (debug-line пайплайны → `IrisProgram.BASIC`).

## Требования

- Minecraft 26.4 / 26.4.1, Fabric Loader 0.20.1+
- Iris 1.12.3+ (серия 1.12.x; `fabric.mod.json` ограничивает `<1.13`, т.к. аддон трогает
  внутренности Iris 1.12.x)
- Litematica 0.30.x (для неё аддон и нужен)
- Sodium ставится вместе с Iris; аддон от него не зависит

## Сборка

Нужен JDK 25 и Gradle 9.x (в этом окружении уже лежат в соседнем проекте):

```powershell
$env:JAVA_HOME = "C:\Users\KMokhov\Desktop\инцидент\minecraft_web_console\tools\jdk-25.0.5+8"
& "C:\Users\KMokhov\Desktop\инцидент\minecraft_web_console\tools\gradle-9.9.4\bin\gradle.bat" build
# Готовый jar: build/libs/iris_litematica_fix-1.1.0.jar
```

`iris` (`iris-fabric-1.12.5+mc26.4.1`) и `litematica` (`litematica-fabric-26.4.1-0.30.2`)
подтягиваются только как `compileOnly` с Modrinth Maven, в jar аддона не попадают.

## Установка

Положить `iris_litematica_fix-1.1.0.jar` в клиентскую папку `mods/` рядом с Iris, Sodium,
Litematica и MaLiLib. Серверу аддон не нужен (только `environment: client`).

## Проверка

- Сборка проходит (`gradle build`), в jar только классы аддона, `fabric.mod.json` и
  `iris_litematica_fix.mixins.json`.
- Цели миксинов проверены по байткоду релизных jar:
  `LevelExtractor.extract(DeltaTracker, Camera, float)V` есть в Minecraft 26.4.1;
  `ImmediateState.isRenderingLevel` и `IrisRenderingPipeline.finalizeLevelRendering()V` есть в
  `iris-fabric-1.12.5+mc26.4.1.jar`; `public GpuSampler getGpuSampler()` есть в
  `litematica-fabric-0.30.2.jar`.
- **В игре с шейдерпаком аддон не запускался** (в этом окружении нет клиента с GPU): перед
  использованием проверьте на клиенте со схемой Litematica и включёнными шейдерами, что призрачные
  блоки видны, текстуры чёткие (не размытые), артефактов нет, переключение шейдеров выкл/вкл работает.

## Ограничение/будущее

Когда upstream-фикс (#3425/#3578) войдёт в релиз Iris, аддон станет не нужен — его можно просто
удалить; с исправленным Iris он безвреден (повторно ставит тот же флаг в тех же границах).
Если Iris 1.13+ переименует `ImmediateState.isRenderingLevel` или `IrisRenderingPipeline`,
Fabric не даст запустить игру с аддоном из-за ограничения `iris <1.13` в `fabric.mod.json`.
