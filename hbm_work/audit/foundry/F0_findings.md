# F0 findings — foundry baseline (2026-11-08)

> Scope: read-only. No functional code touched. Baseline = `76ce1db1` (docs commit after `b557159b`).
> Sources: `javap -p -c` on `hbmold/HBM-NTM-[1.0.27_X5687].jar` (authoritative), plus a full class-tree
> scan of the jar for cross-references. `_old-hbm-src` was **not** used for numbers.

## 1. Artifacts

| File | Content |
|---|---|
| `hbm_work/audit/foundry/*.javap.txt` | 40 dumps: foundry TE/base/channel/tank/outlet/slagtap/basin/mold, crucible, strand caster, blocks (basin/mold/channel/tank/outlet/slagtap/crucible/strand caster), ItemMold + inner classes, ItemScraps, MaterialShapes, CrucibleRecipes, BlastFurnaceRecipes, AnvilRecipes, AnvilSmithingMold, BlockDummyable, CrucibleUtil, FoundryNode/Network/Provider, GUICrucible, ContainerCrucible, BlockDynamicSlag(+TE). |
| `hbm_work/audit/foundry_baseline.tsv` | 11 rows × 12 columns (`id old_block old_te dimensions capacity slots cooloff ports renderer gui recipes notes`). |
| `hbm_work/audit/foundry_recipes.tsv` | 14 crucible recipes + 3 GT-gated + anvil molds + firebrick/brick_fire/foundry block recipes. |

## 2. Confirmed core numbers (jar)

- Units: `NUGGET=8`, `INGOT=DUST=PLATE=GEM=CRYSTAL=72`, `WIRE=9`, `BILLET=48`, `CASTPLATE=216`,
  `WELDEDPLATE=432`, `BLOCK=648`, `QUART=162`, `SHELL=288`, `PIPE=216`.
- `TileEntityFoundryBase`: `standardCheck` = same type (or empty) **and** `amount < capacity`;
  `standardAdd` fills to capacity and returns the remainder; `canAcceptPartialPour` **only side==UP**;
  `canAcceptPartialFlow` = standardCheck; client sync when type/amount changes (`markBlockForUpdate`).
- `CastingBase`: `cooloff=100` initial, `200` after a cast; clamp amount to capacity; `amount==0 → type=null`;
  cast only when mold installed && `amount==capacity` && output slot empty; output = `mold.getOutput(type)`,
  then `amount=0`, `cooloff=200`. Automation: only slot 1 extractable, insertion disabled.
- Crucible: `recipeZCapacity = wasteZCapacity = BLOCK.q(16) = 10368`, `processTime = 20000`,
  `diffusion = 0.25`, `maxHeat = 100000`; smelt needs `heat >= 50000`; 10 slots (0 output, 1..9 input);
  pour rate `NUGGET.q(3) = 24`/tick; product → FACING, waste → FACING.getOpposite(), both start
  `(x+0.5 ± 1.875, y+0.25, z+0.5 ± 1.875)`, range 6, side UP, `doesSpill=true`.
- Channel: capacity `INGOT.q(2)=144`, `nextUpdate=5`, prefer `lastFlow` direction then shuffle,
  flow to non-channel acceptors else equalize (diff/2, 1/5 swap); network type lock over all linked nodes.
- Tank: capacity `BLOCK.q(4)=2592`, `nextUpdate = random(6)+5`, fill below → push non-tank/non-channel →
  equalize tanks; **never pushes to channel**.
- Outlet: capacity 0 (router); accepts flow only from `getOpposite(meta)` side; raycast down **4.0** from
  `y-0.125`; pours with side UP; `isClosed = invertRedstone XOR powered`; filter/invertFilter/invertRedstone.
- Slagtap: same side rule, raycast down **15.0**, creates/raises `slag` (max `BLOCK.q(16)=10368`).
- Strand caster: capacity `mold.cost*10` (no mold `50000`), 7 slots, water/steam 64000 each,
  `5*cost` water per cast (50 without mold), casts when `maxProcessable()>=9` or 200 ticks elapsed,
  outputs slots 1..6, overfill → scrap at `y+2`; dimensions `1×2×7` (extends −Z).
- GUI `GUICrucible` 176×214: slots 107/18, inv 8/132, hotbar 8/190, progress 126/82, heat 126/91,
  recipe button 106/80, gauges at x=17/62 bottom y=97 height 79 (drawn upward), tooltips
  16/17, 61/17, 125/81, 125/90. Confirmed against bytecode.

## 3. Discrepancies vs 接续卡 57 / 分析 288

1. **`BlastFurnaceRecipesNT` does not exist in 1.0.27.** The jar has
   `com.hbm.inventory.recipes.BlastFurnaceRecipes` (steel/red-copper/meteorite/PAA), and it contains
   **no firebrick entry**. The real 1.0.27 firebrick chain is:
   `4× clay_ball + 1× aluminum dust (shapeless) → 4× ball_fireclay`, then **vanilla furnace**
   `ball_fireclay → 1× ingot_firebrick` (`SmeltingRecipes`). `brick_fire`: 4 ingot_firebrick (2×2) ⇄ 1 block.
   → F7 should use this jar chain (or document any approximation), not a `difurnace blast_firebrick` recipe.
