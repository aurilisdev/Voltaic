# Voltaic datagen port: MC 1.21.1 -> 1.21.4 / NeoForge 21.4

Status: **COMPLETE, and verified in game.** `compileJava` is green, `runClientData` runs for real and produces every
file, and the generated output is byte-identical to the 1.21.1 baseline apart from two genuine
1.21.4 recipe-format changes.

Target: MC **1.21.4** / NeoForge **21.4.161** / NeoGradle userdev 7.0.192 / Java 21.

Ground truth used (no guessing): `neoforge-21.1.251-sources.jar` from the Gradle cache, extracted
to `_src_neo_1211/`, gave the exact 1.21.1 `ModelBuilder.toJson()`, all templates, `ConfiguredModel`,
`VariantBlockStateBuilder`, `CustomLoaderBuilder`, `ObjModelBuilder` and
`DynamicFluidContainerModelBuilder`. 21.4 sources live in `Modding 1.21/_src_neo/`.

---

## The one design decision: the model layer emits JSON directly

NeoForge deleted its builder DSL outright:

    net.neoforged...generators.{BlockStateProvider,ItemModelProvider,ModelFile,ModelBuilder,
        BlockModelBuilder,ItemModelBuilder,ConfiguredModel,ExistingModelFile,
        IGeneratedBlockState}          -> gone
    net.neoforged.neoforge.common.data.ExistingFileHelper  -> gone

The replacement, vanilla `net.minecraft.client.data.models.ModelProvider`, is built for **vanilla**
models (`ModelTemplate` / `ModelTemplates`). It has no concept of Voltaic's three custom
`UnbakedModelLoader`s, whose JSON is a hard runtime contract with Electrodynamics.

So the model layer writes JSON itself - **but through vanilla's own `DataProvider.saveStable`**,
which applies 2-space indent + `KEY_COMPARATOR` ordering (`neoforge:conditions` -> `type` ->
`parent` -> alphabetical). That is the same writer every other provider uses, so the output is
byte-compatible by construction rather than by hand-rolled string building.

### Why the custom loaders must be kept

They are load-bearing, and Electrodynamics consumes them locally:

    Electrodynamics/src/generated/resources/assets/electrodynamics/models/block/
        wireceramicinsulatedironwhite.json
        { "overrides": {...}, "loader": "voltaic:voltaiccableloader",
          "none": {"parent": "..."}, "wire": {...}, "inventory": {...} }

The runtime side was already ported and compiling: `CableModelLoader`, `SlaveNodeModelLoader`,
`MultiblockModelLoader` implement `UnbakedModelLoader<T>` + `AbstractUnbakedModel`, registered in
`VoltaicClientRegister.java:107-109`. The emitted JSON format is unchanged, so regenerating stays
compatible with what Electrodynamics already ships.

---

## What the port looks like now

New: `utils/client/BaseModelProvider`, `utils/client/model/ModelFile`, `ModelWriter`,
`BlockstateBuilder`.
Rewritten: `BaseBlockstateProvider`, `BaseItemModelsProvider`, `model/WireModelBuilder`,
`model/SlaveNodeModelBuilder`.
Updated: `VoltaicBlockStateProvider`, `VoltaicItemModelsProvider`, `build.gradle`.

API shifts:

| 1.21.1 | 1.21.4 |
|---|---|
| `ItemModelBuilder` / `BlockModelBuilder` / `ModelFile` / `ConfiguredModel` | one `ModelFile` |
| `ExistingFileHelper` threaded everywhere | parameter dropped |
| `registerStatesAndModels()` | `registerModels()` |
| `getName()` optional | **required** (kept 1.21.1's `"Block States: "` / `"Item Models: "`) |

---

## Three real bugs found and fixed

1. **`clientData { }` was empty.** The port had replaced 1.21.1's
   `data { arguments.addAll '--mod', ... }` with an empty block. Without `--mod`,
   `DatagenModLoader.begin()` fires `GatherDataEvent` for no mods, so the run silently produced
   zero providers (`Initializing Data Gatherer for mods []` / `All providers took: 0 ms`).
   Arguments restored. This is why the earlier "datagen works" claim was never actually exercised.
   The reasoning is now recorded as a comment above the `clientData` block in `build.gradle`.
2. **`getExistingFile` lost `extendWithFolder`.** 1.21.1 ran its argument through
   `extendWithFolder` - that is what turns a bare `minecraft:cube` into the real
   `minecraft:block/cube`, and `voltaic:multisubnode` into `voltaic:block/multisubnode`. Without
   it the slave-node model got a dangling `model.parent`. Fixed via a folder-aware overload; this
   also cleared a false worry that `wire()` / `getObjModel` were broken - they never were.
3. **`Parent` enum derived locs from the constant name** (`minecraft:generated`,
   `minecraft:handheld`) - neither exists. Shipped 1.21.1 assets contain the real
   `item/generated` / `item/handheld`, so locs are now explicit.

Plus two compile fixes: `Transforms.this` (`Transform` is a sibling inner class, not nested) and a
raw-type `Property.getName` erasure error.

---

## Verified results (measured, not assumed)

| Check | Result |
|---|---|
| `gradlew compileJava` | BUILD SUCCESSFUL, 0 unique errors (was 146) |
| `gradlew runClientData` | runs for real - mods `[voltaic]`, 52 files, no exceptions |
| Diff vs 1.21.1 baseline | all non-recipe output byte-identical; 18 recipe files differ |

Accurate error counting (the shipped `_dgscan.ps1` **double-counts**, reporting 388):

```powershell
$t = Get-Content build_a_err.txt
($t | Select-String -Pattern '\.java:\d+: Fehler:' |
    ForEach-Object { ($_.Line -replace '^\s*','') } | Sort-Object -Unique).Count
```

### The 18 recipe diffs are expected, not regressions

All reduce to two systematic 1.21.4 format changes, emitted by the real codecs:

- `{"tag": "c:ingots/iron"}` -> `"#c:ingots/iron"`, and `{"item": "minecraft:book"}` ->
  `"minecraft:book"`
- custom ingredient key `"type"` -> `"neoforge:ingredient_type"` (in `upgrade_fortune` /
  `upgrade_silk_touch` / `upgrade_unbreaking`)

Everything else (`neoforge:conditions`, `type`, `category`, `pattern`, `result.count`/`id`,
`isStrict`) is preserved. The big tag-ingredient risk is **retired**:
`VoltaicRecipeIngredients.ofTag` ran without throwing and produced correct tag references -
`VanillaRegistries.createLookup()` was never a problem.

---

## Notes for the Electrodynamics port (future work)

Electrodynamics and the other siblings are **out of scope** here - they are still 1.21.1.
Electrodynamics extends `BaseBlockstateProvider` / `BaseItemModelsProvider`, so its datagen port is
a later task; the base-class API was deliberately kept close to 1.21.1 to make that easier.

- **`getBucketModel`**: NeoForge deleted `DynamicFluidContainerModelBuilder`, but the runtime
  loader survives (`neoforge:fluid_container`, registered in `ClientNeoForgeMod`). The loader id
  is applied and `fluidContainer(model, fluid)` was added for the required `fluid` property. No
  Voltaic call site uses it; **Electrodynamics does** (`ElectrodynamicsItemModelsProvider.java:82`)
  and must call `fluidContainer` on the result during its port.
- **Not ported** (no caller in Voltaic or Electrodynamics, each easy to add back): inline elements,
  root transform, `gui_light`, texture-existence assertions, the "blockstate covers all states"
  assertion, multipart.

---

## Environment gotchas

- PowerShell here rejects `&&` - use `;`.
- `cmd /c "\"path.bat\""` mis-quotes - use `& cmd.exe /c '"C:\...\_build_now.bat"'`.
- `_build_now.bat` needs an absolute path; javac's German stderr makes `2>&1` abort, hence the
  bat's separate `build_a_err.txt`.
- Indentation in `voltaic/datagen`: 4 spaces for members, TAB for method bodies.
- `editor` refuses to create over an existing file - delete first, then create.
- `build.gradle` has mixed line endings, so a multi-line `editor` match can fail; fall back to a
  line-ending-tolerant regex replacement.
- `editor insert_line` inserts *before* the given line, so mid-file inserts can split a table;
  append at EOF (line count + 1) instead.

---

## Follow-up: the `items/` folder (found after the port was declared done)

The byte-identical diff above was **not** the whole story. Running the client showed all 16
Voltaic items failing with:

    [minecraft/ModelManager]: No model loaded for default item ID voltaic:wrench of voltaic:wrench

**Cause.** MC 1.21.4 split item rendering into *two* files per item, and the datagen port only
produced one of them:

| file | role | who reads it |
|---|---|---|
| `assets/<ns>/items/<name>.json` | the `ClientItem` definition | `ClientItemInfoLoader`, via `FileToIdConverter.json("items")` |
| `assets/<ns>/models/item/<path>.json` | the actual model (parent + textures) | referenced by the definition above |

Verified against the real 1.21.4 client jar, which has **both** (1385 `items/*.json`, 1076
`models/item/*.json`). Vanilla's own `assets/minecraft/items/stick.json` is:

```json
{
  "model": {
    "type": "minecraft:model",
    "model": "minecraft:item/stick"
  }
}
```

Chain of evidence: `ModelManager.discoverModelDependencies` adds
`ClientItemInfoLoader.LoadedClientInfos` contents as model *roots*; `ModelBakery` bakes exactly
those and keys `itemStackModels` by the ClientItem id; `ModelManager` then warns for any item
whose `DataComponents.ITEM_MODEL` is absent from that map. No `items/` file, no baked model, item
renders as nothing. 1.21.1 did not need this - back then `models/item/<name>.json` was the whole
story - which is why the byte-diff could not catch it.

**Fix.** `ModelWriter` now owns a third output folder (`CLIENT_ITEM_FOLDER = "items"`) and writes
the definition through the same `DataProvider.saveStable`. `clientItem(itemName, model)` records
the pair. It is registered automatically from the item-aware paths, so call sites need no changes:

- `BaseItemModelsProvider.layeredItem(DeferredHolder/Item, ...)`
- `BaseItemModelsProvider.layeredBuilder(Item, ...)` - new overload; the `String` overload cannot
  know the registry name, so it deliberately stays ClientItem-free
- `BaseItemModelsProvider.toggleableItem` - points at the "off" model, which carries the override
- `BaseItemModelsProvider.getBucketModel`
- `BaseModelProvider.itemForBlock` - covers every block item (`blockItem`, `simpleBlockItem`,
  `wire`, `crossBlock`, ...)

`hand_animation_on_swap` is omitted on purpose: vanilla's `ClientItem.Properties.DEFAULT` is
`true` and `ModelBakery` only records properties that differ from the default.

**Result.** `runClientData` now emits 16 `assets/voltaic/items/*.json`, one per item, each pointing
at its `models/item/` model. `compileJava` clean, datagen clean, 0 bytes on stderr.

**Verified in game.** The client was re-run after this fix: the wrench, guidebook and upgrade
items all render, and the 16 `No model loaded for default item ID` warnings are gone.

### Block items: closed, not outstanding

`itemForBlock` is correct but is **not exercised by Voltaic**, so it cannot be verified here:
`VoltaicBlocks` registers exactly two blocks (`multisubnode`, `multiblockslave`) and Voltaic
registers **no `BlockItem` at all** - `Select-String 'BlockItem'` over `src/main/java` returns
0 hits. That is why the 16 `items/*.json` are exactly guidebook + wrench + 14 upgrades, and why
no block item definitions appear alongside them.

The path only becomes live when Electrodynamics ports, since that is the mod with real block
items. It will need both the `items/` layer and `fluidContainer` on its `getBucketModel` result
(see the Electrodynamics notes above).

The stale `TODO` in `DataGenerators.java` claiming the providers "still extend the deleted
NeoForge builder DSL" and that this was "the last remaining blocker for deleting the datagen
exclusion in build.gradle" has been removed. Both claims were false: the providers were already
rewritten onto `BaseModelProvider`, and the `sourceSets.main.java { exclude 'voltaic/datagen/**' }`
block was already deleted from `build.gradle` in this same change set.

---

## Second runtime regression: the guidebook page blits

The `items/` fix above was not the last 1.21.4 runtime problem. The guidebook GUI rendered with
a transparent strip down the middle and its buttons misaligned.

**Cause.** Port commit `33850a4c` converted the page blits to the 1.21.4 overload, which takes
explicit `textureWidth`/`textureHeight`, and passed the *sub-region* size instead of the real
texture size:

    graphics.blit(RenderType.GUI_TEXTURED, PAGE_TEXTURE_LEFT, x, y, 0, 0,
        LEFT_TEXTURE_WIDTH, LEFT_TEXTURE_HEIGHT, LEFT_TEXTURE_WIDTH, LEFT_TEXTURE_HEIGHT);
        //                                 w=171          h=224          texW=171     texH=224

`guidebookpageleft.png` and `guidebookpageright.png` are both **256x256**, with opaque pixels
only in the top-left **171x224**. 1.21.4's `blit` derives its UVs as `(u + width) / textureWidth`
(`GuiGraphics#innerBlit` -> `setUv`), so `texW=171` makes `uMax = 171/171 = 1.0`: the entire
256x256 image gets sampled and squashed into a 171x224 quad. The art then fills only the left
~114px of each page, leaving a ~57px gap between the two pages and throwing every button off the
art. The 1.21.1 overload derived the texture size internally, which is why it never showed there.

**Fix.** `ScreenGuidebook` now passes `PAGE_TEXTURE_WIDTH/HEIGHT = 256`, the real texture size.
`compileJava` clean; verified in game.

**Audited, not affected.** All 50 `blit` call sites in Voltaic were checked. `GenericScreen`'s
hardcoded `176, 18` matches `base.png`, which really is 176x18, and the component blits take
their dims from `ITexture.imageWidth()/imageHeight()`. The guidebook pages were the only assets
authored at a padded size.

**For the Electrodynamics port:** audit its screens the same way. Any texture authored larger
than the region actually drawn will reproduce this exact symptom once its blit calls are
converted to the explicit-dims overload.