2. **`machine_crucible` and `machine_strand_caster` have no recipe in 1.0.27** (not in CraftingManager,
   AssemblyMachineRecipes or AnvilRecipes; the classes are only referenced by ModBlocks/TileMappings/
   client render). F7 must invent survival recipes for both if the chain is to be playable.
3. **Crucible ignores the pour side**: `TileEntityCrucible.canAcceptPartialPour` does not check
   `side==UP` (unlike every other foundry block). Must be reproduced intentionally in F4.
4. **Heat source**: the brick furnace (`TileEntityFurnaceBrick`) is *not* an `IHeatSource` in 1.0.27.
   Crucible heat comes from a Firebox-class TE below (`TileEntityFireboxBase` etc.). The repo already has
   `heater_firebox`, so F7's firebrick work is for molds/`mold_base`, not for heat.
5. Crucible recipes: **14 base + 3 GT-gated** (`steelWrought`, `steelPig`, `steelMeteoric` behind
   `Compat.isModLoaded("gregtech")`). All 14 existing JSONs under
   `data/hbm1201machine/recipes/crucible/` match the jar values exactly (steel: freq 2, iron 16 + carbon 8 → steel 16, no flux).
6. Molds: 26 ids (0–13, 16, 17, 19–28). `size=0` = shallow `foundry_mold`, `size=1` = `foundry_basin`.
   Basin accepts only size 1 (ingots/plates/plates_cast/wires_dense/block), shallow only size 0 — matches the card.
7. `CrucibleUtil.pourFullStack` returns the poured stack and mutates the source list; `spill` is skipped when
   `doesSpill=true` (safe pour) — crucible/outlet pours are all safe.

## 4. Impact on next phases

- **F1** can proceed as planned (`api.foundry.FoundryNetwork/Node/Base/CastingBase` in core). Numbers above are the contract tests.
- **F2** must keep: channel `nextUpdate=5`, tank `random(6)+5`, tank→below first, tank never pushes channel,
  outlet side rule + 4/15 range, `isClosed` XOR.
- **F3/F4** must keep: `cooloff 100/200`, slot 0 mold / slot 1 output, size match, shovel/screwdriver rules,
  crucible per-material quota (`recipeCapacity * inputAmount / totalInput`), any-side pour.
- **F7** plan correction: use 1.0.27 fireclay-ball → furnace chain; add crucible/strand-caster recipes.

## 5. Not covered in F0 (deferred)

- Exact renderer geometry (per-face UVs, tank `_upper` neighbor rule, channel arm shapes, crucible lava/heat
  layers) — belongs to F6; existing generators already cover most of it.
- `AnvilRecipes` smithing tiers / `ItemMold` NEI ordering — read but not tabulated here.
- Client-side RenderCrucible/RenderFoundry particle shapes — F6.

## 6. Test matrix (locked by this baseline)

| Area | Assertion | Phase |
|---|---|---|
| units | NUGGET 8, INGOT 72, WIRE 9, BILLET 48, CASTPLATE 216, WELDEDPLATE 432, BLOCK 648; `q(n,d)` integer division | F1 |
| FoundryBase | type lock while amount>0; `amount>=capacity` rejects; overflow returns remainder; pour only UP (crucible excepted) | F1 |
| CastingBase | cooloff 100 initial / 200 after; cast only amount==capacity && mold && output empty; getCapacity 0 without mold | F1/F3 |
| Channel network | type propagates to all linked nodes; reject mixed pour; prefer lastFlow; equalize diff/2; 1/5 swap; nextUpdate=5; capacity 144 | F2 |
| Tank | capacity 2592; fill below first; push non-tank/non-channel; never channel; equalize; nextUpdate 5..10 | F2 |
| Outlet | side==getOpposite(meta); range 4; filter/invertFilter/invertRedstone(XOR); no storage; particle | F2 |
| Slagtap | range 15; slag max 10368; overflow to block above | F2 |
| Casting UI | mold size 1 basin / 0 shallow; output slot first; shovel scrap; screwdriver only amount==0; break drops scrap+mold+output; automation extracts slot 1 only | F3 |
| Crucible | heat pull 25% diffusion, decay heat/1000; smelt at >=50000; progress += (heat-50000)*0.05; 20000 t; 10368+10368; recipe quota; freq; 24/tick; waste opposite/product facing; GUI coords (see §2) | F4 |
| Strand caster | capacity cost*10 / 50000; 9 items or 200 t; 5*cost water; overfill scrap; slots 1..6 | F5 |
| Survival | 4 clay + Al dust -> fireclay balls -> furnace -> firebrick; mold_base 5 firebrick+iron; 4 firebrick <-> brick_fire; anvil molds; crucible/strand caster recipes (new) | F7 |
| Regression | forcefield, radar_api, radar, teleporter, client_render after EVERY core change | F1+ |
