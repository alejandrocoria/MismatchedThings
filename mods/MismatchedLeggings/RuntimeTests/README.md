# Leggings runtime tests

Small fixtures for the current standalone product and structural source schema. They compile against
the real loader JARs, then load only the packaged Leggings artifact from disposable
`build/run/<baseline>/<server|client>/mods`. Things comes from the native nested
dependency, not loose core classes or a separately staged core JAR. Boots and
indev mods/configuration/worlds are excluded.

The additional client profiles can also stage the **current built** Boots JAR
for coexistence. Published Boots 1.0.0 is no longer a supported positive graph
with the current core: retain its unchanged binary for native refusal and
original-core saved-data upgrade checks. Neither route reads the indev directory.

## Guide index

- **Setup and packaged runs:** [Skeleton commands](#skeleton-commands), [client window contract](#client-window-contract),
  [final packaged acceptance](#final-packaged-product-acceptance), [legacy Boots refusal](#legacy-boots-refusal).
- **Core gameplay and state:** [Workbench and synchronization](#workbench-and-synchronization),
  [anvil and crafting repair](#anvil-and-crafting-donor-repair), [grindstone](#grindstone-and-bounded-xp),
  [smithing and recomposition](#source-wise-smithing-and-recomposition), [missing-source recovery](#missing-source-preservation-and-recovery).
- **Presentation:** [Tooltips and vanilla behavior](#tooltips-and-vanilla-leggings-semantics),
  [item rendering](#item-rendering), [equipped rendering](#equipped-rendering),
  [JEI and REI](#optional-jeirei-and-user-guide-acceptance).
- **Just Dire Things:** [Foundation](#just-dire-things-foundation-acceptance),
  [armor wear](#just-dire-things-incoming-armor-wear), [Lava Repair](#just-dire-things-lava-repair),
  [passives](#just-dire-things-passives-and-live-attributes), [native settings](#just-dire-things-native-settings),
  [input and presentation](#just-dire-things-passive-input-and-presentation), [recovery](#just-dire-things-foundation-consolidation-and-recovery),
  [Decoy action](#just-dire-things-decoy-action-and-clock), [Decoy HUD](#just-dire-things-decoy-hud-and-feedback),
  [Decoy consolidation](#just-dire-things-decoy-consolidation), [refunds](#shared-jdt-refund-boundary).
- **Silent Gear:** [Foundation](#silent-gear-foundation-block-a), [wear and repair](#silent-gear-root-wear-and-repair-block-b),
  [armor and oxidation](#silent-gear-live-armor-and-oxidation-block-c), [persistence](#silent-gear-persistence-and-synchronization-block-d),
  [wearer effects](#silent-gear-wearer-foundation), [Brilliant](#silent-gear-brilliant-wearer-block-b),
  [Wielder and sets](#silent-gear-wielder-and-independent-legs-sets-wearer-block-c), [wearer lifecycle](#silent-gear-wearer-lifecycle-wearer-block-d),
  [defensive effects](#silent-gear-defensive-contracts), [connected defense](#silent-gear-connected-defensive-acceptance-defensive-block-d),
  [magnet](#silent-gear-magnet-binding-and-dispatch-magnet-blocks-ab), [connected magnet](#silent-gear-connected-magnet-acceptance-magnet-block-c),
  [cures](#silent-gear-cure-contracts), [Void Ward](#silent-gear-void-ward-contracts),
  [remaining effects](#silent-gear-remaining-effects-connected-acceptance), [source tooltips](#silent-gear-source-tooltip-acceptance).
- **Ice and Fire:** [Damage and Lightning](#ice-and-fire-damage-and-lightning-block-a),
  [Tide](#ice-and-fire-native-tide-block-b), [presentation and lifecycle](#ice-and-fire-presentation-and-lifecycle-block-c).
- **Mystical Agriculture:** [Awakened sets](#mystical-agriculture-awakened-set-recognition),
  [inherited effects](#mystical-agriculture-inherited-effects-block-a), [refunds](#mystical-agriculture-conserved-refunds-block-b),
  [presentation](#mystical-agriculture-presentation-and-consolidation-block-c).
- **Aether II:** [Old saves](#aether-ii-old-format-persistence), [gameplay](#aether-ii-production-gameplay),
  [tooltips](#aether-ii-production-tooltips), [consolidated acceptance](#aether-ii-consolidated-acceptance).
- **Other integrations:** [Advanced Netherite](#advanced-netherite-compatibility), [AllTheModium](#allthemodium-compatibility),
  [Aquaculture 2](#aquaculture-2-compatibility), [Better End](#better-end-compatibility), [Better Nether](#better-nether-compatibility),
  [Create Fly](#create-fly-compatibility), [Forbidden Arcanus](#forbidden-arcanus-aureal-and-modifier-state-validation),
  [Neo Vitae](#neo-vitae-recognition-and-direct-root-operations), [Oritech](#oritech-production-compatibility),
  [Roots Classic rendering](#roots-classic-production-rendering), [Roots Classic ticks](#roots-classic-native-ticks),
  [The Undergarden](#undergarden-rogdorium-state).

## Legacy Boots refusal

For focused native rejection, run the corresponding loader's
`verifyLegacyBootsRefusal` with its unchanged pinned binary:

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:Fabric:verifyLegacyBootsRefusal '-PleggingsBootsJar=<published-fabric-boots.jar>' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyLegacyBootsRefusal '-PleggingsBootsJar=<published-neoforge-boots.jar>' --offline --console=plain
```

This uses the existing packaged workbench launch and requires native version
rejection before any gameplay observer starts. Evidence is under
`<loader>/build/verification/<baseline>/legacy-boots-refusal/`, including
`server.log` and `refusal.ok`. Published Boots is no longer a positive viewer,
recovery or refund input; older command examples using previous/published graph
options describe historical acceptance, not supported current coexistence.

## Shared JDT refund boundary

Maintained server-only acceptance uses ordinary packaged products and the shared
pinned JDT/MA/Cucumber cache. It never patches product JARs or registers candidate
callbacks. Both products use the one shared observer with local purchase state.
The fixture checks owner-based Leggings imports and paid smithing, real drops,
supported slots, dormant/disabled credits, typed synchronization and MA coexistence.

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:runJustDireRefundSeam --offline --console=plain
```

Use `-PleggingsRefundGraph=core|legs|boots|both` (default `both`) and optional
`-PleggingsRefundFault=forward|shape|binding|receipts|jdtAbsent|maAbsent`. `binding`
refuses only Leggings' native item binding; `receipts` runs foreign consumption
and delivery mutations with MA absent (MA deliberately proves `shrink` unchanged).
Those two profiles require Leggings. The receipt profile expects exactly one
event-bus error for its deliberate throwing-delivery control; other runtime errors
are rejected. All cases exercise production-created/paid roots, not a credit witness.
For `.99`, quote
`'-Pneoforge_version=26.1.2.99'`. Run profiles sequentially and restore `.114`.
Reports/markers live under `NeoForge/build/reports/<baseline>/jdt-refunds-<graph>[-<fault>]/`;
actual wear/drop, MA inventory/overflow, one selected core and original callback
checks are authoritative, not just readiness markers. There is no client/window.
The complete `leggings-jdt-refunds` executable spike is retired; no candidate
sources, generated products or opt-in entry are needed by maintained acceptance.

## Final packaged product acceptance

Run from the repository root, supplying the unchanged Boots 1.0.0 releases:

```powershell
.\gradlew.bat :MismatchedLeggings:verifyProduct '-PleggingsFabricBootsJar=<published-fabric-boots.jar>' '-PleggingsNeoForgeBootsJar=<published-neoforge-boots.jar>' --offline --console=plain
```

The inputs must match [the release pins](fixtures/boots-1.0.0.json). They are
copied without modification, not rebuilt or discovered in indev. See the
[provenance note](fixtures/README.md) before replacing a pin. Prepare the optional
viewer and Ice and Fire artifacts with their targeted preparation tasks online
before an offline run.

The bounded matrix runs sequentially on Fabric and NeoForge `.99`/`.114`:

- Common tests for all three modules, packaging and corrupted-artifact controls.
- Standalone core endpoints and its compiled-consumer/version-evolution matrix,
  including original-core old-Boots seeds upgraded to current Boots/core, native
  old-Boots refusal and the refused incompatible-core-major control.
- Standalone Leggings schema/composition, workbench, equipped and item profiles.
- Workbench, equipped/item rendering, presentation, repair, grindstone, smithing,
  recovery and separate JEI/REI profiles with current packaged Boots.
- The optional native Ice and Fire waist profile on `.114`, then final packaging
  and NeoForge Mixin binary checks. Normal outputs are left on `.114`.

This does not run Boots' historical third-party compatibility matrix. Loader
metadata remains responsible for native dependency selection; passing this matrix
does not imply cross-loader support. Clients obey the hidden/muted contract below.
Do not run profiles or baselines concurrently: they share generated launch files.

Evidence is written to `../build/verification/product/evidence.json`, with frozen
input copies, per-case logs, completed cases and final product/core JAR hashes.
`matrix.ok` is written only after the full matrix succeeds; a partial evidence file
is not acceptance. Child profiles retain their own detailed reports. Publication
tasks do not depend on this matrix.

For a targeted rerun, `-PleggingsProductCases=current-repair,current-grindstone`
selects those case names on every baseline. A fully qualified selector such as
`NeoForge/26.1.2.114/current-recovery` restricts one case to one baseline. Case names
are the labels printed during a full run. Final packaging always runs to restore
normal `.114` outputs; unknown/unmatched selectors fail verification. Focused
evidence goes to `../build/verification/product-focused/<selection-hash>/`, with
`coverage: focused` and `subset.ok`, never a full `matrix.ok`. It does not overwrite
full-run evidence. Do not describe a focused rerun alone as full-matrix acceptance;
record the earlier coverage and which changed boundaries were repeated.

Owner acceptance is separate: use copied packaged JARs in disposable instances,
not indev while this matrix runs. Check both loaders, both extraction orders and
close cleanup, both visual orientations and item contexts, vanilla enchantments
and workstations, save/rejoin and matching-loader dedicated play, controlled
source removal/reinstallation, and both products together with optional viewers.

## Just Dire Things foundation acceptance

The bounded dedicated-server profile exercises the packaged production root
state, transactional FE and native smithing integration on NeoForge `.114`:

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:runJustDireFoundation --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:runJustDireFoundation -PleggingsJdtAbsent=true --offline --console=plain
```

The shared artifact resolver downloads/caches pinned JDT 1.6.11; omit `--offline`
when first resolving it. Only the ordinary packaged Leggings JAR (including its
nested Things) and that optional native artifact are staged, never indev JARs,
Boots or research candidate hooks. Run profiles sequentially. No client/window,
screenshots or prepared manual world are involved.

Reports are under `NeoForge/build/reports/<baseline>/jdt-foundation/` and
`jdt-foundation-absent/`: success requires `server.ok` and `foundation.txt` (plus
`jdt-lifecycle.txt` in healthy native-present runs), with
no `server.failure.txt`. A clean server exit alone is not acceptance.

Coverage includes native positive controls, paid inverse Workbench outputs,
eligible installed union and owner controls, maximum capacity/conserved initial
FE, independent root wallets, nested/aborted/committed transfers and retained
slot-access validation. Real smithing menus cover all 14 native ability recipes,
one-addition payment/recipe credit, repeated preview, duplicates/config/tier
refusal and all three native tier upgrades. Root false/zero/absence/equality,
dormant flags, capacity clamping/no historical refill, forged/malformed state,
NBT and network-codec round trips are checked without changing source histories
except through a real tier transformation. Absence checks quiet no-op behavior.

The cumulative state gate also chains paid inverse extraction, all three tier
transformations, root-only upgrade installation, authoritative native-menu edits,
committed charging, ordinary wear/material repair and real trims. Native source
histories retain their old controls/flags/charge except for the intentional
tier/trim changes. Loaded-root worn Phase reactivation/global-off is checked.
The same lifecycle witness now installs Decoy through paid smithing before the
Celestigem-to-Eclipse upgrade. Its active clock and edited switch/binding must
survive that upgrade, later ability installation, charging, repair and trims.
A paid two-provider Workbench control checks effective-tier inherited clocks in
both outputs and both extraction orders. Movement, UI/input and presentation use
the focused profiles below; this is not an execution or full release-graph gate.

## Just Dire Things incoming armor wear

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:runJustDireFoundation -PleggingsJdtWear=true --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:runJustDireFoundation -PleggingsJdtWear=true -PleggingsJdtBoots=true --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:runJustDireFoundation -PleggingsJdtWear=true -PleggingsJdtBoots=true -PleggingsJdtWearQuery=legs --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:runJustDireFoundation -PleggingsJdtWear=true -PleggingsJdtBoots=true -PleggingsJdtWearQuery=boots --offline --console=plain
.\gradlew.bat :MismatchedLeggings:NeoForge:test --tests '*JustDireArmorWearCompatibilityTest' --offline --console=plain
```

This dedicated selection loads packaged products and catalog JDT through their
normal initialization. Things owns one guarded incoming-wear consumer; each
product registers its own slot. No spike flag, fixture handler registration,
product JAR rewrite or sibling verifier is used. Do not combine this selection
with passive/Decoy/connected/fault profiles. It creates no client or owner world.

Actual native and mixed incoming hits cover both powered tiers, both orientations,
one/two/no providers, full/partial/empty FE, root FE without entitlement, linear
Unbreaking, cancellation/final fractional wear and global-off physical protection.
A hybrid pays the entire discounted bill or takes ordinary wear without losing
residual FE; two powered sources suppress incoming wear even empty. Direct wear
retains its separate price, including the existing seven-wear/88,680-FE witness.

The fixture probes the real retained energy handler, not a replacement wallet:
short actual transfer, extra staged debit, binding invalidation, reentry, replaced
equipment and independent root edits must roll back or preserve committed state
without a second payment or damage to stale equipment. Complete root comparisons
check source history and unrelated fields. Current-Boots hits check both wallets
and local binding refusal independently; standalone checks ordinary unregistered
FEET wear. The maintained boundary controls cover creative/spectator, unbreakable,
non-damageable/non-player/count-invalid/bare roots, fire-protected entries and
foreign revival of their zero wear without inventing an FE bill. Unit tests
retain overflow/unsupported-price controls.

The joint query variants throw from the selected product's actual wear query,
then repeat a hit to require one bounded diagnostic and remembered local refusal;
the other slot must still pay independently. These are separate JVMs, not a
production permission switch or forced core readiness.

Runs/reports use `jdt-wear[-boots]` under the normal NeoForge
`build/{run,reports}/<baseline>/` directories. Require `server.ok`, `foundation.txt`,
`armor-wear.tsv`, no `server.failure.txt`, zero ERRORs and no unexpected wear
refusal/query diagnostic. A query variant admits exactly one warning from only
the selected product. Add `'-Pneoforge_version=26.1.2.99'` for focused floor
acceptance and restore `.114` artifacts afterward. Foundation and Decoy selections keep
their existing lifecycle assertions; this profile does not replace them.

## Just Dire Things Lava Repair

The bounded production profile uses the ordinary packaged Leggings callbacks,
without the research item-hook mixin or generated candidate:

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:runJustDireLavaServer --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:runJustDireLavaClient --offline --console=plain
```

Run server before client, sequentially. Add `-PleggingsJdtBoots=true` to both for
current Boots coexistence. The existing shared resolver provides pinned JDT
1.6.11, never indev files. The client remains hidden before window creation and
muted; it copies the disposable server world to exercise real entity/particle
packets, not to prepare an owner test world. No screenshots are required.

Evidence is under `NeoForge/build/reports/<baseline>/jdt-lava[-boots]/`:
`server.ok`/`server.txt` and `client.ok`/`client.txt`, without failure markers.
The healthy server saves a live in-flight actor and `lifecycle.nbt`; the client
reopens that world in a separate process before any other case clears episode
maps. It requires `lifecycle.txt`: airborne legacy progress cannot resume a
ritual, natural pickup/redrop acquires a fresh one, and replacing the live root
or removing/returning lava cancels old authority. Normal entity ticks run these
cases, not direct calls into the adapter's episode map.
Server controls cover native/mixed healthy and damaged roots, both orientations,
one/two providers, fire protection and disabled/config/invalid controls, preserved
FE/history, imported progress, flowing/removed lava, denied block receipts and
independent Boots. Observers check native particle metadata and server completion
sound. Native originals may also emit from their cleared/default anchor outside
a ritual; only their comparison permits that idle behavior. Mixed emissions must
always originate from their validated source. The hidden client checks the actual
native factory, synchronized repair and smooth early ascent.
The healthy server also exercises authoritative intrinsic controls, keyboard/
mouse location admission, saved/network round trips and dormant preferences
through a paid tier transformation; it does not need a client for these checks.

Focused dedicated controls:

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:runJustDireLavaServer -PleggingsJdtAbsent=true --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:runJustDireLavaServer -PleggingsJdtBoots=true -PleggingsLavaFault=api --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:runJustDireLavaServer -PleggingsJdtBoots=true -PleggingsLavaFault=particles --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:runJustDireLavaServer -PleggingsJdtBoots=true -PleggingsLavaFault=settings --offline --console=plain
```

API/particle/settings failures occur inside the real local binding, with exactly
one owned warning and healthy independent settings/Boots. The settings refusal
leaves all five installable rows, item protection and repair available. Add
`'-Pneoforge_version=26.1.2.99'` to the joint healthy server for the smaller floor
gate, then restore normal `.114` outputs. The connected settings/presentation
profiles below cover the native Lava row, its input and root tooltip separately.

## Just Dire Things passives and live attributes

Foundation B extends the same maintained JDT profile with native movement,
policy-aware live armor/Phase and the narrow shared armor boundary with SG:

```powershell
.\gradlew.bat :MismatchedLeggings:NeoForge:test --tests '*JustDire*' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:runJustDireFoundation -PleggingsJdtPassives=true --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:runJustDireFoundation -PleggingsJdtPassives=true -PleggingsJdtFault=movement --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:runJustDireFoundation -PleggingsJdtPassives=true -PleggingsJdtFault=attributes --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:runJustDireFoundation -PleggingsJdtPassives=true '-Pneoforge_version=26.1.2.99' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyJustDirePassives --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyJustDirePassives -PleggingsJdtBoots=true --offline --console=plain
```

Native JDT, SG and Silent Lib come from the shared catalog/cache. Optional Boots
is the current ordinary packaged artifact, not a published release-graph fixture.
The six B guard cases cover local argument flow, compatible additions and denied
seams. Dedicated checks retain foundation A and add native movement on all four
tiers, both orientations/unequal/duplicate roots, root versus historical flags,
range bounds, free empty-FE motion and native environmental/off/config predicates.
Physical armor and Phase are compared with native source composition at
0/49/50/49,999/50,000 FE, with explicit Phase policies, charged creation/depletion,
config-off creation/restore and real worn attribute refresh without stack edits.
A breakable glass deny-tag fixture distinguishes native tag exclusion from
unbreakable-block/floor collision controls. SG's paid inverse roots exercise live
damage/oxidation, changed FE and a shared-armor override; no full SG matrix runs.

The connected driver starts an independent dedicated server and hidden-before-
GLFW, muted client, with the early loader window disabled. Ordinary game packets
carry paid roots and worn attributes through eight server-controlled FE/global/
Phase-toggle/orientation transitions. Client controls measure one native movement
callback and actual Phase collision/lightmap/block-overlay consumers; the Boots
variant also retains its independent FEET Step Assist. Files only acknowledge
observations, never replace item or attribute packets. No screenshots or manual
fixture world are generated.

Dedicated reports are `NeoForge/build/reports/<baseline>/jdt-passives/` (fault
variants append `-movement`/`-attributes`), requiring the ordinary server success
plus fresh movement/Phase/armor/shared-armor summaries. Each fault requires its
own `fault.txt`, exactly one bounded refusal and independent healthy behavior.
Connected reports are `jdt-connected[-boots]/`, with eight `case-<n>.ok` markers,
`server.ok`, `client.ok`, `connected.txt` and no failure markers. The driver records
logs and `connected.ok` under `NeoForge/build/verification/<baseline>/`.
Run all profiles sequentially and restore `.114` packaging after the floor check.
This B profile does not cover the native settings screen, input bindings, root
tooltip/bar presentation, Decoy, Lava Repair or FE-backed armor wear.

## Just Dire Things native settings

Foundation C reuses the existing independent connected driver with a settings
profile, not a new screen or a client-authoritative candidate:

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyJustDirePassives -PleggingsJdtSettings=true --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyJustDirePassives -PleggingsJdtSettings=true -PleggingsJdtBoots=true --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyJustDirePassives -PleggingsJdtSettings=true -PleggingsJdtBoots=true -PleggingsJdtFault=screen --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyJustDirePassives -PleggingsJdtSettings=true '-Pneoforge_version=26.1.2.99' --offline --console=plain
```

Only pinned JDT and packaged Leggings/current optional Boots are staged; this
profile does not stage SG or run the full passive/armor matrix. A dedicated
endpoint checks native empty-hand menu construction, selection tokens, replay,
closed/replaced menus, replaced/moved/count-invalid roots, wrong slots/products,
native tier/config/installation eligibility, unsupported edits and bounded
payload codecs. Its hidden-before-GLFW, muted client uses the actual native
screen, movement sliders and Phase/Decoy/Lava toggles, keyboard/mouse capture and location
records. Ordinary packets return authoritative roots/replies through charge,
native/inverse/sibling selection, LEGS/offhand slots, refresh and menu reopening.
Queued pre-token edits are canceled on selection changes. The screen fault
refuses only Leggings selection; native and Boots controls remain positive
controls. Decoy's fixed 1..1 metadata must not add a slider. Its toggle, keyboard
binding and later mouse/inventory-location rebinding are observed on authoritative
roots. Gameplay execution is validated by the presentation/input profile below.
Lava Repair has native intrinsic toggle-only metadata, no purchase flag or
slider. Its keyboard binding survives reopening and can be changed to a mouse/
inventory binding; selecting the other output or Boots keeps controls independent.

Reports are `NeoForge/build/reports/<baseline>/jdt-settings[-boots][-screen]/`:
fresh `settings-security.txt`, eight `case-<n>.ok` files, both endpoint success
markers and `connected.txt`, without failure markers. The fault also requires
exactly one local refusal. Driver logs/`connected.ok` use the corresponding
`NeoForge/build/verification/<baseline>/` directory. No screenshots or new manual
fixture world are generated. Run profiles sequentially; restore `.114` afterward.

Client runs export the transformed native screen under their
`build/run/<baseline>/<profile>/client/.mixin.out/class/` directory. Pass that
`com/direwolf20/justdirethings/client/screens/ToolSettingScreen.class` file to
`-PleggingsJdtSettingsClass=<file>` when running `:MismatchedLeggings:NeoForge:test
--tests '*JustDireSettings*'`. It is a declared test input for the final owned-
hook proof, including stacked sibling wrappers and deliberate missing/foreign
handlers. Without that explicit runtime witness, only this final-export case is
skipped; native JAR seam characterization still runs normally.

## Just Dire Things passive input and presentation

Foundation D uses the same independent connected driver:

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyJustDirePassives -PleggingsJdtPresentation=true --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyJustDirePassives -PleggingsJdtPresentation=true -PleggingsJdtBoots=true --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyJustDirePassives -PleggingsJdtPresentation=true '-Pneoforge_version=26.1.2.99' --offline --console=plain
```

The dedicated endpoint checks free passive batches, equipped/inventory records,
identity/snapshot refusal, replay, malformed packets, invalid products/counts,
and native-held priority. The hidden-before-GLFW, muted client posts gameplay
press/release/repeat events through production listeners: two matching roots,
worn/offhand locations, actual keyboard/mouse Toggle Tool rebindings, native
priority and independent current-Boots routing. Ordinary packets return state.
GUI input is suppressed; custom passives exclude ordinary mouse buttons 0/1.
Lava Repair participates as a free passive switch in the same real keyboard/
mouse batches, respecting equipped-only records without requiring FE.
The profile also covers paid Decoy input: dedicated negatives for stale identity,
slot/binding/location, replay/duplicate batches, switches/config, changed FE and
existing cooldown; one active action beside a passive sharing its key; and two
independent active roots in the same batch. The real connected client activates
equipped duplicate-provider leggings by keyboard and inverse stored leggings by
mouse, observing ordinary FE/clock synchronization and the actual native entity.
An equipped-only stored pair and mouse buttons 0/1 must not activate; repeated
cooldown presses must not debit again or toggle the Decoy switch.

Structured native translations, number formats and Component styles cover
both orientations, saved switches/missing upgrades, actual Shift versus F3+H,
source lore/IDs, hidden fields and read-only histories. The native Lava row is
checked for its final position after installable abilities, saved
green/red color, default-on absence and intrinsic-only details hint; source lore
does not duplicate it. Extraction of the
registered item decorator measures FE/durability lanes, including healthy,
worn, Unbreakable and full-charge controls; no screenshot is needed.

Reports use `NeoForge/build/reports/<baseline>/jdt-presentation[-boots]/`:
`input-security.txt`, `decoy-input-security.txt`, `presentation.txt`, twelve acknowledged `case-<n>.ok`
files, `connected.txt`, both endpoint success markers and no failure marker.
Driver logs/`connected.ok` live under the matching `build/verification/`
directory. Artifacts use the shared pin/cache, never indev JARs. Run profiles
sequentially and restore ordinary .114 outputs afterward. No manual fixture
world is created. Decoy's HUD, Lava Repair's dropped-item ritual and powered wear
are outside this gate. This is automatic control/presentation coverage, not owner acceptance.

## Just Dire Things foundation consolidation and recovery

Use the same maintained state/passive, settings and presentation profiles above,
not the retired feasibility candidate. Run the `.114` standalone profiles and
smaller current-Boots settings/input controls sequentially. Target `.99` at native
API/local guard and connected-state regressions rather than repeating every
permutation. Restore `.114` outputs afterwards. The ordinary packaging gate checks
both products' nested-core contract. The original-core published Boots save
upgrade remains in Things' existing consumer fixture, not this JDT recovery graph.

The existing native-world recovery driver adds one focused real JDT source witness:

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyRecovery -PleggingsJdtRecovery=true '-PleggingsRecoveryStages=write,absent,absentagain,restore,reloaded' --offline --console=plain
```

Only the pinned JDT JAR is removed/reinstalled between those independent JVMs.
Both paid inverse roots retain live installed upgrades, edited switches/values/
mouse binding, committed FE, a nonempty Decoy clock with independent switch/key,
repaired durability and transformed/trimmed histories.
They also retain the exact conserved owner and later paid JDT purchases. Three
additional roots preserve a paid dormant Phase credit, an explicitly empty list
and an absent legacy component despite installed Walk Speed/source history.
Restoration/reopen destruct copies of all seven roots through real durability
consumption and compare exact returned native items, including zero-refund controls.
Full native NBT equality is required after restoration and another reopen; the
absent archive must remain identical over repeated saves and expose no native
live components. Loaded copies must regain worn Phase and respect global off.
Reopened/restored copies also pass a real shared incoming-wear request: the
88,680-FE wallet pays 200 FE with durability, settings, clocks and source history
unchanged. Only detached test copies are worn; the preserved barrel baseline is
not modified by this check.
Two additional Blazegold/Eclipse orientations carry explicit Lava/global switches,
keyboard/mouse/location preferences, FE and native progress in historical sources.
Their full roots and archives pass the same repeated-absence/restoration/reopen
and ordinary TCP snapshots. Restored copies retain protection/settings and run
a fresh checked ritual after re-enabling, without changing the saved baseline.
The existing generic recovery/death controls are reused, not expanded into a new
missing-mod matrix. During `write`, `absent` and `restore`, additional barrel
copies travel in ordinary inventory packets to an independent hidden/muted TCP
client and are compared completely; they are cleared before the generic death
witness. Restoration reads the saved barrel, not a newly composed fixture.

Reports/logs use `recovery-jdt` under the existing baseline `build/reports/` and
`build/verification/` directories. Require every selected stage's `server.ok`,
`jdt-recovery.txt`, the connected stages' `client.ok`, no failures/unexpected
errors and the driver's `matrix.ok`. That marker names only the selected subset.
No screenshots, indev artifacts or prepared owner world are used. Consolidated
owner acceptance is recorded separately in the private plan. The focused Lava
and incoming-wear checks above remain separate from broader charger discovery.
Refund consolidation uses these same worlds/packets, not another lifecycle driver.

## Just Dire Things Decoy action and clock

The maintained dedicated profile exercises the packaged production adapter, not
the research candidate. Gameplay bindings and the HUD use separate connected
profiles, not this dedicated action gate:

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:runJustDireFoundation -PleggingsJdtDecoy=true --offline --console=plain
```

Uses catalog-pinned JDT 1.6.11, no indev artifacts, client, screenshots or manual
fixture world. Reports are under
`NeoForge/build/reports/<baseline>/jdt-decoy/`: require `server.ok`,
`foundation.txt`, `decoy-action.txt` and no `server.failure.txt`.
Native controls cover both tiers/orientations, nominal FE versus discounted
payment, native entity ownership/attraction/lifetime, real cancellation and
staged partial-debit rollback, slot replacement, worn-only phases/completion
sounds, both-output inherited clocks, paid tier changes and invalid lockouts.
The malformed-clock cases intentionally emit one bounded preservation warning.
The sound probe checks native emission calls, not manual audibility. The partial
transfer probe changes only the test handler request; production owns rollback.

## Just Dire Things Decoy HUD and feedback

The maintained connected profile compares the actual native overlay's extraction
against independently constructed native leggings, using the packaged products:

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyJustDirePassives -PleggingsJdtHud=true --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyJustDirePassives -PleggingsJdtHud=true -PleggingsJdtBoots=true --offline --console=plain
```

Add `-PleggingsJdtFault=hud` to either command to corrupt only the owned Leggings
HUD slot argument. Both healthy and refused runs retain a transparent outer
equipment wrapper. Healthy runs require both products' guards/icons; refused
runs require no Leggings icon, one bounded refusal warning, unchanged Boots
icons and healthy settings, production activation, ticking and native sounds.

Uses catalog-pinned JDT 1.6.11, ordinary item synchronization, an independent
hidden-before-GLFW/muted client and disabled NeoForge early window. Run these
profiles sequentially. No screenshots or prepared owner world are needed.
Reports: `NeoForge/build/reports/<baseline>/jdt-hud[-boots][-hud]/`; require fresh
`server.ok`, `client.ok`, `connected.txt`, `settings-security.txt`,
`decoy-feedback.txt`, `decoy-hud.txt`, three `case-<n>.ok` acknowledgements and
no failure files. The matching `build/verification/<baseline>/<profile>/`
directory contains endpoint logs and driver `connected.ok`.

The server casts through the production action, then shortens two fixture
counters to one tick so natural worn ticks perform the active/inactive/cleared
transitions. Native sound-helper calls must emit summon, active completion and
readiness once each; this is not an audibility claim. The client checks exact
textures/coordinates/UVs/sizes, both tiers/output owners, effective Eclipse
parameters, maximum-positive bounds, foreign/invalid clock filtering, read-only
roots and shared icon positions with Boots. Invalid clocks intentionally emit
one bounded preservation warning, separate from the injected HUD refusal.

For final bytecode guard regression, the real healthy current-Boots client export
is under `build/run/<baseline>/jdt-hud-boots/client/.mixin.out/class/` at
`com/direwolf20/justdirethings/client/overlays/AbilityCooldownOverlay.class`.
Pass its absolute path as `-PleggingsJdtHudClass=<export>` to
`:MismatchedLeggings:NeoForge:test --tests '*JustDireCooldownHudShapeTest'`, and
as `-PjustDireCooldownHudTransformedClass=<export>` to the corresponding Boots
test. These declared inputs enable final-wrapper positive/negative controls;
without them, final-export tests are explicitly skipped. Native entry controls
use the catalog fixture independently.

## Just Dire Things Decoy consolidation

Reuse the maintained foundation lifecycle, native-world recovery, input and HUD
profiles above; the Decoy spike and all of its executable wiring are retired.
No separate release-graph driver or manual fixture world is required.

The input-security preflight clears nearby decoys left in its disposable world
by a previous connected run before counting fresh casts. The success marker
records that initial cleanup count; repeated runs need not reset the world.

The bounded closure uses `.114` foundation/recovery and standalone HUD, plus
current-Boots input and HUD controls. The foundation lifecycle and the five
`leggingsJdtRecovery` stages above now preserve an installed Decoy, edited
switch/key and active clock through actual workstations, saved-world reopen and
JDT disappearance/restoration, including ordinary client inventory packets.

The smaller `.99` floor uses these existing gates, not the full historical
compatibility or injected-fault matrix:

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:runJustDireFoundation -PleggingsJdtDecoy=true '-Pneoforge_version=26.1.2.99' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyJustDirePassives -PleggingsJdtPresentation=true '-Pneoforge_version=26.1.2.99' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyJustDirePassives -PleggingsJdtHud=true '-Pneoforge_version=26.1.2.99' --offline --console=plain
```

Use the ordinary foundation `leggingsJdtAbsent=true` gate and standalone
`:MismatchedLeggings:RuntimeTests:<loader>:verifySkeleton` on both loaders for
optional-absence loading. Finish with relevant Common tests and
`:MismatchedLeggings:verifyPackaging` on normal `.114`, restoring ordinary
artifacts. All clients retain the existing hidden/muted contract. Inspect
scoped errors/warnings and profile-specific markers, not just process exits.
Owner save/rejoin and matching-loader dedicated acceptance is recorded
separately in the private plan.

## Silent Gear source tooltip acceptance

The bounded maintained profile exercises the packaged production source appender,
not a candidate renderer or complete native-event replay in production:

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgState -PsgTooltipClient=true -PsgFoundationGraph=alone --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgState -PsgTooltipClient=true -PsgFoundationGraph=boots --offline --console=plain
```

This is one `write` stage in the existing state driver, not a state/release matrix.
The dedicated server pays for six inverse mixed outputs: named/lore SG + vanilla,
lined SG + unequal SG, and coated SG + a native magnetic upgrade. The `boots`
graph adds two paid current-Boots outputs and verifies that product's own native
source adapter as well. Ordinary chest
menu packets carry the full roots/caches to an independent hidden-before-GLFW,
muted client; the early loader window stays disabled. No indev JARs or screenshots
are required. Shared catalog artifacts are downloaded/cached by the maintained
resolver; run profiles sequentially.

The maintained acceptance compares structured components/styles from the independent
native SG event oracle with production insertion into the complete mixed tooltip.
It checks compact/Ctrl/Ctrl+Shift/Alt/combined branches, normal/advanced flags,
nonempty native upgrade summaries, sources with no ordinary lines, identities/
IDs/lore/separators and unchanged root/source snapshots. Scoped baseline suppression
never renders a replacement block. Capture-only window polling exercises native
keybindings, and the existing recalculation witness requires zero recalculations;
fixture setup is outside that observation scope. Settings/mappings are restored.

B adds vanilla-style mode and P/T/C rebinding, independently hidden groups/source/
root, missing/empty caches, unresolved part references, Broken-source controls and
later healthy positives. The native hidden-group oracle deliberately uses summary-
free main/lining controls; a separate positive requires a nonempty upgrade summary.
The normal profile expects exactly one bounded malformed-source diagnostic, not
a global presentation failure. Rebinding also controls/restores SG's description
`KeyMapping` down state, which SG reads for ordinary keys rather than modifier polling.

Missing-properties controls check the complete normal tooltip and the isolated
advanced production appender. NeoForge's existing advanced durability details
can indirectly make SG rebuild missing properties on a disposable source copy;
this exceptional pre-existing route is deferred. The profile does not claim
zero recalculations for that complete F3+H path or repair persisted source caches.
The reason is the cost/scope of safely persisting SG's wider derived writes,
not a general prohibition against populating caches during reads.

Use isolated `-PsgTooltipVariant=binding` or `formatter` for a failure at native
class binding or after native scratch-list population. Each must try once, publish
no partial block, stay disabled on repeated hover and preserve ordinary/root output,
Boots' independent appender when present, and an actual gold-source Brilliant
query. The tripwires are scoped to Leggings production captures, not the independent
native oracle or Boots. `-PsgTooltipVariant=absent` stages no SG/Lib and checks
ordinary mixed tooltips without resolving the optional bindings. Repeat focused
native/failure boundaries with `'-Pneoforge_version=26.1.2.99'`; restore `.114`
afterward. Do not run these profiles concurrently or expand them into a release graph.

Evidence is under `NeoForge/build/reports/<baseline>/sg-state-<graph>-tooltip[-<variant>]/write/`:
`tooltip-samples.json`, `tooltip-client.txt`, `tooltip-compact.txt`, `state.txt`
and normal server/client success markers. Matching `build/verification/<baseline>/<label>/`
holds child logs and fresh bounded-profile `matrix.ok`. Expected native diagnostics
are one server Bonsai optional-recipe error and the two pinned client Stone Anvil
subtitle errors. Normal clients require exactly one malformed-source warning;
fault clients exactly one presentation-disable warning. Absent profiles require
neither native errors nor SG warnings. These are exact per-profile allowances,
not permission to ignore unrelated adapter failures.

As an optional helper, `tooltip-manual.txt` includes the absolute source world path and
copy-to-`saves` instructions. The generated world is under
`NeoForge/build/run/<baseline>/sg-state-<graph>-tooltip[-<variant>]/server/world`.
Copy it only after the test server exits. A saved barrel at **5 81 5**, above a
stone platform, contains paid inverse roots, native controls and prepared missing/
empty/Broken-source examples. `/tp @s 8 82 8` reaches it. No production debug command
or test item/component is needed; unresolved part-reference probes are unsaved
automatic controls, not distributed manual fixtures.

The owner completed the visual checklist in the existing indev world on
2026-11-11; copying this generated world was not required. Reserve manual-world
preparation/guides for difficult setup such as properties unavailable through
crafting, rather than every checklist. Automatic disposable worlds are separate.

The private [implementation plan](../local-docs/SILENT-GEAR-TOOLTIP-IMPLEMENTATION.md)
owns actual execution status and separate owner visual acceptance. Structured
captures do not claim pixel/physical-input or save/rejoin acceptance. The relevant
existing Aether and Aquaculture presentation regressions are run separately, not
silently included in this profile's `matrix.ok`.

## Silent Gear cure contracts

For naturally acquired ATM material traits and both packaged products, use the
separate [ATM: Compat material, persistence and presentation gates](docs/silent-gear-atm.md). The smaller profiles
below intentionally omit the addon and retain synthetic Poison/Wither acquisition.

The maintained foundation profile tests packaged production Cure Poison/Wither
through real server inventory ticks and one actual server resource reload. No
research candidate participates:

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgCureVariant=normal -PsgFoundationGraph=alone --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgCureVariant=normal -PsgFoundationGraph=boots --offline --console=plain
```

These traits have **synthetic acquisition**: shipped SG data assigns neither cure
to a material/recipe. Tests install them in native gear properties, then perform
paid composition. Native and mixed inverse/duplicate/distinct sources check
LEGS and each hand on ticks 11/12, idle/wrong-slot/non-player/mismatched-level and
invalid/suspended negatives, exact removal/leaf counts, disposable root copies
and unchanged histories/Luck. The non-player control must acquire both targets
first. Native forced-HEAD activation is preserved; mixed HEAD is inactive.
Separate native/mixed Boots retain their own ticks, with no actor-global dedup.

Use one isolated `sgCureVariant` per run:

- `compatible`: harmless native-leaf NOPs remain admitted.
- `proof`: only Leggings' final permission placeholder is corrupted. All four
  cure lanes decline with one warning each; the two baseline acquisitions,
  native/Boots and Void Ward remain independently checked.
- `target`: Poison's current cancellation target becomes Luck. Admission rejects
  it before callback and permanently declines only Poison, preserving Wither.
- `definition`: Wither's current effect list becomes unsupported; only Wither
  declines, preserving Poison.
- `callback`: a test-only hook fails after the native Poison removal. That mutation
  remains, Wither still runs, and later ticks/reload never retry Poison.

All native-data mutations are restored. Admission also checks missing/duplicate/
foreign effects, single exact target, definition/instance conditions and maximum
level through the actual private binding, without adding a public test API.
A retained root must read new effect receivers after real reload; previously
declined IDs stay declined. Observers neither rewrite the native leaf nor grant
readiness. Exactly two existing Bonsai optional-recipe errors are expected for a
native run (initial load and one reload); no unrelated error/refusal is accepted.

`sgFoundationAbsent=true` checks quiet absence without reload;
`'-Pneoforge_version=26.1.2.99'` selects the focused floor boundary. Run profiles
sequentially; cached catalog artifacts are independent of indev. Evidence is
`NeoForge/build/reports/<baseline>/sg-foundation-<graph>-cure-<variant>/`
(add `-absent` after the graph when selected), with `foundation.txt`/`server.ok`
and matching verification logs/fresh `matrix.ok`. This is controlled server
acceptance; the [connected profile](#silent-gear-remaining-effects-connected-acceptance)
below owns potion synchronization. Owner gameplay review remains separate.
No client or screenshot is needed for these B profiles; item ticking is already
server-only by the native `inventoryTick(..., ServerLevel, ...)` entry point.

## Silent Gear Void Ward contracts

The maintained foundation profile exercises the packaged production LEGS query
extension, without a research candidate:

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgVoidVariant=normal -PsgFoundationGraph=alone --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgVoidVariant=normal -PsgFoundationGraph=boots -PsgEffectsOrder=before --offline --console=plain
```

Use `sgEffectsOrder=after` for the other actual sibling transformation order.
Only a disposable product copy changes priority; original packaged products stay
unchanged. `sgVoidVariant=compatible` inserts harmless native-tick instructions;
`permission` and `event` corrupt only the owned Leggings permission/event-argument
forwarding before final proof. They must decline only Leggings Void Ward
with one matching diagnostic, preserving native/Boots positives and independent
Brilliant/defensive readiness. The test plugin never grants readiness. Unit proofs
also reject destroyed original-result forwarding; a refusal does not restore an
incoming native value already overwritten by a foreign transformation.

Native Tyrian Steel Void Ward I, paid inverse/duplicate sources, exact native
push/potions, strict height boundary and two successive qualifying native events
are checked. Held/idle mixed items, wrong slots, bare/count-two/foreign/malformed,
suspended/quarantined and no-trait roots contribute nothing; ordinary negatives
do not disable later positives. A native piece forcibly placed in HEAD retains
its original all-armor-slot query behavior. Original pushes are witnessed, not
replayed. Roots/source histories and unrelated effects remain unchanged.

Add `sgFoundationAbsent=true` for quiet optional absence, or
`'-Pneoforge_version=26.1.2.99'` for the focused floor boundary. Keep variants and
other feature mutations isolated; run profiles/baselines sequentially. Evidence
is in `NeoForge/build/reports/<baseline>/sg-foundation-<graph>[-absent][-<order>]-void-<variant>/`
and matching verification logs/fresh `matrix.ok`. These are controlled server
event tests, not connected motion/potion or owner gameplay acceptance. Use the
connected profile below for production synchronization; the executable spike is retired.

## Silent Gear remaining-effects connected acceptance

This bounded maintained profile exercises packaged production Void Ward and
Cure Poison/Wither over a real dedicated TCP connection, without a research
candidate. Run the two graphs sequentially using cached catalog artifacts:

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgState -PsgRemainingClient=true -PsgFoundationGraph=alone --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgState -PsgRemainingClient=true -PsgFoundationGraph=boots --offline --console=plain
```

The existing state driver runs only `write`. Native Tyrian Steel LEGS establish
the rescue baseline before paid inverse mixed outputs; current Boots adds joint
mixed armor and mixed-FEET-only controls. Consecutive samples settle on real
ground before ordinary teleport/release. Native callbacks alone supply rescue:
observers verify exact push parameters, at most one original push per real tick,
actual rise and synchronized Levitation/Slow Falling, without fixing a total
rescue count. Both products' independent final guards must be ready.

Nine cure samples establish synthetic native baselines in LEGS and each hand,
then both paid mixed orientations in those slots. Each sample observes Poison
and Wither on both peers while idle, their removal by real selected inventory
ticks, and their reappearance after returning the item to idle. Luck and complete
root/source data remain unchanged. Per-tick removal cadence must match the native
baseline; packet coalescing need not expose a one-frame removed effect icon.
Fixtures add synthetic traits, not stock acquisition recipes.

The client is hidden before GLFW creation and muted, with the early loader window
disabled. No screenshots, client motion/effect injection or production debug
commands are used. Controlled proof/failure/reload and focused `.99` evidence
remain in the foundation profiles above; this profile does not repeat that matrix
or claim save/rejoin acceptance. One existing Bonsai optional-recipe server error
and the two pinned Stone Anvil client subtitle errors are expected. No Silent
Gear refusal warning is accepted.

Evidence lives in `NeoForge/build/reports/<baseline>/sg-state-<graph>-remaining/write/`:
`remaining-server.txt`, `remaining-client.txt`, full-root sample acknowledgments
and normal `server.ok`/`client.ok`. Matching verification child logs and fresh
`matrix.ok` certify only this bounded connected profile, not a release graph.

For owner gameplay checks, copy the generated disposable server world from
`NeoForge/build/run/26.1.2.114/sg-state-boots-remaining/server/world` and follow
`remaining-manual.txt` in its report directory. A saved barrel at **5 81 5** holds
native/paid inverse Ward leggings, synthetic cure leggings and native/mixed Ward
Boots. Use copies/backups for void trials; Resistance is not void protection.
Saving/reopening and same-loader dedicated reconnect are separate owner checks,
not coverage of this single-stage automatic profile. The owner confirmed the full
remaining-effects gameplay/save/rejoin checklist on 2026-11-11.
The complete executable remaining-effects spike, old flags and loader shim are
removed; only private historical findings/reports remain.

## Silent Gear defensive contracts

The maintained foundation profile verifies production Heat Resistant/Bounce
incoming reductions and Bounce's native fall/retaliation query contributions,
with independent contracts. No research candidate is loaded.

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgDefenseVariant=normal -PsgFoundationGraph=boots -PsgEffectsOrder=after --offline --console=plain
```

Use `sgFoundationGraph=alone|boots`, and `sgEffectsOrder=before|after` to check
both actual application orders with current built Boots. The normal product JAR
is unchanged; only a disposable staged copy receives the alternate test priority.
`sgDefenseVariant=compatible` adds inert instructions before final proof;
`routing`, `fall-query` and `retaliation-query` corrupt only the corresponding
owned route before final proof. Each must refuse exactly its own group with one
matching diagnostic, preserving the other groups, Boots' incoming reduction and
its single ordinary mixed-FEET fall bill. The witness never grants readiness.
`heat-definition` refuses only Heat's unsupported definition, retaining Bounce
and the independent query contracts even after that data is restored. `callback`
fails the second selected invocation: the piece must publish no partial result,
revoke incoming availability and never retry the hit.
`safety` requires current Boots and corrupts only its owned fall-gate permission
route before final proof. Boots must refuse safe fall wear, and mixed FEET must
receive no Bounce scheduling/sound/cancellation/payment, even from native peers.

Native Crimson Iron Heat IV/slime-lining Bounce I, current definition admission,
finite common-base math, paid inverses/duplicate source selection and unchanged
root history are checked. Production event controls also cover native armor
peers, both mixed slots together, a changed entering amount, the real offensive
GearTool branch, live tags/fresh definition receivers, zero clamp and living
non-player/held/idle/wrong-slot/malformed cases with fixed leaf counts. A native
writer tripwire is calibrated on a sacrificial native piece and rejects mixed
recalculation. Observers target the mod-owned call boundary, never weaken the
audited native leaf or grant readiness. Add
`-PsgFoundationAbsent=true` to the normal variant for quiet optional absence.
The focused floor uses `'-Pneoforge_version=26.1.2.99'`; detailed controls use
`.114`. Research flags and other feature mutations cannot be combined with this
profile. No connected client, screenshot or manual acceptance is implied.

The same maintained run now spans real server ticks. Native Bounce controls
cover both mixed orientations, duplicate sources/slots, a higher native peer,
native/vanilla/empty/mixed FEET, one bill and a real durability-factor band,
ordinary mixed destruction versus native repairable survival, Moonwalker-before-
cost and creative/Unbreakable. Native sound parameters, actual melee retaliation
and projectile/environment/non-player negatives are observed. Negative initial
Y queues exactly one native action; the next registered pre-tick adds its
captured push to changed current motion, and the following tick is stable with
no second charge. Tests never drain the queue or execute its Runnables. Incoming
refusal and each query refusal must leave the other permitted groups functional.

Evidence uses `NeoForge/build/reports/<baseline>/sg-foundation-<graph>[-absent][-<order>]-defense-contract-<variant>/foundation.txt`
and the matching `build/verification/<baseline>/<label>/matrix.ok`. The ordinary
foundation entry point also checks successful child exit, fresh markers and
strict native errors/refusal diagnostics, plus explicit native Bounce event and
next-pre-tick evidence. Foundation setup runs once while the tick driver remains
alive for the deferred observations; ordinary profiles retain their single-stage run.

## Silent Gear connected defensive acceptance (defensive block D)

**Accepted native limitation:** original SG LEGS have no visible rebound on a
separate dedicated client (`rise=0`, two native sound requests, one sound-engine
request). The owner chose to preserve that behavior. The driver observes twenty
real client ticks after landing and requires mixed/native motion parity, not an
artificial positive rebound. See the
[execution record](../local-docs/SILENT-GEAR-DEFENSIVE-EFFECTS-IMPLEMENTATION.md#13-block-d-execution-record--2026-11-11).

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgState -PsgDefenseClient=true -PsgFoundationGraph=alone --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgState -PsgDefenseClient=true -PsgFoundationGraph=boots --offline --console=plain
```

This bounded mode reuses the dedicated TCP state driver, pinned artifact cache
and current packaged products. It runs only `write`, independently of the disk
removal/reinstallation matrix. Native Crimson Iron/slime-lining LEGS and both
paid mixed orientations receive actual lava/wall hits and real zombie melee;
the passive client checks ordinary health/equipment packets and moving attacker.
Natural landings must match native server/client motion, request the native sound
with its normal parameters, cancel damage, pay one FEET bill, and preserve LEGS/source history.
The Boots graph includes mixed FEET with and without an SG source. No test
manufactures rebound motion or invokes the native deferred queue.

Clients are hidden before GLFW creation, muted and have early loader windows
disabled. No screenshot or owner acceptance is implied. Save/rejoin remains an
explicit owner check; D adds no saved data or extra persistence matrix.
Evidence is `NeoForge/build/reports/<baseline>/sg-state-<graph>-defense/write/`
(`defense-server.txt`, `defense-client.txt`, fresh sample acknowledgments) and
the matching `build/verification/<baseline>/<label>/matrix.ok`. The driver
requires successful child exits, no failure markers and strict pinned native
diagnostics: one server Bonsai parse error and exactly the two known client
Stone Anvil subtitle errors; no Silent Gear proof refusal is accepted.

The executable defensive spike and its candidate sources/configuration have
been retired. Production foundation controls above remain maintained.
The owner separately confirmed the complete manual defensive checklist on
2026-11-11, including prepared-item save/reopen and dedicated rejoin, closing the
bounded plan. Those manual results are not implied by running this profile.

## Silent Gear magnet binding and dispatch (magnet blocks A/B)

The maintained foundation runner checks the optional production magnet binding
and actual mixed-item inventory callbacks, without loading the research
candidate. Run sequentially from the repository root:

```powershell
.\gradlew.bat :MismatchedLeggings:NeoForge:test --tests '*SilentGearMagnetShapeTest' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgMagnetVariant=normal --offline --console=plain
```

Use `-PsgFoundationGraph=boots` for current packaged Boots and
`-PsgEffectsOrder=before|after` for the existing disposable priority/order control.
`-PsgMagnetVariant=compatible` adds native NOPs; `callback` (standalone only)
adds a runtime-identical but unaudited native call; `proof` removes only Leggings'
readiness method, preserving Boots/native behavior. The two refusal variants
require exactly one Leggings magnet warning. `definition` removes the second
selected effect before real item dispatch, requiring zero partial queue writes;
`late` throws at the mod-owned boundary after the first real native call, requiring
bounded revocation without replay, rollback or foreign queue cleanup. These two
runtime refusal variants also require exactly one magnet warning and may run with
current Boots. `-PsgFoundationAbsent=true` omits
SG/Lib and requires quiet unavailable readiness. Quote the floor argument as
`'-Pneoforge_version=26.1.2.99'`; restore normal `.114` outputs afterwards.

Reports/verification reuse `sg-foundation-<graph>...-magnet-<variant>` beneath
`NeoForge/build/{reports,verification}/<baseline>/`. Require fresh `foundation.txt`,
`server.ok` and `matrix.ok`, successful bounded exits, no failure marker and the
existing strict diagnostics. The profile keeps its unconnected fixture player's
origin and neighboring chunks forced before entity-query checks, then releases
them on exit. No connected client is launched by this server-only gate.

Native recipe/construction positives and native item ticks are independent of
the mixed production route. Both paid orientations exercise Magnetic/Greedy alone,
combined and duplicated; the lower-level Magnetic II duplicate is explicitly a
fixture, not a stock recipe. A test-only witness counts actual mod-owned native
invocations and snapshots disposable carriers without modifying native code or
granting readiness. Slot/actor/invalid/no-source negatives, native filtering,
sphere/range/vertical/delay/prevention/crouch, overlapping native/mixed/current-Boots
ticks, real native trait-resource reload and retained paid roots are checked.
Root/source/equipment snapshots and the existing recalculation witness guard
read-only dispatch. Existing foundation/repair/live-state/Brilliant controls and
a representative Wielder-plus-magnet root remain independent. This is dedicated
server dispatch acceptance using synthetic native level-post events, not connected
client movement/pickup, natural equipment ticking or source-detail tooltip support. See the
[implementation record](../local-docs/SILENT-GEAR-MAGNET-IMPLEMENTATION.md).

Automatic magnet A acceptance passed on 2026-11-10: eight scoped `.114`/`.99`
present/order/compatible/refusal/absence profiles, 18 targeted SG units, runtime
compilation and both-loader packaging. Normal `.114` outputs are restored.
A's original inert-route assertions are superseded by B's actual item dispatch;
connected-client acceptance and full spike retirement are documented in C below,
with owner acceptance tracked separately.
Automatic B acceptance passed on 2026-11-10: `.114` standalone/current-Boots
normal, current-Boots definition/late/proof refusal, quiet standalone absence,
and focused `.99` current-Boots normal. The targeted 18 SG unit tests pass
(zero failures/errors), both-loader packaging is verified, and normal `.114`
product/runtime outputs are restored. A's unchanged order/harmless-edit and
floor-absence evidence remains applicable without repeating its entire matrix.

## Silent Gear connected magnet acceptance (magnet block C)

Use the existing dedicated state driver in its bounded magnet mode, not the full
state lifecycle matrix. Run the two graphs sequentially:

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgState -PsgMagnetClient=true --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgState -PsgMagnetClient=true -PsgFoundationGraph=boots --offline --console=plain
```

This mode uses only `write`, disallows wearer/infusion/later-state stages, and
isolates worlds and evidence under `sg-state-<alone|boots>-magnet`. Server/client
JVMs contain packaged Leggings/nested Things, pinned SG/Lib and optionally current
packaged Boots. The client is hidden before GLFW creation, remains muted and
requires a dedicated TCP connection. There are no screenshots or indev inputs.

Six samples cover native Magnetic/Greedy and both paid mixed orientations. The
server waits for actual equipment/teleport receipt before spawning items; normal
player/item ticks and SG's registered post-level handler alone drive attraction.
It compares early mixed trajectories against the corresponding native sample,
then requires exact ordinary diamond/gold pickup counts, an observed pickup-delay
negative and retained dirt (Greedy filter or `PreventRemoteMovement`). The client
independently observes entity movement, removals, inventory counts and unchanged
received roots. Moving roots to idle stops attraction of a newly spawned item;
existing momentum is not forcibly reset. The current-Boots graph also wears a
magnetic mixed FEET pair for one Magnetic overlap sample, moving both roots idle
before its stop check. No test invokes a magnet callback/queue flush, teleports
an item, injects client velocity or synthesizes movement/pickup packets here.

Require `magnet-0.ok` through `magnet-5.ok`, `magnet-server.txt`, `magnet-client.txt`,
both endpoint `.ok` files and `state.txt` in the `write` report directory, plus
`verification/<baseline>/sg-state-<graph>-magnet/matrix.ok`. The driver requires
bounded successful exits, no failure markers and its strict native diagnostics:
one server Bonsai recipe ERROR and one client missing translation for each of
the two native Stone Anvil subtitles (no resource reload in this mode).

The entire executable magnet spike, Gradle include/apply, source path, run/tasks,
reflection entry and candidate-only properties are retired. Its useful independent
unequal-vector tracker arbitration/drain control now lives in
[MagnetDispatchChecks](NeoForge/src/main/java/games/alejandrocoria/mismatchedleggings/test/silentgear/MagnetDispatchChecks.java),
alongside the maintained A/B native controls. Historical measurements remain in
the [exploration](../local-docs/SILENT-GEAR-MAGNET-EXPLORATION.md#7-bounded-runtime-spike-results),
not as executable research code. C changes no production/API boundary, so reuse
A/B's focused `.99` evidence rather than launching another connected floor matrix.

Automatic C acceptance passed on 2026-11-10: both `.114` connected graphs and
the current-Boots dedicated/quiet-absence regressions. All six sample markers,
endpoint reports and driver matrices are fresh. The unchanged 18 SG unit results
remain green; both-loader packaging/default compilation pass. Recursive inspection
of eight product/nested JARs found no test/spike/SG implementation, and no compiled
magnet candidate remains. Normal `.114` outputs are retained. The owner separately
confirmed the complete [plan checklist](../local-docs/SILENT-GEAR-MAGNET-IMPLEMENTATION.md#7-validation-scope-and-owner-checklist)
on 2026-11-11, closing the bounded magnet plan.

## Silent Gear foundation (block A)

Maintained dedicated-server checks load packaged production Leggings and optional
current Boots, with pinned SG `4.2.3` / Silent Lib `11.2.0` from the shared resolver.
No research candidate is enabled. Production wearer behavior is now active;
its focused C fixtures are documented below. Run profiles sequentially:

```powershell
.\gradlew.bat :MismatchedLeggings:NeoForge:test --tests '*SilentGearFoundationTest' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgFoundationGraph=boots --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgFoundationAbsent=true --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgFoundationGraph=boots '-Pneoforge_version=26.1.2.99' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:Common:test :MismatchedLeggings:NeoForge:test :MismatchedLeggings:verifyPackaging :MismatchedBoots:NeoForge:assemble --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:Fabric:runSkeletonServer --offline --console=plain
```

Automatic coverage passed on 2026-11-09: four focused unit cases; `.114` native
standalone/current Boots and standalone absence; focused `.99` native/current
Boots; the ordinary Fabric `0.19.5` dedicated skeleton also passes without SG.
The final regression covers all 26 Common and 37 NeoForge cases, including the
four foundation cases. NeoForge's modded unit-test runner reads the pre-existing
Ice and Fire sibling Mixin witness directly from the actual Boots JAR; no sibling
production change or substitute bytecode is used.
Normal `.114` product outputs are restored afterwards. Fresh `server.ok`,
`foundation.txt`, `matrix.ok`, successful bounded child exit and no failure marker
are required. Logs/reports are under `NeoForge/build/{verification,reports}/<baseline>/sg-foundation-<graph>[-absent]/`.
Only the pinned native optional Bonsai recipe ERROR is admitted; absence requires
zero ERRORs and SG refusal warnings fail either profile.

Controls cover paid Workbench extraction in either order and read-only previews,
native equipped Light/Flutter, durability/history conservation, Magic Armor's
default/explicit policy/native player limitation, one/two-sided independent
clocks, inverse orientation, already-oxidized inputs, native conditions, trim
preservation of live clocks distinct from source history, missing/copied state,
sticky managed overrides, typed root/network roundtrips and malformed native
payment/network negatives. Unit cases also cover exact-entry conflict metadata,
codec limits and existing explicit TOML policies. No live trait dispatch, client,
disk-reopen or missing-source recovery acceptance is inferred from block A.

## Silent Gear root wear and repair (block B)

The same `verifySgFoundation` gate now runs maintained production B checks after
A's paid composition controls. It uses pinned native SG/Lib, independently
seeded native item controls and the registered Leggings item callbacks. No
research candidate or Wielder dispatch is enabled. Run profiles sequentially:

```powershell
.\gradlew.bat :MismatchedLeggings:NeoForge:test --tests '*SilentGearEffectShapeTest' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation --offline --console=plain
foreach ($order in @('before', 'after')) {
    .\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgFoundationGraph=boots "-PsgEffectsOrder=$order" --offline --console=plain
}
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgFoundationGraph=boots -PsgEffectsOrder=after -PsgEffectsVariant=compatible --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgFoundationGraph=boots -PsgEffectsOrder=before -PsgEffectsVariant=repair --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgFoundationGraph=boots -PsgEffectsOrder=after -PsgEffectsVariant=wear --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgEffectsVariant=wear-delta --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgFoundationAbsent=true --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgFoundationGraph=boots -PsgEffectsOrder=after '-Pneoforge_version=26.1.2.99' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:Common:test :MismatchedLeggings:NeoForge:test :MismatchedLeggings:verifyPackaging :MismatchedBoots:NeoForge:assemble --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation --offline --console=plain
```

`EffectsChecks` covers Renew/Stellar chance/cadence, idle/worn eligibility,
healthy/creative/Unbreakable, duplicate and unequal levels, unmatched native
conditions and both orientations. Wear controls exercise all five definitions,
all combined Malleable/Brittle roll outcomes, zero/small wear, one real root debit,
Unbreaking, armor hits and ordinary exhaustion vs native broken survival. It also
checks the existing Eternal non-damageable projection and actual XP-orb Mending.
A calibrated native recalculation witness and complete root comparisons prove
read-only carriers/history and no full native gear recalculation in B dispatch.

Order profiles change only config priority in a disposable packaged Leggings
copy and assert the actual sorted mixin order; original products are untouched.
`compatible` inserts harmless NOPs and runs the full gate. `repair` makes only
Leggings' repair capture call opaque. `wear` alters only Leggings' proof body,
which must fail final publication. Both refuse twice with exactly one warning,
leave the other feature active, and prove actual Boots repair/wear on both roots.
`wear-delta` separately changes the shared native addition into subtraction and
requires wear refusal in standalone. All transformations have actual class
markers; these variants never set production disable flags directly.

Automatic B coverage passed on 2026-11-09 for every profile above. The complete
Common suite (26 cases), NeoForge suite (39 cases, including two new local-shape
cases), both-loader packaging and current Boots assembly also pass. Original
`.114` products were restored after `.99`, then standalone native and absent-SG
profiles passed again on final code.

The ordinary no-SG profile also exercises real item tick/wear dispatch and
native-independent state codecs. Reports/markers use
`NeoForge/build/{verification,reports}/<baseline>/sg-foundation-<graph>[-absent][-variant][-order]/`.
Only the pinned optional Bonsai recipe ERROR is admitted with SG. Absence requires
zero ERRORs; refusal modes admit exactly their expected single Leggings warning
and reject any sibling warning. C extends this gate below; D's persistence/client
matrix and owner gameplay acceptance remain pending.

## Silent Gear live armor and oxidation (block C)

The maintained `verifySgFoundation` gate also exercises C through the packaged
mixed item's inventory callback. Sources and native controls are independent
copies; research candidates remain disabled. Run profiles sequentially:

```powershell
.\gradlew.bat :MismatchedLeggings:NeoForge:test --tests '*SilentGearLiveShapeTest' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgFoundationGraph=boots -PsgLiveInfusion=true --offline --console=plain
foreach ($variant in @('boundary', 'definition')) {
    .\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgFoundationGraph=boots "-PsgLiveVariant=$variant" --offline --console=plain
}
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgFoundationGraph=boots '-Pneoforge_version=26.1.2.99' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgFoundationAbsent=true --offline --console=plain
.\gradlew.bat :MismatchedLeggings:Common:test :MismatchedLeggings:NeoForge:test :MismatchedLeggings:verifyPackaging :MismatchedBoots:NeoForge:assemble --offline --console=plain
```

`LiveStateChecks` covers native bone/quartz stale-wear vs explicit recomputation,
both orientations with average/maximum/separate policies, actual root wear and
XP-orb Mending, maximum changes, final-wear creation/recomposition, equipped
armor and frozen policies. Unchanged ticks, attribute queries and tooltips must
perform zero native recalculations and preserve the complete root. An admitted
definition change must refresh without damage changes. External managed edits,
removals and later numeric coincidences keep sticky ownership overrides;
unrelated modifiers/components survive owned refresh.

Clock controls cover selected/idle cadence, unequal one/two-sided clocks, native
Polished transition, already-oxidized inputs, coating, pending native work and
the repeated native Oxidized-I reset. Boundary counters are **accelerated fixture
inputs**, not changed production timings. Terminal Oxidized III is supplied
separately; no normal reachability is inferred. A computed Chipping/copper fixture
isolates the unchanged tick immediately following a phase change. Trim keeps live
lane orientation/clocks and the original source histories.

The `boundary` profile installs a competing native oxidation write at startup.
Final local admission refuses the changed call surface **before invocation** on
an explicitly preinitialized valid root fixture; it does not pretend that this
JVM can safely create a new copper root. `definition` changes the second source's
native armor definition after initialization. Both retain the complete previous
root, produce exactly one C warning across repeated ticks, and prove that B repair
and current Boots oxidation still work. Native scalar/write validation also
checks every admitted clock callback before any root publication. Focused unit
controls read the actual pinned native methods, admit harmless NOPs, and reject
changed callback calls or number math.

The ordinary matrix retains Eternal's existing non-damageable projection plus
the product's independent Eternal/Soulbound flags, including a real zero-maximum
refresh sample/codec. This is not an additional native FA lifecycle claim.
`sgLiveInfusion=true` adds pinned Undergarden `0.9.8` on `.114`, proving its actual
registered live root-only reserve survives armor refresh/recomposition. The
synthetic player then uses an embedded network channel for native attachment
events. No native infusion mod is required on the focused `.99` graph.

Markers/diagnostic rules are unchanged. Labels append `-live-boundary`,
`-live-definition` or `-infusion`; reports include the exact C controls exercised.
Automatic C coverage passed on 2026-11-09 for the profiles above, together with
all 26 Common and 41 NeoForge unit cases and both-loader packaging. Normal `.114`
product artifacts are restored after the focused `.99` run.
D owns disk-reopen/recovery, client synchronization consolidation and owner
gameplay acceptance. No C result claims those gates or full SG trait support.

## Silent Gear persistence and synchronization (block D)

`verifySgState` uses one disposable saved world and independent dedicated game
JVMs for `write,reopen,absent,absentagain,restore,reconnect`. SG and Silent Lib
are physically removed and reinstalled between loads. Run sequentially:

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgState --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgState -PsgFoundationGraph=boots -PsgLiveInfusion=true --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgState -PsgFoundationGraph=boots '-PsgStateStages=write,reopen' '-Pneoforge_version=26.1.2.99' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:Common:test :MismatchedLeggings:NeoForge:test :MismatchedLeggings:verifyPackaging :MismatchedBoots:NeoForge:assemble --offline --console=plain
```

The four paid roots retain transitioned unequal copper lanes, worn armor,
non-default maximum policy and a sticky external armor removal. Paid donor
repair/enchantment and trim precede saving, retaining external Soulbound flags
and, on the `.114` infusion graph, native root-only reserve `53/3600`. Full raw roots and complete source
components are compared after disk reopening; repeated absence must preserve
the raw suspended archive. Bare/vanilla controls use the same saved-world loader.
No migration, new packet or production backup mechanism is added.

`write`, `absent`, `restore` and `reconnect` each launch a separate hidden/muted
TCP client. It compares complete received item snapshots, actual equipped armor,
ordinary inventory/equipment moves and read-only normal/advanced queries.
Representative native source item/waist/leg/trim/glint submissions repeat after
resource reload. Player items are also compared across restart/reconnection.
These checks do not certify pixels or replace the owner's gameplay checklist.

Reports: `NeoForge/build/reports/<baseline>/sg-state-<graph>[-infusion]/<stage>/`.
Logs and full-run `matrix.ok`: matching `build/verification/` directory. Every
stage requires fresh markers, bounded successful exits and no failure marker.
Native servers admit only the pinned optional Bonsai recipe ERROR. Native TCP
clients require exactly the two known SG Stone Anvil subtitle ERRORs at startup
and again after resource reload (four total), independently documented in
[Boots' native diagnostics](../../MismatchedBoots/RuntimeTests/docs/silent-gear.md#known-native-diagnostics-and-acceptance-records).
Absence requires zero ERRORs and all profiles reject SG refusal warnings.
For targeted reruns, `-PsgStateStages=reopen` selects existing-world stages and
writes `subset.ok`, without claiming the complete matrix. `write` resets only
its resolved disposable profile. `write/manual-fixtures.txt` contains chat-sized
native part commands, parsed and crafted by the real server for Light/Flutter,
Renew, Malleable/Brittle, Chipping/Crushing and copper. They are prepared test
materials, not a survival-acquisition promise. The fixture world
`build/run/<baseline>/sg-state-<graph>[-infusion]/server/world` contains the saved
barrel at `0 65 0`; its copper clocks are explicitly accelerated.
Restore normal `.114` artifacts after `.99`.

Automatic D coverage passed on 2026-11-09: all six stages/four actual TCP
clients on `.114` standalone and current Boots + infusion; focused `.99` current
Boots write/reopen/client/idle continuation. Full A/B/C, local C/B refusals, quiet
absence, the remaining set proof, Common (26)/NeoForge (41) unit cases and
both-loader packaging pass. Normal `.114` products are restored, followed by
a final standalone native gate. The owner separately confirmed the complete
manual checklist on 2026-11-09, closing the bounded attributes/state plan; see
[the acceptance record](../local-docs/SILENT-GEAR-STATE-IMPLEMENTATION.md#d-owner-acceptance--2026-11-09).

## Silent Gear wearer foundation

Wearer A's independent native/API controls are maintained by `WielderChecks`,
`BrilliantChecks` and `SilentGearWearerFoundationTest`. The original isolated
set proof was superseded by production C and completely retired in wearer D,
including its Gradle apply, constructor branch and metadata entry. Historical
measurements remain in the [private execution record](../local-docs/SILENT-GEAR-WEARER-IMPLEMENTATION.md#10-block-a-execution-record--2026-11-10).
No research dispatcher, mixin, task or property is needed.

## Silent Gear Brilliant (wearer block B)

The maintained `verifySgFoundation` gate traverses the packaged production item
and `PiglinAi.isWearingSafeArmor`, alongside existing repair/wear/live-state
regressions. `sgBrilliantVariant` adds pinned AllTheModium/AllTheOres/GeckoLib to
verify actual ordinary positive results even with SG absent or refused.
Run profiles and baselines sequentially:

```powershell
.\gradlew.bat :MismatchedLeggings:NeoForge:test --tests '*SilentGearWearerFoundationTest' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgBrilliantVariant=normal --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgBrilliantVariant=normal -PsgFoundationGraph=boots --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgBrilliantVariant=compatible -PsgFoundationGraph=boots --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgBrilliantVariant=callback --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgBrilliantVariant=proof -PsgFoundationGraph=boots --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgBrilliantVariant=normal -PsgFoundationAbsent=true --offline --console=plain
.\gradlew.bat :MismatchedLeggings:NeoForge:test --tests '*SilentGearWearerFoundationTest' :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgBrilliantVariant=normal -PsgFoundationGraph=boots '-Pneoforge_version=26.1.2.99' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgBrilliantVariant=proof -PsgFoundationGraph=boots '-Pneoforge_version=26.1.2.99' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgBrilliantVariant=normal -PsgFoundationAbsent=true '-Pneoforge_version=26.1.2.99' --offline --console=plain
.\gradlew.bat :MismatchedBoots:NeoForge:assemble :MismatchedLeggings:NeoForge:assemble --offline --console=plain
```

Both paid orientations, duplicate/plain/conditional sources, missing SG live
state, malformed/bare/suspended/quarantined/foreign/wrong-slot roots and held/idle
copies are covered. A calibrated recalculation tripwire and full stack/equipment
snapshots witness the read-only boundary. The final callback fault preserves its
runtime answer through an opaque result; the independent own-proof fault leaves
the native callback and current Boots usable. Each refuses only Leggings Brilliant
with one warning; ordinary gold/AllTheModium still pass. `compatible` inserts a
callback NOP and an unrelated executable method. No Wielder/set candidate runs.

Reports and logs use `sg-foundation-<graph>[-absent]-brilliant-<variant>` under
`NeoForge/build/{reports,verification}/<baseline>/`. Require fresh `server.ok`,
`foundation.txt`, `matrix.ok`, no failure marker, bounded successful child exit,
quiet SG absence and exactly one warning in either refusal profile. The gate
admits only SG's pinned optional Bonsai recipe ERROR when SG is installed.

## Ice and Fire damage and Lightning (block A)

Maintained **server-only** production checks use real `hurtServer`, the native
Pre-event results and actual health loss. They enable no damage or Tide candidate.
Native dependencies come from the shared resolver's Ice and Fire `2.2`,
Uranus `3.0-alpha.1` and Jupiter `2.4.3` pins; actual current Boots is optional.
Run profiles and baselines sequentially:

```powershell
.\gradlew.bat :MismatchedLeggings:NeoForge:test --tests '*IceAndFireDamageShapeTest' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyIafDamage --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyIafDamage -PiafDamageGraph=boots -PiafDamageOrder=after --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyIafDamage -PiafDamageGraph=boots -PiafDamageVariant=damage-flow --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyIafDamage -PiafDamageGraph=boots -PiafDamageOrder=after '-Pneoforge_version=26.1.2.99' --offline --console=plain
```

`iafDamageGraph=alone|boots` selects actual packaged products.
`iafDamageOrder=before|after` instruments only the staged Leggings mixin config's
priority to 900/1100, around unchanged Boots' 1000. A test extension inspects the
actual sorted application set; requested flags alone do not establish order.
`iafDamageVariant=normal|compatible|damage-class|damage-flow|lightning-item|lightning-flow|absent`
selects the native graph, compatible executable/HEAD-result additions, a changed
LEGS Troll class/exact Lightning item, a runtime-identical opaque local predicate,
or quiet native absence. Mutations run after ordinary mixin selection, so the
final proof must independently refuse. Each refused family must warn once;
native positives and Boots' independent damage/set/Tide readiness remain checked.

All 30 sources, native/both orientations/duplicates, mixed Troll/Dragon sources,
three breaths/projectiles, invalid/suspended/foreign roots, incomplete/incorrect
Lightning sets and joint LEGS/FEET protection traverse the real event bus.
Source snapshots and actual equipment identity must remain unchanged. Focused
native-bytecode tests additionally refuse changed entity/slot/class/item/branch/
coefficient/consumer, missing/ambiguous targets and incomplete API, while allowing
relocated locals and other-slot result chains. Native balance constants remain
native; no copied formula, extra damage listener or global identity alias is used.

Require `server.ok`, `damage.txt` and
`NeoForge/build/verification/<baseline>/iaf-damage-<graph>-<order>-<variant>/matrix.ok`;
reports use the matching `build/reports` directory. Unexpected ERRORs, Boots
refusals, missing markers, bad exits and timeouts fail the gate. Empty native
config overrides preserve native defaults without first-run Jupiter errors.
Restore ordinary `.114` outputs afterward. These checks establish no Tide
activation, client/rendering/lifecycle or owner acceptance; see the B section below for Tide
checks and C for the remaining consolidation.

## Ice and Fire native Tide (block B)

Maintained server-only production checks use the resolver pins from block A and
real `ServerPlayer.doTick`, with no candidate tick or replacement effect engine:

```powershell
.\gradlew.bat :MismatchedLeggings:NeoForge:test --tests '*IceAndFire*' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyIafTide --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyIafTide -PiafTideGraph=boots -PiafTideOrder=after --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyIafTide -PiafTideGraph=boots -PiafTideVariant=count --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyIafTide -PiafTideGraph=boots -PiafTideOrder=after '-Pneoforge_version=26.1.2.99' --offline --console=plain
```

Run profiles/baselines sequentially. `iafTideGraph=alone|boots` selects actual
packaged products; `iafTideOrder=before|after` changes only the staged Leggings
Tide config's priority to 900/1100, around unchanged Boots' 1000. A test extension
checks Mixin's actual sorted application set. No production Boots dependency or
concrete sibling-handler recognition is introduced.

`iafTideVariant=normal|compatible|count|entry|base|publication|receiver|absent`
selects normal behavior, bounded compatible result chains on all four slots,
an altered own LEGS hook, opaque extra native entry work, extra base tick work,
a tampered true/final publication getter, a wrong-slot fixed receiver binding,
or quiet native absence. Count/publication/receiver refuse only Leggings Tide;
shared unsafe entry/base work refuses both independent Tide owners. Every native
profile retains real damage/Lightning `hurtServer` positives. Unit tests also
cover incomplete/changed API, missing/ambiguous predicates, native provenance,
carrier alias/mutation, effect/count/wetness/dispatch changes, missing publication
and overridden inherited base proof. Tests load actual compiled hooks and the
packaged Boots final proof in both edit orders.

Native-versus-mixed comparisons include both orientations, all seven Tide colors,
duplicate sources, native neighbors, mixed LEGS/FEET without originals, inventory/
wrong-slot/bare/malformed/suspended/foreign controls, actual immersion/drying,
rain without immersion, stronger external effects, controlled native effect veto,
removal and natural expiry. They compare ordered effect calls and the complete
codec state (including hidden effects), require one real worn-root tick and the
native per-piece refresh count, and preserve actual equipment/source contents.
Native wrong-slot class counting stays upstream-owned.

Require fresh `server.ok`, `tide.txt` and
`NeoForge/build/verification/<baseline>/iaf-tide-<graph>-<order>-<variant>/matrix.ok`;
reports use the matching `build/reports` directory. Bad exits/timeouts, ERRORs,
unexpected refusal diagnostics and missing markers fail verification. Refusals
emit one warning per affected owner. Absence leaves the Item checkpoint uninstalled.
Restore normal `.114` outputs after floor checks.

The entry proof intentionally rejects unfamiliar extra work, carrier access,
whole-method wrappers and nonempty base ticks, including harmless additions
outside its small grammar. Bounded result callbacks remain third-party behavior;
their purity or intentional-veto semantics are not certified. Final publication
observes Mixin export after MixinExtras, without claiming protection from later
loader transformers, mutating export extensions or redefinition. These tests
establish no client transport, saved-world lifecycle, rendering or owner acceptance;
block C and the final owner checklist remain separate.

Ice and Fire 2.2's native Tide option is checked off/on against original armor.
The same maintained server fixture exercises all four independent Scale/Steel
option combinations, dual-family sources counting once and Troll protection
disabled. Both product adapters retain the audited beta.3 grammar, while current
runtime acceptance uses the catalog's 2.2 publication.

## Ice and Fire presentation and lifecycle (block C)

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyEquipped -PleggingsIceAndFire=true --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyEquipped -PleggingsIceAndFire=true -PleggingsBoots=true --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyIceAndFire --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyIceAndFire -PleggingsBoots=true --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyIceAndFire -PleggingsBoots=true '-Pneoforge_version=26.1.2.99' --offline --console=plain
```

Run graphs/baselines sequentially; repeat the focused equipped profile with the
same `.99` override and restore normal `.114` outputs afterward. The equipped
profile automatically checks all 30 native sources whenever Ice and Fire is loaded:
29 replacement models, 13 decorated waists, 120 both-orientation moving/crouched
trimmed native/dyed-leather pairs, exact ordered native materials, live foil,
GUI/first/third-person item textures, and actual resource reload. Supported pairs
must use split `LeggingsView` submissions. Native normal/advanced descriptions
retain exact Component text/styles under their source, including duplicate-source
controls, with no root duplicate or mutation. No render-spike flag is needed.
Require fresh `ice-and-fire-render.txt` and `ice-and-fire-tooltip.txt` alongside
the equipped profile's server/client markers and `matrix.ok`.

`verifyIceAndFire` seeds a dedicated world with three paid native compositions
and six paid repairs/trims. A separate hidden/muted client JVM reads all six
complete roots from the saved barrel, exercises the real damage/set consumers,
then checks equipment/effect packets on the actual player. Both Tide orientations,
optional mixed Tide Boots without originals, disconnect/save/reopen, preserved
UUID/history, unequip/natural expiry, inventory inactivity, re-equip and drying
are covered. Snapshots for re-equipping are read from the reopened server's
registry lifetime. This is a connected integrated-server lifecycle gate;
packaged dedicated multiplayer belongs to the separate final owner checklist.

Require fresh `server.ok`, `client.ok`, `ice-and-fire-lifecycle.txt`,
`ice-and-fire-saved.json` and `ice-and-fire-session.txt` under
`NeoForge/build/reports/<baseline>/iceAndFire[-boots]`, plus the matching
`build/verification/<baseline>/iceAndFire[-boots]/matrix.ok`. ERRORs, adapter
refusals, missing evidence, timeouts and bad exits fail the gate. Native config
files contain empty override objects to retain defaults without first-run
missing-file errors. Inputs use the shared hash-pinned resolver; clients remain
hidden before GLFW creation, muted, with the NeoForge early window disabled.

The executable `spikes/leggings-ice-and-fire` candidate is retired. Historical
measurements remain in the [dated research record](../local-docs/ICE-AND-FIRE-COMPATIBILITY-SPIKE.md);
maintained A/B refusals and absence controls remain independent of C.

The 2026-11-09 C record passed the two `.114` lifecycle/equipped graphs and the
current-Boots `.99` graph, with fresh required reports and matrix markers.
Post-retirement `.114` damage/Lightning flow, Tide count/shared-entry refusals,
both native-absence graphs, ordinary NeoForge/Fabric dedicated startup and
both-loader packaging also passed. Normal `.114` outputs are restored. The owner
confirmed the final NeoForge tests passed on 2026-11-09, closing the bounded
plan; see the [accepted implementation checklist](../local-docs/ICE-AND-FIRE-COMPATIBILITY-IMPLEMENTATION.md#7-owner-checklist-and-closure).

## Mystical Agriculture Awakened set recognition

The joint server-only fixture exercises packaged Boots/Leggings on each loader,
with the existing shared resolver's exact MA/Cucumber pins. Run loaders and
baselines sequentially:

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:Fabric:verifyMysticalAwakenedSetMatrix --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyMysticalAwakenedSetMatrix --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyMysticalAwakenedSet '-PawakenedGraph=both' '-Pneoforge_version=26.1.2.99' --offline --console=plain
```

Restore normal `.114` outputs afterward. The matrix runs twelve isolated cases:
native armor, Boots alone, Leggings alone and both products; a compatible HEAD
observer; independently opaque/ambiguous FEET and LEGS predicates with both
products installed; and quiet MA/Cucumber absence for each nonempty product graph.
The native control installs no armor product or set adapter; standalone Things
only satisfies the existing fixture's core dependency. Production native
dependencies remain optional. No indev directories or client processes are used.

For a single case use `verifyMysticalAwakenedSet` with
`awakenedGraph=native|boots|leggings|both`,
`awakenedVariant=normal|compatible|boots-opaque|leggings-opaque|boots-ambiguous|leggings-ambiguous`
and optional `-PawakenedAbsent=true`. Refusal variants require their product;
absence requires the normal variant.

Both outputs/orientations, one/two matching sources, ordinary Supremium, invalid/
suspended/foreign roots, incorrect slots and inventory-only sources/roots are
compared through the native set predicate. An observer enters the original
growth consumer without cancelling its body: complete sets dispatch exactly at
ticks 20/40 during forty ordinary equipped-stack tick calls per piece. Missing/
incorrect HEAD/CHEST/LEGS/FEET and config-off controls refuse growth. No assertion
depends on one random crop-growth attempt succeeding.

Loaded per-product final-export proofs verify each local edit; Mixin's ordinary
debug export precedes these extensions and is not final-readiness evidence.
The joint normal case also applies the actual packaged adapters in both orders
to native classes, defines both resulting classes in isolated classloaders and
executes their set predicates and native tick/growth bodies throughout the
eligibility/cadence/config matrix. Receiver-free static test bridges preserve all
native tick instructions; the fixture verifies that the receiver is unused before
creating them. Installed growth also uses the ordinary production transformation
pipeline. Focused inherited Fire
Resistance/Luck and real-break left-owner refunds run for both outputs of each
installed product, including every refused set boundary.

Reports: `<Loader>/build/reports/<baseline>/awakened-set-<graph>-<variant>[-absent]`.
Require `server.ok`, `set.txt` and matching
`build/verification/<baseline>/awakened-set-<graph>-<variant>[-absent]/matrix.ok`.
Unexpected errors, unrelated augment/refund refusals, missing markers, bad exits
and timeouts fail the gate; each incompatible product must warn exactly once.
This is automated server evidence, separate from the
[owner handoff and dated results](../../../local-docs/MYSTICAL-AGRICULTURE-AWAKENED-SET-IMPLEMENTATION.md).
It does not certify native particles visually, config-file reload behavior,
runtime clients or owner acceptance.

## Mystical Agriculture inherited effects (block A)

This maintained profile uses packaged Leggings and the resolver-pinned original
NeoForge MA/Cucumber or independent Fabric port. Its mixed effects are production
code; it enables no research candidate. The production refund observer from B
is also present; this effects profile does not certify its refund matrix. The
executable research fixture and all its launch hooks have been retired.

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyMysticalEffects --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:Fabric:verifyMysticalEffects --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyMysticalEffects '-PleggingsMaGraph=current' '-PleggingsMaFocus=lifecycle' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:Fabric:verifyMysticalEffects '-PleggingsMaGraph=current' '-PleggingsMaFocus=lifecycle' --offline --console=plain
```

Run profiles/loaders/baselines sequentially. `leggingsMaGraph=alone|current`
selects Leggings alone or current packaged Boots. `leggingsMaFocus=full|lifecycle|consolidation`
selects the real keyboard movement matrix or focused effects/cache checks.
`leggingsMaVariant=normal|compatible|armor|equipment|health` selects unmodified
native operations, an unrelated instruction, or a runtime-identical but unproved
local seam; use `lifecycle` and `alone` for refusal variants. Armor refusal affects
only Luck; equipment refusal affects Health Boost/Speed/Step Assist; health refusal
affects only Health Boost. Native items and independently proved families remain
positive controls. Each refusal must produce exactly one diagnostic per affected
family in the client process; the seed server does not initialize bindings.

`-PleggingsMaAbsent=true` omits both optional native artifacts and checks ordinary
composition/client startup with quiet absence. `-Pneoforge_version=26.1.2.99`
selects the supported floor; restore normal `.114` outputs afterward. No indev
instance or published Boots binary is needed by A; the unchanged published refund
matrix belongs to B.

Each profile seeds a disposable dedicated world, then starts a hidden, muted
integrated client before GLFW creation. Native input/movement/attribute packets
connect that real client player to the integrated server. Source/selection checks
cover all 22 IDs, all six source tiers/capacities, strongest selection in both
orientations, duplicate occupied purchases, unknown/unsupported IDs, malformed
slots/roots and unchanged histories. Live armor checks cover all seven armor
families (Absorption III, Fire Resistance, Luck III, four debuff removals), native
and both mixed orientations, carried/hand/wrong-slot controls and the shared
exclusive 9600-tick Absorption boundary. Equipment-list order is compared to native.

Normal/compatible lifecycle checks exercise Health Boost I/III/V, Step Assist,
crouching, native-to-mixed same-rank replacement, stronger-to-weaker replacement,
unequip and genuine near-exhausted Health V breaks with full health. Native and
mixed Boots controls retain their lower entitlement after Leggings removal/break;
the client checks synchronized attributes and liveness independently. Refusal
variants run only the short native/mixed/removal control sequence.

Full movement measures forward/strafe/sprint/crouch/ordinary-airborne scenes with
empty native, Speed I/III and both mixed orientations. Both loaders must demonstrate
a native positive in the four grounded scenes and mixed/native equality. The
current Fabric port fixes its older lack of acceleration; the air control must
remain negative. Equality alone is not functional Speed acceptance. Water and
creative flight are not certified.

Reports: `<Loader>/build/reports/<baseline>/mystical-effects-<graph>-<variant>`
with optional `-absent`/`-lifecycle` suffixes. Require both phase `.ok` markers,
`movement.txt`, and `matrix.ok` in the matching `build/verification/...` directory.
Partial samples are diagnostic only. Unexpected runtime ERRORs, binding/refund
refusals, bad exit, missing markers and timeouts fail verification. This profile
establishes no refunds, native table support, actual saved mixed-item reopening,
dedicated-client transport, rendering or owner acceptance.

## Mystical Agriculture conserved refunds (block B)

This maintained **server-only** profile loads the selected packaged armor products with
resolver-pinned original NeoForge MA/Cucumber or the independent Fabric port.
It enables no research candidate or second shrink router. Run profiles, loaders
and baselines sequentially:

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyMysticalRefunds --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:Fabric:verifyMysticalRefunds '-PleggingsMaGraph=current' '-PleggingsMaOrder=after' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyMysticalRefunds '-PleggingsMaGraph=current' --offline --console=plain
```

`leggingsMaGraph=alone|boots|current|core` selects Leggings alone, Boots alone, both
current products or independent Things without either armor product.
The historical `published` positive is refused by the verifier: use the native
rejection command above for unchanged Boots 1.0.0, not a refund gameplay run.
`leggingsMaOrder=before|after` selects the shared MA observer's priority 1100/900,
on either side of the core JDT wrapper's 1000 when JDT is present. The second
order builds a standalone **test-only Things JAR**: only its MA annotation priority
and descriptor version (next patch, for native selection over nested copies)
change. Neither armor JAR is rewritten, and normal Things outputs are untouched.
The fixture checks the actual exported owned stages, priorities, absence of
legacy product hooks and live final readiness. Both products use independent
normal-initialization registrations and product-local typed purchase receipts.

`leggingsMaRefundVariant=normal|compatible|flow|decline` selects the normal final code,
unrelated NOP instructions, or an opaque but runtime-equivalent broken predicate.
The last must refuse shared mixed MA refunds with one expected core diagnostic:
ordinary consumption, the native refund positive and independent selection stay
active. `decline` requires `current` and native MA: only the registered Leggings
capture returns no receipt, while Boots still runs its complete actual-break
matrix and the shared marker remains ready. It is quiet receipt refusal, not a
simulated native binding exception. Use these controls separately.
`-PleggingsMaAbsent=true` checks ordinary actual
breaks and quiet optional absence. `-Pneoforge_version=26.1.2.99` selects the floor;
restore normal `.114` outputs afterward.

The fixture uses actual `ServerPlayer` instances with test packet listeners in a
disposable dedicated world. It exercises both orientations, weaker owned purchases,
two equal purchases in distinct valid slots, empty/ordinary sources and unchanged
history. High-tier break fixtures remove only the live root's `UNBREAKABLE`
component to exercise damageable survival destruction; source snapshots remain
exact. Real native inventory insertion and accepted `ItemEntity` overflow spawns
are observed. Timing witnesses reject delivery before consumption. Malformed slots,
unknown IDs, insufficient tiers, bare roots and copied root components cannot
invent refunds. Cancelled/throwing calls, pre/post source mutation, replacement,
movement between slots, damage mutation, creative/spectator changes, direct
deletion, removal, nonterminal wear, same-root/nested-root reentry and cancelled/
throwing delivery are checked. Aborted calls must not leak into later genuine
breaks; dispatched purchases are never retried. Both products are worn and broken
on the same player in coexistence cases, preserving each purchase separately.

Reports: `<Loader>/build/reports/<baseline>/mystical-refunds-<graph>-<order>-<variant>`
with optional `-absent`; require `server.ok`, `refunds.txt` and `matrix.ok` in the
matching `build/verification/...` directory. Unexpected runtime ERRORs, unexpected
shared/effect/binding refusals, bad exits, missing
markers and timeouts fail verification. This is bounded actual-break evidence,
not dedicated-client transport, saved-item reopening, arbitrary drop pipelines,
Tinkering Table support or owner acceptance; broader consolidation is covered below.

The shared-observer consolidation adds exact restoration through each product's
existing archive codec, followed by real breaks of both orientations. This uses
valid archived patches with native sources available; it does not claim a new
missing-mod world matrix. Existing Boots `verifyMysticalAugmentsLifecycle` and
Leggings `verifyMysticalEffects -PleggingsMaFocus=consolidation` retain separate
JVM save/reopen and subsequent native-purchase refund coverage.

The shared JDT seam accepts `-PleggingsRefundFault=maMarker`: only MA's owned
readiness body is damaged before final publication. Both products must decline
MA refunds, but still refund actually paid JDT upgrades once. `shape` changes
the common consumption flow and may refuse both facilities; `forward` preserves
the audited transparent chain. Each refusal requires exactly its bounded core
diagnostic, not a globally silent or disabled test graph.

The Mixin debug export precedes final-proof extensions. Its stages establish
merged ownership and relative priority; the live marker and real break/delivery
assertions establish permission/refusal. Do not treat the debug file as final
neutralized-handler bytecode. Pure core shape tests separately inspect that
neutralization. The complete shared-refund executable spike is retired; no init
script, alternate adapter or generated-source hook remains.

## Mystical Agriculture presentation and consolidation (block C)

The maintained effects driver also owns production-only consolidation. Run each
loader/graph/baseline sequentially with exact shared resolver pins:

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyMysticalEffects '-PleggingsMaFocus=consolidation' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:Fabric:verifyMysticalEffects '-PleggingsMaFocus=consolidation' '-PleggingsMaGraph=current' --offline --console=plain
```

Use both `alone` and `current` on each loader, with focused current-Boots
`-Pneoforge_version=26.1.2.99`, then restore normal `.114` artifacts. Consolidation
requires native MA/Cucumber and the normal variant. Keep the existing lifecycle
absence/refusal controls and B's unchanged-published-Boots refund evidence separate.

The seed dedicated JVM exercises all six Essence families in both orientations:
paid workbench extraction in either order, paid-partner close and unpaid return,
paid donor anvil/book, native enchanting candidates, crafting/grindstone donor
repair/disenchanting, paid trims preserving native augment history, and actual
native Tinkering Table slot rejection with original armor as the positive control.
It stores four fully composed roots in a world chest and records their full codec
values plus process ID. The second JVM opens that saved world, verifies a different
process and exact root/source history, strongest unions, worn Fire Resistance and
actual connected-player breaks returning precisely each left owner's purchases.

The real client connection retains A's activation/removal, attribute synchronization,
Health V actual-break liveness and lower native/mixed Boots entitlement. The
extended sequence also removes lower Boots first, retaining the stronger mixed
LEGS contribution, then removes Leggings. Consolidation omits the unchanged full
movement matrix: A's native Speed positives on both loaders with current pins
remain the relevant evidence.

Native augment component trees (including style) must occur beneath their original
source, including weaker purchases, with no effective root list. Checks include
ordinary/F3+H, crouch/Shift key state, hidden sources/root and null tooltip player.
All six families render in both orientations and all item contexts with original
textures, live glint and dyed/trimmed leather partners. Native equipment submissions
must retain materials, dye, trims/glint, anatomical leg and nonempty clipped waist
while walking/crouching. Assertions repeat after a real resource reload with a new
native renderer and geometry-cache generation; `presentation-panel.png` supports
bounded visual QA. No new production renderer, tooltip producer or native assets
are added.

Require `server.ok`, `client.ok`, `lifecycle.txt`, `saved.json`, `reopened.txt`,
`movement.txt`, `presentation.txt`, `presentation-panel.png` and `matrix.ok` under
the effects profile paths with `-consolidation`. Missing markers, unexpected runtime
ERRORs and any effect/refund/binding refusal fail the gate. The saved-world handoff
uses a dedicated seed and an integrated client in separate JVMs; it does not claim
dedicated-client transport or owner gameplay/presentation acceptance. The final
[owner checklist](../local-docs/MYSTICAL-AGRICULTURE-AUGMENTS-IMPLEMENTATION.md#7-owner-checklist)
remains separate and was confirmed complete by the owner on both loaders on
2026-11-09, closing the bounded integration. Ordinary no-flag `verifySkeleton`
profiles verify prototype retirement.

## Undergarden Rogdorium state

This maintained **server-only** profile exercises the packaged Boots/Leggings
factories and recomposers, with the small native-state service in their selected
nested Things, plus their independent production Infuser adapters. It does not
activate candidate hooks or change tooltips. The executable infusion spike has
been retired; all checks use maintained fixtures. The fixture module
can stage each product alone or both, never loose product classes or indev
JARs/configuration/worlds.

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyRogdoriumState --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyRogdoriumState '-PleggingsUndergardenGraph=boots' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyRogdoriumState '-PleggingsUndergardenGraph=leggings' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyRogdoriumState '-PleggingsUndergardenAbsent=true' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyRogdoriumState '-PleggingsUndergardenVariant=compatible' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyRogdoriumState '-PleggingsUndergardenVariant=recipe' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyRogdoriumState '-PleggingsUndergardenVariant=menu' --offline --console=plain
```

Default graph is `both`. Add `'-Pneoforge_version=26.1.2.99'` for the supported
floor; restore `.114` with a final default run. Run profiles/baselines sequentially.
The shared resolver downloads/caches the exact Undergarden 0.9.8 pin when needed
and permitted; omit `--offline` to prepare a missing artifact.

Coverage: odd/equal/unequal/empty native creation in both orientations, paid native
infusion of vanilla sources, exact live-state recomposition (including absence,
zero, root-only installation and old-projection equality), real native spending,
native recipe copy, paid workbench output and unpaid malformed/binding refusal,
plus full-stack persistent/stream codecs. The native Infuser is also exercised
through paid mixed processing, manual/Shift-click input, extraction, partial top-up,
old OWNER layouts and absent/zero reservoirs. Bare, suspended, quarantined,
count-two and unrelated items do not gain admission. Slot/fuel restrictions remain
native. Recipe removal, changed ingredients and equivalent replacement/time changes
use the real recipe-manager apply/finalize path with new menus/machines.
Normal native runs also save six roots per installed product in a real chest:
natively spent and paid-refilled balances, synthetic former OWNER/absent-inverse
layouts, explicit zero and a root-only custom capacity. `saved-roots.nbt` is an
independently encoded full-stack oracle. OWNER samples reproduce the old layout;
they are not saves produced by a published 1.0.0 binary. Coexistence compares
native infection and slot spending with both products worn together. Four ordinary
Leggings families additionally exercise actual equipped armor/Froststeel speed.
Codec roundtrips are not multiplayer transport; menu calls do not establish
ordinary-client prediction or visual acceptance.

`compatible` introduces an unrelated instruction and a final boolean peer chain.
`recipe` and `menu` each replace one operand with a runtime-identical but unproved
supplier, testing independent refusal without disabling the other hook or native
armor. Three focused `InfuserShapeTest` unit tests additionally exercise the actual
packaged Boots transformation and Leggings transformation in both orders, duplicate
application, compatible peers and unknown recipe/slot/menu operands atomically.

Reports: `NeoForge/build/reports/<baseline>/rogdorium-state-<graph>[-absent][-variant]/`;
driver logs/`matrix.ok`: matching `NeoForge/build/verification/.../`.
One bounded `Mixed Rogdorium infusion creation refused` warning is expected from
the normal/compatible present-native negative controls; absence must be quiet.
Each isolated refusal expects one guard warning per installed product and no state
warning. Errors, bad exit,
timeouts, failed/missing markers and unexpected refusal counts fail verification.
This state gate opens no client window and establishes no owner visual acceptance.

### Native Rogdorium presentation

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyRogdoriumPresentation --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyRogdoriumPresentation '-PleggingsUndergardenGraph=boots' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyRogdoriumPresentation '-PleggingsUndergardenGraph=leggings' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyRogdoriumPresentation '-PleggingsUndergardenAbsent=true' --offline --console=plain
```

The presentation driver first runs the corresponding state/Infuser server, then
copies its disposable world and exact staged product/native JARs into a client.
The second JVM reopens the actual saved chest on its integrated server thread,
requiring exact full-stack NBT before recomposition and exact live infusion
presence/value, source history and custom name afterward. Derived repair ingredient
ordering is not a live-state invariant. Native absence skips the native lifecycle
fixture without loading its optional classes.
It requires the normal variant; add `'-Pneoforge_version=26.1.2.99'` for a focused
floor check, and restore `.114` afterward. Run graphs/baselines sequentially.
The existing test-only window hook hides the client **before GLFW creation**;
options mute it and disable the NeoForge early display. No screenshots are needed.

Actual normal/F3+H tooltip producers must emit exactly one native live-root line
with native text/style, after the source sections, or no line when zero, absent
or hidden. Both orientations, unequal historical reserves, source display flags,
root-only installation and ordinary native items are covered. Actual registered
decoration rectangles are checked at zero/partial/full charge, with/without the
durability bar; hiding the component tooltip must not hide the independent native
bar. Tooltip/decorator calls must not mutate roots or histories. Assertions repeat
after resource reload; absence must remain quiet.

When Leggings is installed with Undergarden, the four ordinary families also
exercise both item orientations in GUI/each hand, native equipped materials and
trim layers, glint, selected moving legs and nonempty clipped waists while
standing/crouched. These submission assertions repeat after resource reload;
they are not pixel-level or owner visual certification.

Evidence shares the state profile's report/log directories: `presentation.txt`,
`client.ok`, `client.log` and `presentation.ok`. Unexpected runtime ERRORs or adapter
refusals fail the driver; the client disconnects cleanly before stopping.
This establishes actual saved-item reopening, not multiplayer transport, manual
presentation or native menu prediction; those remain separate owner gates.

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyRogdoriumArtifacts --offline --console=plain
```

The artifact gate assembles all six product/core JARs. It rejects bundled native,
test or spike classes and Fabric references to native Undergarden classes, checks
the small Things service/provider boundary, and requires each product to embed
the exact current loader-specific core. This packaging gate does not replace the
core's focused unchanged API-v1 consumer evolution check.

## Aether II old-format persistence

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyAetherPersistence --offline --console=plain
```

The maintained [profile](aether-persistence.gradle) loads both current packaged
products and reads [frozen alpha.4.1 inputs](fixtures/aether-alpha.4.1-mixed.json)
directly through production `ItemStack.CODEC`. There is no test preprocessing,
replacement decoder or prototype hook. The five independent server JVMs cover
`absent`, `absentagain`, `active`, `restore` and `reopened`. No client/window or
manual world is created by this profile. This is complete codec-file persistence,
not the later native-world/container or connected-client acceptance.

The ordinary shared catalog resolves and verifies the pinned alpha.4.2 JAR,
reusing the cache offline. No candidate path or indev artifact is needed.
The persistence driver has no native API imports, and no duplicate old/new
Aether classes are placed on one classpath.

All 12 inputs cover both products/orientations, absent/default versus explicit
set components, unequal and duplicate sets, charms/tier, names, damage, repair
cost, merged attributes and opaque custom NBT. Active/restored results must equal
the complete expected encoding; native NBT and JSON agree. Negative cases for
each product cover strict booleans, bad counts/history, absent sources, unreadable
components, removed fields, native/unrelated/bare items and failed conversion
preserving the original archive. Conflicted/quarantined archives remain inactive;
foreign shell edits are not ignored and accepted passive names survive.

Reports/markers are in `NeoForge/build/reports/<baseline>/aetherPersistence/`;
bounded logs and `matrix.ok` are in the matching `build/verification/` directory.
Exactly the two existing native server `Toast` errors are expected in present-mod
stages; other ERRORs fail. No full tooltip calls are made: Nitrogen's separate
server `I18n` defect is neither suppressed nor repaired. This gate claims only
old-data migration/recovery; run sequentially with other runtime profiles.

### Aether II old-container and connected acceptance

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyAetherConnected --offline --console=plain
```

The [bounded lifecycle](aether-connected.gradle) uses both current packaged
products, one disposable world and three independent server JVMs. `seed` loads
the 12 frozen alpha.4.1 roots **without Aether** through production capture and
saves their suspended state in a real barrel. `restore` reinstalls pinned Aether
and reads that barrel from disk, comparing complete restored roots against the
independent expected record encoding. It does not regenerate or replace stored
items with expected values. This is old suspended-container restoration, not an
old Aether runtime or a separately authored alpha.4.1 active-world fixture.

`restore` and `reconnect` each connect a hidden-before-creation, muted real client.
Ordinary inventory/equipment packets must preserve all 12 complete roots, source
histories, names, wear, charms, tiers and custom data. Both mixed orientations
equip together with a native Burrukai helmet: native count=3 and knockback=.2
must agree on server/client. Client normal/F3+H tooltip reads must not alter state.
An ordinary current-family Burrukai mixed pair separately verifies worn transient
attribute rows; custom set overrides in frozen sources do not invent a new
presentation policy. Old equipped roots are restored before saving player state.
Disconnect/restart/reconnect also verifies complete saved player equipment before
the test changes it. No integrated server, replacement packet or presentation
hook is used. The two native server Toast diagnostics remain visible; other
errors or compatibility refusals fail.

World/client data are confined to `NeoForge/build/run/<baseline>/aetherConnected/`;
snapshots and markers are in `build/reports/<baseline>/aetherConnected/`, and
bounded process logs plus `matrix.ok` in the matching `build/verification/` tree.
The seed resets only this disposable profile. It never touches indev worlds and
does not create another owner manual showcase world.

## Aether II production gameplay

```powershell
.\gradlew.bat :MismatchedLeggings:NeoForge:test :MismatchedLeggings:RuntimeTests:NeoForge:verifyAetherGameplay --offline --console=plain
```

Dedicated-server-only coverage of packaged production set recognition, default
charm omission and Alkahest queries. Pinned Aether comes from the shared resolver;
no spike routing, explicit fixture-only omission rules or indev files are used.
Add `-PleggingsBoots=true` for current Boots coexistence or
`'-Pneoforge_version=26.1.2.99'` for a focused floor run. Run sequentially and
restore normal `.114` outputs afterwards; omit `--offline` for initial downloads.

`-PleggingsAetherVariant=sets`, `fluid` or `armor` introduces one unknown local
native operand/result contract in a separate standalone JVM. Native behavior is
unchanged, but only that product domain must decline with one diagnostic;
the other domains and ordinary controls remain functional. `absent` omits Aether
and runs the normal standalone composition server. Default is `normal`; unknown
variants and sibling fault combinations are rejected.

Guard unit tests additionally apply the real packaged Boots set/tier edits in
both orders and reject count scaling/clamping, changed enumeration, receivers
and suppliers before partial edits. Runtime checks cover six sets, native gloves
and transient effect removal, all five armor charms and explicit policies,
complete source histories, unequal tiers, native dropped/both-hand/worn fluid
calls, freeze immunity and invalid/foreign/suspended/count-two negatives.
Native charm/tier fixtures use components, not paid Forge operations.

Evidence is `NeoForge/build/reports/<baseline>/aetherGameplay[-boots][-variant]/`
(`aether-server.txt` for native runs, plus `server.ok`) and corresponding
`build/verification/.../matrix.ok`. The two known native dedicated `Toast` ERRORs
remain visible and exactly counted; all other ERRORs/unexpected refusals fail.
No client window or screenshot is created. This profile does not establish
source graphic placement, visual acceptance or a separate-process save restart.
Keep the early fault plugin ASM-only: its Minecraft-typed receiver belongs in
the separate helper, avoiding premature class loading before common tag mixins.

## Aether II production tooltips

```powershell
.\gradlew.bat :MismatchedLeggings:NeoForge:test :MismatchedLeggings:RuntimeTests:NeoForge:verifyAetherTooltips --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyAetherTooltips -PleggingsBoots=true --offline --console=plain
```

This maintained profile stages packaged Leggings and resolver-pinned Aether, with
optional current Boots; it never activates spike routing/hooks or reads indev data.
A dedicated gameplay server seeds its disposable world, then a hidden/muted client
checks the real tooltip/event/gather/native-factory paths. NeoForge's early window
is disabled and GLFW visibility is false before creation. No IDE run is generated.
Do not run profiles/baselines concurrently. A focused floor run accepts
`'-Pneoforge_version=26.1.2.99'`; restore `.114` outputs afterwards.

Coverage includes six families/both orientations, normal/F3+H identities, lore and
source IDs, native tiers once, Arkenium hint omission, actual idle/incomplete/full
counts and no-player safety. Native transient attributes belong only to the exact
worn LEGS object, once per distinct family after ordinary attributes, never a held
or inventory copy. Installed-only source graphics use actual native client factories;
duplicate instances/order, empty capacity, oversized native-name fallback, independent
visibility, live-root-holder overrides and foreign payloads are controls. Scoped
nested/exceptional calls restore exact source identity. Local formatting/graphics
failure controls preserve proven native containment and unrelated presentation.
The optional sibling case checks native mixed LEGS/FEET counts and both tooltip paths.

For alpha.4.2, the independently guarded native producers are common
`AetherIIEventListeners` → `AetherIIItems.modifyTooltipAttributes` and client
`AetherIIClientEventListeners` → `RenderHooks.addReinforcementTooltip`. The server
also invokes the common attribute event with an active native set, native/mixed
equipment and both flags, checking saved-data immutability. This is not a claim
that full server tooltips work: Nitrogen's separately measured client `I18n`
linkage failure remains outside this profile's common-event acceptance.
Both products' NeoForge guard suites accept an explicit `-PaetherGuardJar=<path>`;
ordinary runs use the single shared catalog pin.

Reports are `NeoForge/build/reports/<baseline>/aetherTooltips[-boots]/`, including
`aether-tooltips.txt`, `aether-tooltip.png`, `server.ok` and `client.ok`; bounded
process logs and `matrix.ok` are under `build/verification/<baseline>/` with the same
label. The screenshot is only relevant integrated tooltip QA, not equipment acceptance.
Exactly the two known native dedicated Toast ERRORs are allowed; other ERRORs and
unexpected Aether refusals fail. Client logs must have zero ERRORs. Unit guards use
the real native producer bytecode and packaged Boots edits in both orders, including
unsupported local producers and atomic refusal of changed source-detail branches.
This does not establish owner acceptance, paid Forge editing or save/restart coverage.

### Aether II consolidated acceptance

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyAetherTooltips -PleggingsAetherConsolidation=true --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyAetherTooltips -PleggingsAetherConsolidation=true -PleggingsBoots=true --offline --console=plain
```

The consolidation switch reuses the same pinned, hidden/muted server/client
driver and isolates its worlds/reports under `aetherCompatibility[-boots]`.
It adds paid workbench extraction in both orders, paid/unpaid close cleanup,
native donor anvil payment, crafting/grindstone admission and source preservation,
paid trims retaining native tiers/charms, and continued native Forge installation
exclusion. A NeoForge FakePlayer avoids fictitious attachment networking when
native smithing advancements are awarded; ordinary offline ServerPlayers have no
real channel and are unsuitable for that native callback.

Both charmed/reinforced output orientations are written to a real chest, saved
by the dedicated server and compared against full registered-codec snapshots
after its copied world is reopened by the integrated server. A registered stack
stream-codec round trip separately checks network-serializable state; it is not a
claim that a real client connected to that dedicated endpoint. Native matching-loader
dedicated synchronization remains in the explicit owner checklist.

The client compares actual native submissions/materials and independently emitted
leg/waist vertices for all six families, both orientations and walking/crouching,
with native styles, dye, trims and root glint. A real resource reload must replace
the native renderer/invalidate product geometry, then pass both those comparisons
and B's integrated tooltip checks again. Only the existing relevant tooltip capture
is made; visual equipment acceptance stays with the owner. Additional evidence is
`aether-lifecycle.txt`, `aether-saved-0.json`/`-1.json` and the expanded
`aether-tooltips.txt`. No executable spike, alternate renderer or asset copy remains.

On 2026-11-08 the owner separately confirmed the complete NeoForge acceptance
checklist: both output/extraction orders and close cleanup, native sets including
mixed LEGS/FEET together, normal/F3+H source presentation, equipment/item appearance
and reload, freeze/Alkahest behavior, ordinary workstations, save/reopen and actual
same-loader dedicated play with Boots present. This completes A/B/C acceptance;
it does not extend automatic coverage or the deferred native transaction scope.

## Roots Classic production rendering

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyRootsRendering --offline --console=plain
```

This maintained profile replaces the rendering spike. It stages pinned Roots
Classic 1.6.7 through the shared artifact resolver/cache, runs a dedicated server
control, then an early-hidden/muted client without IDE configurations. Add
`-PleggingsBoots=true` for current Boots coexistence or
`'-Pneoforge_version=26.1.2.99'` for the floor; run variants sequentially and restore
routine `.114` outputs afterwards. Omit `--offline` for initial downloads.

The packaged production selector is exercised without a test routing hook.
Independent native selected-leg geometry/UV/material controls cover eight ordered
Roots/iron pairs, moving/crouched players, posed/small stands, adult/baby wearers,
queued native models, trim/glint, atomic complete-owner/neutral fallback and real
resource reload. Resource fixtures verify requested-layer priority and missing
alternate layers; a temporarily replaced native extension is restored in `finally`
and must produce one bounded compatibility warning, not an ERROR exemption.
The same pre/post-reload assertions preserve native perk text in each source
section without a duplicate root block, and native item textures in GUI/hand
contexts for all eight pairs.

Reports under `NeoForge/build/reports/<baseline>/rootsRendering[-boots]/` require
`roots-rendering.txt`, one representative `roots-pairs.png` and normal completion
markers. Corresponding bounded logs and `matrix.ok` are under `build/verification/`.
The original native LEGS route is deliberately unchanged and empty in the pinned
graph; explicit native HUMANOID controls are separate references. This profile
does not establish repair/Terra, full-set gameplay or owner acceptance.

## Roots Classic native ticks

```powershell
.\gradlew.bat :MismatchedLeggings:NeoForge:test :MismatchedLeggings:RuntimeTests:NeoForge:verifyRootsTicks --offline --console=plain
```

This dedicated-server-only profile stages packaged Leggings and pinned Roots
Classic through the shared resolver/cache. It uses scoped native RNG controls,
not a replacement repair/Terra algorithm. Assertions cover actual root damage and
the native player attachment, independent repair/Terra rolls, one Sylvan-preferred
receiver per dispatch, immutable sources, healthy/capped Terra, non-player repair,
real equipped/held/backpack inventory dispatch, and invalid/suspended negatives.
No periodic player-regeneration event is posted during controlled callback cases.

Add `-PleggingsBoots=true` for current packaged Boots: both products' distinct
final receiver/helper proofs must exist, each repairs its own root and contributes
Terra independently. The Leggings unit task resolves the same pinned artifact
and tests local stack-consumer guard mutations and owned proof publication.

The profile also invokes both real native staff consumers, checking Sylvan's
single set bonus, Crystal Staff's separate base bonus, Terra payment and uses.
Wildwood healing runs through the native event bus with controlled hit/miss,
health/food/missing-piece controls and no original LEGS/FEET anchors in the
coexistence graph. A compatible independent HEAD wrapper remains active.
Unit tests apply the actual packaged Boots FEET edit before/after Leggings'
LEGS edit on each pinned consumer. The sibling JAR is a test-only dependency.
Normal mode additionally checks repaired inventory/slot-packet round trips,
the native Terra attachment serializer and paid anvil/trim menus, preserving
native Roots-donor crafting/grindstone vetoes. Actual world re-entry is an owner
check; serialization tests are not claimed as a separate-process restart.

Use `-PleggingsRootsTickVariant=receiver` or `helper` for late native stack-consumer
faults: originals still work, mixed calls are refused before mutation, and repeat
attempts must not repeat diagnostics. `absent` omits Roots entirely and requires
quiet ordinary mixed ticks. Default is `normal`; unknown values are rejected.
The additional `staff`, `crystal` and `healing` variants introduce a late unknown
LEGS item consumer only in that native method. Exactly one set adaptation must
be refused, originals and the other consumers must remain functional, and root
tick support must remain enabled.
Variants run in separate JVMs/directories. Use
`'-Pneoforge_version=26.1.2.99'` for the floor and restore `.114` afterwards.

Evidence is `NeoForge/build/reports/<baseline>/rootsTicks[-boots][-variant]/roots-ticks.txt`
plus `server.ok` and corresponding `build/verification/.../matrix.ok`. Unexpected
ERRORs or refusal counts fail the wrapper. This profile creates no client window
or screenshot. Full owner acceptance remains separate from these automatic gates.

## Oritech production compatibility

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyOritechCapture --offline --console=plain
```

This maintained profile replaces the retired research spike. It stages pinned
Oritech/Athena/GeckoLib through the shared resolver, then runs the dedicated
workbench control and a hidden/muted client. Add `-PleggingsBoots=true` for current
Boots coexistence; omit `--offline` for initial downloads. No IDE configurations
are created; one representative equipped panel is captured by the hidden client.

The native original armor renderer is the independent control for production
full/masked source captures. Assertions cover geometry/UV/normals/material/light,
actual wearer/partial tick, owned rig poses, queued A/B/A, stale/reused/changed
context, unsupported pose isolation, API shape guards and rejected submissions.
A controlled missing-leg resource failure is restored in `finally`; real reload
must recover the bridge and reject old captures. The client requires one bounded
compatibility warning despite repeating the resource-failure check. The exact
known Oritech `fluxite` data-map error stays visible; other ERRORs fail verification.

Production pair checks cover Exo on either side, two Exo and ordinary controls,
standing and posed. They verify native leg selection, the ordinary leg/half-waist,
complete Exo owner versus neutral fallback, missing request context and failed
resource epochs. A missing right asset rejects the pair after the left split has
prepared: no partial output may reach the destination before full-owner fallback.
The panel compares native Exo, both orientations and two Exo through the real
production renderer, with mixed Boots equipped when coexistence is enabled.

Consolidated controls compare native armor-layer output with actual moving/
crouched players, small posed armor stands and adult/baby zombies, retaining
queued geometry across rig changes. Native decorated controls preserve Exo's
single custom-geometry pass (no additional equipped trim/glint/outline pass);
the ordinary half retains trim, live-root glint and its outline field. Actual
reload must replace the baked native model as well as recover refused captures.
GUI/hand item geometry and the native source description are checked too.

The dedicated server checks equipped armor and movement-speed values, unequip,
servo selection, unbreakability, source immutability and actual fall damage with
native/mixed Boots positives. Vanilla players have no `flying_speed` attribute:
the native +20% declaration is preserved/averaged to +10% for one source, but it
is not a player creative/Elytra flight-speed feature. Leggings must not acquire
helmet night vision or Boots fall protection by themselves.

Evidence: `NeoForge/build/reports/<baseline>/oritechCapture[-boots]/oritech-capture.txt`
plus `oritech-gameplay.txt` and `oritech-pairs.png`, with bounded logs under
`build/verification/<baseline>/oritechCapture[-boots]/`. Use
the normal `.114` baseline for current Oritech exp13: it requires `.109` or newer,
so the historical exp6 `.99` acceptance is not a present-pin claim.
Run profiles sequentially. Owner acceptance is recorded separately from these
automatic gates; this is bounded Oritech support, not a generic GeckoLib adapter.

## Neo Vitae recognition and direct root operations

The separate [Hellforged guide](docs/neovitae-hellforged.md) covers the maintained
native ritual, Sentient upgrade/Deus, inherited marker, old inverse and logical-side checks, plus paid
workstations, separate-JVM reopen and hidden-client native tint/tooltips/reload
for Leggings alone/current Boots. It does not replace this existing infusion gate
or claim new presentation/persistence coverage.

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyNeoVitae --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyNeoVitae -PleggingsBoots=true --offline --console=plain
```

This bounded **dedicated-server-only** profile uses the current packaged products
and Things' shared artifact resolver for the current Neo Vitae, Modonomicon and
GeckoLib pins. Prefetch the catalog before the first offline run. Use NeoForge
`.114`; the pinned Modonomicon requires `.109` or newer. There is no claim of a
native `.99` run with these dependencies.

`neovitae-server.txt`, `neovitae-composition-server.txt`,
`neovitae-lifecycle-server.txt`, `neovitae-saved.json`,
`neovitae-restart-server.txt` and fresh `server.ok` are required alongside clean
error gates in both JVMs. The recognition/direct-root checks
exercise both source orientations and native leggings controls:

- Native full-set recognition, equipment-change chest-attribute recalculation,
  removal/inventory-only and nearly broken chestplate controls. With Boots,
  neither the feet nor legs slot contains an original Sentient item.
- The actual Hellfire Forge tick, ingredient consumption and Spiritus fuel
  payment for direct root infusion and Blood Mending. Ordinary non-Sentient
  mixed armor is eligible too, without granting Sentient set membership.
- Root-only simulated/committed Spiritus fill, incompatible positive-type
  refusal, draining, empty-container retyping and immutable source history.
- Bare invalid roots do not acquire any of the three projected behavior tags.

The separate composition marker exercises the actual Leggings factory/recomposer
with native components: maximum capacity, conservative compatible charge and
owner retention on positive type conflicts; empty/defaulted/orphan fields and
presence-based Blood Mending, including false markers. Both input orders and
orientations, repeated previews and immutable history are checked. Recomposition
preserves exact live values/presence for spent, empty, retyped, removed and
root-only state, even when equal to old projections. Synthetic source replacements,
conflicting generic `omit`/`share` overrides and malformed refusal verify the
product boundary, not a duplicate of Things' arithmetic unit tests.

The lifecycle check adds four real paid Workbench transactions, both extraction
orders, immutable history and a malformed no-payment control. Native forge ticks
install infusion/Blood Mending with ingredient/fuel debits. Native transfers
exercise simulation, draining, depletion/retyping and incompatible-type refusal.
Real trim/tier smithing, paid anvil, crafting repair and grindstone takes preserve
the live tuple/marker without importing historical source balances. This includes
an infusion installed only after mixing, not just inherited fields.

The first server stores nine complete roots in a world barrel and writes an
independent expectation manifest. The verifier starts a **second JVM** on that
same world, without reseeding it: PID and full stack/history equality are checked,
then native drain, paid trim, empty-container retyping and later infusion run
again. `server.log` and `restart.log` are retained; `matrix.ok` is written only
after both pass. `leggingsNeoVitaeRestart` is an internal child-launch flag, not a
replacement reload command or an independent acceptance gate.

Human set effects/training, equipped EV repair and client tooltips/bars/rendering
remain separate acceptance. The [tag-only checklist](../local-docs/NEO-VITAE-COMPATIBILITY-EXPLORATION.md#7-tag-only-implementation-and-owner-handoff)
and [composition checklist](../local-docs/NEO-VITAE-INFUSION-COMPOSITION-IMPLEMENTATION.md#focused-owner-checklist)
distinguish the two scopes.
No automated client or screenshot is launched by this profile.

## Forbidden Arcanus Aureal and modifier-state validation

Current Boots modifier/adoption checks reuse this packaged harness with
`-PleggingsBoots=true -PleggingsForbiddenBoots=true`; their commands, frozen data,
extra markers and scope are maintained in the
[Boots runtime guide](../../MismatchedBoots/RuntimeTests/docs/forbidden-arcanus.md).
The default profile still validates Leggings independently; the current-Boots
flag is distinct from the historical published-Boots spike below.

Maintained Eternal/Soulbound state, smithing, presentation and recovery checks
replace the retired lifecycle spike. That old experiment has no remaining
property, extra native compile dependency or executable assertion path. The
separate published-Boots load experiment below is explicitly opt-in.

This NeoForge-only profile stages Forbidden Arcanus 2.7.2 and Valhelsia Core
1.1.6 through Things' shared fixture catalog, with pinned download URLs, cached
artifacts and SHA-256 verification. It does not read indev JARs or configuration
and exercises the local authority/transaction adapter over Things' optional native
service. The shared flag value retains the product component ID and its persistent
fields/wire order; moving Java ownership is not a saved-data migration. The
packaged Leggings JAR supplies nested
Things; optional coexistence uses the current built Boots artifact.
The client also stages the existing pinned JEI fixture: Forbidden Arcanus 2.7.2
otherwise logs a native `ClientRecipeSync` / missing `IModPlugin` error on recipe
synchronization. The dedicated endpoint remains JEI-free. This is a fixture-only
upstream workaround, not a new production requirement or viewer acceptance claim.

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyForbiddenArcanus --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyForbiddenArcanus -PleggingsBoots=true --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyForbiddenArcanus -PleggingsForbiddenServerOnly=true '-Pneoforge_version=26.1.2.99' --offline --console=plain
```

After initial downloads, the first command also accepts `--offline`. Run profiles
and baselines sequentially; restore normal `.114` packaging after the floor run.
Omit `-PleggingsForbiddenServerOnly=true` on the floor command to include the
hidden client/presentation/reopen gate, as executed during modifier block C.
Reports use `build/reports/<baseline>/forbiddenArcanus[-boots][-server-only]/`;
launch logs and `matrix.ok` use the corresponding `build/verification/` path.
Fresh `server.ok`/`client.ok` and `forbidden-server.txt`/`forbidden-client.txt` are
required for the phases actually run. The `-server-only` variant cannot establish
client, rendering or saved-world acceptance.

The ordinary server profile additionally requires fresh
`forbidden-modifiers-server.txt`. It checks all none/Eternal/Soulbound input
combinations and both outputs through the actual workbench, authoritative union,
immutable sources, exact native projections, real armor wear and native
death/`PlayerList.respawn`, codecs, root-only state and recomposition. Eternal
removes live durability; Soulbound remains the native scalar projection when both
effects are active. A separate fresh `forbidden-modifiers-smithing.txt` is also
required: real native menus cover independent installation in either order,
both orientations, named/unnamed roots, normal/shift payment and recipe credit,
duplicate/invalid-input refusal, live-vs-historical admission, recipe/tag rebinding
and stale-result rejection. Subsequent trim, anvil rename, grindstone and finite
Soulbound crafting repair preserve the live effects. Native originals remain
controls. The normal hidden client additionally requires
`forbidden-modifiers-tooltip.txt` and `forbidden-modifiers-tooltip.png`. It checks
native translated Eternal/Soulbound root prefixes, custom/source names, ordinary/
Shift/F3+H and EMPTY/null-player contexts, with unchanged root/source components.
The screenshot is one relevant final dual-effect tooltip frame. Actual native
background extraction is observed at `TooltipRenderUtil`, not a synthetic texture
event without an extractor. Native controls, each single effect and both together
pass through the real frame renderer.
With `leggingsForbiddenBoots=true`, the same checks also exercise Boots' own
listener/state and require fresh `forbidden-boots-tooltip.txt`. Invalid/suspended
Boots never gain prefixes, both installed listeners stay product-local, and the
single relevant screenshot ends on a dual-effect Boots tooltip. See the
[Boots modifier guide](../../MismatchedBoots/RuntimeTests/docs/forbidden-arcanus.md).
Inherited and paid single/dual roots in both orientations arrive through real
equipment **and inventory** packets without client-side item/attribute writes.
Save/disconnect/reopen retains installed roots, flags, native scalar projection,
names, prior work, custom state and complete source history in worn/inventory slots.

The optional-absence `verifySkeleton` checks on both loaders reject source-carried
root authority. The existing `verifyRecovery` profile now carries the own flags
through its actual source-removal/reinstallation cycle without loading Forbidden
Arcanus; this checks opaque state preservation, not native effects without the mod.

For actual Forbidden Arcanus source removal and reinstallation, run:

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyRecovery -PleggingsForbiddenRecovery=true '-PleggingsRecoveryStages=write,absent,absentagain,restore,reloaded' --offline --console=plain
```

The isolated `recovery-forbidden` variant stages pinned FA/Valhelsia/JEI artifacts
itself, removes FA/Valhelsia between independent JVMs, and reinstalls them on
restore. A real barrel holds paid Soulbound and dual-effect roots in both
orientations with a native Draco source. Native world saves/loads must suspend
them inertly, preserve repeated absent archives and restore complete paid state/
source history, not only own flag codecs. Each stage requires fresh
`forbidden-recovery.txt`; the existing TCP/death/respawn generic recovery checks
still run. No indev JARs/worlds are used and no new screenshot is added.
On the absent server, NeoForge can report exactly `Encountered unknown or
non-serializable data attachment forbidden_arcanus:aureal. Skipping.` when loading
the returning player. That native player attachment is not an item archive and
is outside the source-removal contract. Only that exact attachment/logger/stage
diagnostic is accepted; any other error-level server/client message fails the
native recovery variant. Whole-item restored-state equality remains mandatory.

On 2026-11-06, modifier C passed `.114` standalone/current-Boots and `.99`
standalone dedicated/hidden-client profiles, the five-stage native-source recovery
cycle above, Common unit tests and both-loader absence profiles. Normal `.114`
packaging/runtime outputs were restored afterward. The relevant dual-effect
tooltip frame was inspected, with native title/background and source separators;
the owner separately confirmed the consolidated NeoForge modifier checklist on
2026-11-06, closing the bounded Eternal/Soulbound integration. Optional manual
dedicated-reconnection/coexistence permutations were not separately reported.

The dedicated fixture compares both native tiers, plain controls, each mixed
orientation, duplicate tiers and Draco/Tyr combinations. It verifies equipped
attributes, immutable source inputs, canonical holders, codec/stream/hash round
trips, unchanged-source recomposition, and unequip/inventory cleanup. It dispatches
one real `PlayerTickEvent.Pre` per world tick for disconnected ServerPlayers,
using the installed mod's event handler and attachment rather than reimplementing
regeneration. Actual resource deltas and the 100-tick cadence are checked over
205 world ticks with empty native storage/headroom. Explicit fractional-policy
controls distinguish attribute composition from native integer truncation.
Coexistence additionally checks additive mixed Boots and Leggings contributions.
`forbidden-native-save.txt` records a native-only control for Valhelsia's
unregistered attribute holder during entity saving. Original Tyr alone reproduces
it; a fresh mixed-only player saves cleanly. Equipping natives before mixed
retains the old native AttributeInstance and its warning. The fixture verifies
that warmed player's real Aureal too; it does not repair upstream entity state.

The hidden/muted client receives actual server equipment/attribute packets for
the native/mixed cases; it never sets client equipment or attributes. Native
base/trim submissions, split waist/leg selection, GUI/hand/fixed item textures and
normal/advanced Aureal tooltip lines are compared before/after a real reload.
A named, damaged Tyr mixed control in inventory and a trimmed dual-effect Tyr
root worn on the player survive native disconnect/save/reopen with a new server/
player, retained UUID, complete source data and Aureal on both endpoints.
Only the relevant modifier tooltip frame is captured; final gameplay, animation,
glint and visual usability remain owner checks. The inherited early-hidden GLFW,
muting and disabled NeoForge early-window contract applies unchanged.
The client intentionally exercises native items before mixed, so its player-save
log can contain that controlled native `attributes` serialization warning even
though the complete mixed item and its sources persist. Unrelated native block-
model missing-texture and NeoForge shader sampler warnings are not armor-render
failures; native/mixed armor material checks remain mandatory. Actual error-level
diagnostics fail this profile, including the JEI linkage error described above.

Eternal/Soulbound effects, smithing and presentation have their own maintained
checks above. Hephaestus Forge transmutation of mixed armor remains outside scope.

On 2026-11-06 the owner confirmed the ordinary armor/Aureal manual checklist,
including regeneration/removal, presentation, normal workstations and save/reopen.
Together with the focused automatic evidence, this closes that bounded review;
it does not extend acceptance to the optional modifiers or mixed forge upgrades.

## Forbidden Arcanus Boots persistence

The [maintained Boots modifier guide](../../MismatchedBoots/RuntimeTests/docs/forbidden-arcanus.md)
covers standalone Boots (`-PleggingsForbiddenBootsOnly=true`) and coexistence
(`-PleggingsBoots=true -PleggingsForbiddenBoots=true`) through this same harness.
It loads checksum-pinned published-writer data through native barrel storage,
then checks complete root/history, real packets and save/reopen without repeated
adoption. A separate actual native-mod removal/reinstallation profile covers
paid effects on both armor products. The executable legacy spike and its codec
replacement have been removed; the frozen writer data remains an active fixture.

## Aquaculture 2 compatibility

The NeoForge-only profile resolves `Aquaculture-26.1.1-2.9.2.jar` through Boots'
maintained artifact catalog, download cache and SHA-256 pin. It uses packaged
Leggings with nested Things and optionally current built Boots, never indev JARs.
The normal profile runs a dedicated endpoint followed by the hidden/muted client.

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyAquaculture --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyAquaculture -PleggingsBoots=true --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyAquaculture -PleggingsAquacultureServerOnly=true '-Pneoforge_version=26.1.2.99' --offline --console=plain
```

Omit `--offline` for initial downloads. Evidence uses
`build/{reports,verification}/<baseline>/aquaculture[-boots][-server-only]/`:
`server.ok`, `client.ok`, explicit failure traces, `aquaculture-server.txt`,
`aquaculture-client.txt`, `aquaculture-tooltip.txt`, `aquaculture-render.txt`,
`aquaculture-render-after-reload.txt`, `aquaculture-panel.png`,
`aquaculture-session.txt` and `matrix.ok`. The
`-server-only` variant has its own
directory/marker and deliberately requires no client evidence; do not report it
as a full client matrix. Run profiles/baselines sequentially and restore normal
`.114` packaging after a floor run.

Disconnected ServerPlayers undergo real inventory/fluid priming and native
`travel` comparisons: 128 vertical-motion samples across both outputs and eight
water/input/game-mode conditions. Strict-root, duplicate-source, wrong-slot,
inventory/non-player, actual break, removal/exit-water, foreign `NoGravity` and
non-default gravity controls exercise production queries, not just a predicate.
Native armor carried/worn cannot cancel the effect; native head/chest positives
stay independent. Current-Boots controls include mixed Neptunium feet without
original leggings. An entity serialization roundtrip checks absence of saved
candidate state, not an actual reconnect/restart. Native-only flag leakage is
recorded separately and is not repaired by this integration.

The early client uses a real integrated server and its normal local network
connection. Only the server sets initial equipment/position once per scene;
keyboard input and ordinary client physics then drive movement. Received equipment,
client/server queries, server-tick progress and bounded position differences are
checked for ordinary sinking, both buoyant orientations, crouch/jump and release,
and unequipping. Native carried armor continues its real tick. The fixture never
forces client position/velocity/gravity. Later phases below add relevant rendering
and real saved-world session checks; this movement phase alone does not replace
dedicated multiplayer or owner acceptance.

The hook targets the fixed Minecraft gravity getter with the ordinary required
injection boundary, not an optional native method. No Aquaculture class is linked;
absence is checked through the existing Fabric and NeoForge `verifySkeleton`
profiles. There is no native-body fingerprint or pretend incompatible-API control.

The client also compares actual native tooltip components/styles for both output
orientations and duplicate Neptunium sources, normal/advanced flags and physical
left/right Shift. The test-only input probe overrides keys only during synchronous
captures. Source IDs stay dark gray before the contribution, hidden source/root
details stay hidden, custom names/lore remain, and descriptions never move to the
root. Captures use an empty context/null player and must post exactly one final
root tooltip event, without replaying source events or changing history.

Live tag removal/restoration uses the native registry tag-reload application,
including a native negative control and an unrelated tagged item. This is not a
datapack-network reload acceptance claim. Current-Boots descriptions are checked
before and after the Leggings adapter's deliberately faulting final invocation.
That last check changes only the fixture JVM's private reflected binding: partial
output/mutations must remain isolated, later calls must not retry and exactly one
`Aquaculture leggings source tooltips disabled:` warning is **expected** in each
present-profile client log, zero on the dedicated endpoint. Unexpected errors or
warning counts fail the profile. Run presentation checks before this intentional
disable if extending the same JVM. The dedicated endpoint separately exercises
the bridge's distribution gate without invoking native client code.

The dedicated endpoint also checks paid Neptunium-ingot repair, Mending/Unbreaking/
Swift Sneak books and trim smithing on native leggings and both mixed orientations,
including real XP/material/template consumption, immutable inputs and no repeat
take. It does not invent an additional Aquaculture workstation or item-icon trim.

After movement, the client compares actual native base/trim/foil submissions,
both split legs/waist orientations, posed geometry, a dyed leather partner and
GUI/hand/fixed item textures. The native item stays a static texture even when
trimmed. Checks repeat after a real resource reload, requiring cache invalidation
and a fresh renderer. One relevant eight-cell panel is generated at 1600x1000;
only the disposable profile's vanilla tutorial is disabled to avoid hiding it.
Clients remain hidden before GLFW and muted throughout.

The final session phase equips a named/damaged/trimmed root, disconnects with
native saving, reopens the same world and requires new integrated-server/client-
player instances with the same UUID. Complete root/source equality and client/
server buoyancy must survive; no native armor is left to mask a stale flag.
An actual unequip update must restore ordinary gravity and sinking. This is a
real in-JVM world/server restart and reconnection, not merely an entity codec
roundtrip, but it does not test an external dedicated server's anti-flight rules.
That check and final gameplay/visual acceptance are separate owner gates; passing
the automatic profile alone does not close the compatibility.

On 2026-11-06 the owner confirmed the complete NeoForge checklist, including
native/mixed movement/coexistence, sustained dedicated buoyancy, reconnection and
server restart, presentation/reload, tooltips and repair/enchantment/trim workflows.
Together with the 2026-11-05 automatic evidence, this closes the bounded integration.

## AllTheModium compatibility

The NeoForge-only gameplay profile resolves AllTheModium 4.1.1, All the Ores
4.0.4 and GeckoLib 5.5.2 through Things' maintained artifact catalog, download
cache and SHA-256 pins. It never reads indev JARs. The normal profile runs a
dedicated endpoint followed by the hidden/muted client. The deliberately broken
tick control remains server-only. Owner acceptance is separate.

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyAllTheModium --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyAllTheModium -PleggingsBoots=true --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyAllTheModium '-Pneoforge_version=26.1.2.99' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyAllTheModium -PleggingsAllTheModiumBroken=true --offline --console=plain
```

Omit `--offline` for initial downloads. Reports and bounded process logs use
`build/{reports,verification}/<baseline>/allTheModium[-boots][-broken]/`, with
`server.ok`, `client.ok`, explicit failure traces and `matrix.ok`; the `-broken`
variant requires only `server.ok`. A's earlier gameplay-only evidence is recorded
in the private implementation plan, not equivalent to the expanded normal profile.

Consecutive server callbacks advance disconnected ServerPlayers through the real
Player inventory/effect tick, with a controlled player-tick counter and a forced
fixture chunk for genuine fluid detection. Native controls cover all three tiers,
both mixed outputs with iron/diamond, duplicate/differing qualifying sources,
20-player-tick cures, unrelated effects, water activation and the dry/unequipped
Dolphin's Grace tail. A test-only optional native-method probe checks exactly one
call on the live stack and no calls for idle, wrong-slot, non-player or invalid
roots. Real piglin and damage/snow consumers check pacification, preserved gold
positives, absence of other armor-piece entitlements and optional independent
current-Boots protection. Root and source snapshots must remain unchanged.

The separate `-broken` process removes the native tick declaration through a
test-only Mixin plugin. It requires zero tick effects, preserved piglin safety and
exactly one production guard warning; it does not patch production readiness or
retry another source. Neither test Mixin applies to ordinary absence profiles.

The dedicated endpoint also checks paid native upgrades from netherite through
all three tiers, both extraction orientations, unrelated root/source-state
preservation, real vanilla/custom trim recipes and the existing average durability,
SAME Unbreakable and INTERSECTION fire-resistance policies. The client compares
native base/trim submissions, split waist/legs, walking/crouching, GUI/hand item
textures and normal/advanced tooltips for all tiers and both orientations before
and after a real resource reload. It reuses the native renderer probe and eight-cell
gallery, producing `allthemodium-render.txt`, `allthemodium-render-after-reload.txt`
and one relevant `allthemodium-panel.png`. Fresh evidence is required. Only the
disposable copied world may have its native backup/join confirmation accepted.

Use the existing Fabric and NeoForge `verifySkeleton` profiles for optional-absence
validation. Routine consolidated presentation/workstation coverage is `.114`;
A's `.99` gameplay boundary remains separate evidence. Do not rerun the historical
Boots compatibility matrix or imply a Fabric-present AllTheModium integration.

On 2026-11-05 the expanded standalone/current-Boots server and hidden-client
profiles passed on `.114`, including paid upgrades/trims and before/after-reload
proofs; the representative panel was inspected. NeoForge `.114` and Fabric
`0.19.5` skeleton absence profiles also passed. The owner separately confirmed the
final NeoForge gameplay/visual checklist on 2026-11-05, closing the bounded plan.
A's earlier `.99` gameplay coverage is not a B client-matrix claim.

## Advanced Netherite compatibility

The optional profile resolves Advanced Netherite 2.4.1 through exact Modrinth
coordinates and verifies SHA-256 before staging; no indev JAR is read. It tests
both ordered outputs, native equipped-player pacification, invalid/inventory-only
controls, hook-only sources and defensive provenance, real datapack tag
removal/restoration on already-crafted roots, native tier-upgrade smithing and
source tooltips in the hidden client.

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:Fabric:verifyAdvancedNetherite --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyAdvancedNetherite '-Pneoforge_version=26.1.2.99' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyAdvancedNetherite '-Pneoforge_version=26.1.2.114' --offline --console=plain
```

Omit `--offline` for the first artifact download. Add `-PleggingsBoots=true` for
current-Boots coexistence. Evidence is under each loader's
`build/verification/<baseline>/advancedNetherite[-boots]/` (bounded process logs
and `matrix.ok`) and `build/reports/<baseline>/advancedNetherite[-boots]/`
(`server.ok`, `client.ok` or explicit failure traces).

This reuses the existing sequential server/client profile harness and its early
hidden-window/muted contract, without screenshots or another launch framework.
Run `verifySkeleton` without Advanced Netherite for optional-absence acceptance;
the seven focused Common plugin tests cover incompatible API shapes and symbolic
linkage. The owner confirmed the separate Shift-held/config-disabled presentation,
armor geometry and mob provocation/retaliation checks on both loaders on
2026-11-04; this is not a manual matrix across both NeoForge baselines.
Material-colored native durability bars are intentionally not forwarded.

## Better Nether compatibility

The Fabric-only profile resolves Better Nether, BCLib and WorldWeaver 26.101.4
through pinned Modrinth Maven coordinates, verifies SHA-256 and uses Gradle's
download cache. It never reads indev JARs or stages Better End.

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:Fabric:test :MismatchedLeggings:RuntimeTests:Fabric:verifyBetterNether --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:Fabric:verifyBetterNether -PleggingsBoots=true --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:Fabric:verifySkeleton --offline --console=plain
```

Omit `--offline` for initial downloads. Dedicated and hidden/muted integrated
clients check all three native leggings, both mixed outputs, native on/off/on
configuration changes on existing roots, vanilla-positive preservation,
invalid/suspended/unrelated/wrong-slot/inventory negatives and source non-mutation.
The coexistence variant checks Boots and Leggings separately and together without
an original armor anchor. It reuses the existing profile harness and adds no
screenshots. Evidence uses `betterNether[-boots]` under the usual
`build/{reports,verification}/<baseline>/` directories, with `server.ok`,
`client.ok` and `matrix.ok`. Plain `verifySkeleton` provides native-mod absence.

The dedicated endpoint also runs the [native Ruby Fire regressions](Common/src/main/java/games/alejandrocoria/mismatchedleggings/test/BetterNetherRubyChecks.java):
initialized native controls, both composition orientations, paid native Fireruby
upgrades, source-aware book application, retaliation with item wear, live-state
preservation and no resurrection of removed source enchantments. Standalone runs
cover Leggings; current-Boots coexistence additionally covers Boots. Historical
Boots binaries are excluded from the new-grant assertions. Expected root Ruby
Fire I is mandatory, not a configurable pre-fix observation mode. This replaces
the retired `spikes/leggings-betternether` harness without changing production.

The disposable client's WorldWeaver configuration marks its first-launch welcome
as already seen and disables upstream update checks, so quick play can reach the
test world without an interactive startup dialog. Indev settings are untouched;
loading errors are not hidden or bypassed.

Eighteen loader-local unit cases cover the used API/injection guard, unrelated
upstream additions, preserved positives, live reflection reads and once-only
disable/logging on broken boundaries. Packaging verifies optional Fabric mixin
ownership and rejects its leakage into NeoForge. This is not present-mod
NeoForge support, mob-provocation simulation or visual acceptance. Native Ruby
Fire effect checks use the dedicated server's enchantment dispatcher, not a new
connected-player combat simulation. The ordinary smithing suite still owns the
general new-enchantment regression.

The owner separately confirmed the requested Fabric piglin checks for all three
families/both outputs and the appearance, movement and tooltip review on
2026-11-04. This does not turn the automatic profiles into a live mob-AI test or
claim present-mod NeoForge support.

## Create Fly compatibility

The Fabric-only profile resolves Create Fly 6.0.9-4 from its exact Modrinth Maven
coordinate, caches the download and verifies SHA-256 before staging. Neither the
indev instance nor another distribution with mod ID `create` is an input.

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:Fabric:test :MismatchedLeggings:RuntimeTests:Fabric:verifyCreateFly --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:Fabric:verifyCreateFly -PleggingsBoots=true --offline --console=plain
```

Omit `--offline` for the first download. The sequential dedicated and early-hidden,
muted client endpoints exercise native Cardboard recognition, both mixed outputs,
one/two Cardboard sources, strict invalid/suspended/spoofed controls, equipped
versus inventory presence, full/incomplete sets, crouching/flight, scaled box
dimensions and independent coexistence with current mixed Boots. The dedicated
endpoint additionally exercises native Full Stealth, mob target/attacker clearing
and the real Belt passenger gate, distinct from its full-set transport helper.
No original feet/legs anchor is required, and the native effect implementations
are not replaced. A real smithing transaction additionally compares native and
mixed Cardboard trim results in both orientations, including output extraction
and ingredient payment; it does not require the excluded Arts and Crafts award.

The client also compares native and source-local descriptions in normal/Shift
and advanced modes with Create's tooltip config on/off/on, including both mixed
orientations, hidden source tooltips, absent players, source IDs, separators,
unrelated lore/attributes, non-mutation and exactly one final tooltip callback.
The coexistence profile covers Cardboard and both Diving Boots as well as
Cardboard Leggings. Controlled test-only window-key input feeds the real
`Minecraft.hasShiftDown()` and native modifier, following the same input boundary
as Fabric client GameTests; it never substitutes Create's description output.

Presentation uses a focused Cardboard gallery, not the unrelated general render
matrix: native/mixed ordinary and trimmed leggings, both orientations, walking/
crouching, native full-set boxes, current mixed feet when present, root foil,
GUI icons and native hand rendering. Assertions compare native equipment
materials and Create trim sprites, require split views with the correct leg,
resolve item contexts and exercise native box/overlay consumers. A real resource
reload must replace the native renderer and clear the geometry epoch before
repeating those checks. Clients remain early-hidden and muted.

Fresh `cardboard-render{,-after-reload}.txt` and
`cardboard-panel{,-after-reload}.png` reports are required before `matrix.ok` can
be written. Only these integration-specific panels are captured; owner gameplay/
visual review remains separate from the automated assertions and panel inspection.

Evidence uses `createFly[-boots]` beneath the usual
`build/{reports,verification}/<fabric-loader>/` directories (`server.ok`,
`client.ok`, `matrix.ok` or failure traces). Plain `verifySkeleton` checks
optional absence; packaging checks Fabric-only mixin ownership, no required
Create dependency and no bundled Create classes. Loader-local unit tests cover
the required API/semantic anchor without fingerprinting unrelated mixin code.
The profile does not substitute for owner acceptance. Fuel inheritance and Arts and
Crafts on mixed smithing outputs are excluded from the initial integration.

The owner confirmed the separate Fabric item/equipped, movement, native/mixed
disguise, reload, tooltip/config and trim-smithing checklist on 2026-11-05,
closing this bounded integration. This does not extend present-mod support to
NeoForge or other Create distributions/versions.

## Better End compatibility

The Fabric-only profile resolves Better End, BCLib and WorldWeaver 26.101.4
through pinned Modrinth Maven coordinates and verifies SHA-256. Downloads use
Gradle's cache; indev JARs/settings are never fixture inputs. No Better Nether
artifact is staged by this profile.

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:Fabric:verifyBetterEnd --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:Fabric:verifyBetterEnd -PleggingsBoots=true --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:Fabric:verifySkeleton --offline --console=plain
```

Omit `--offline` for the first download. The dedicated server checks both ordered
outputs, native Crystalite full-set dispatch/Regeneration I, actual equipped
maximum health under default composition rules, ordinary-tier negatives,
invalid/suspended/unrelated/wrong-slot/inventory negatives, source non-mutation,
live datapack tag removal/restoration and preservation of native tag positives.
It also checks paid native Terminite-to-Aeternium smithing. Current-Boots
coexistence covers both output orientations of both pieces completing the set
without an original legs/feet anchor.

The hidden/muted client checks that native leggings retain their fixed health
description while mixed sources omit it and its extra spacer, with one or two
Crystalite sources. Effective root health text must match native attribute
rendering. It also checks exactly one native root set-bonus line, equipped
complete/incomplete-set colors, unequipped and null-player tooltips, in normal
and advanced modes. It reuses the WorldWeaver first-launch configuration above.
The Fabric client also directly exercises the production Crystalite capture
adapter against native renderer callbacks: geometry/UVs/normals/materials,
complementary split and selected leg, regular/slim/crouched/seated/baby/posed rigs,
visibility, queued pose independence, bounded cache reuse, root foil and render
fields, unsupported requests and source non-mutation. Native decorated controls
also verify that Crystalite still ignores its own trim/foil components. It repeats these checks
after a real resource reload, without manually resetting the adapter. Fresh
`crystalite-capture.txt` and `crystalite-capture-after-reload.txt` are mandatory.
The same fixture now exercises production dispatch for both orientations, double
Crystalite, root foil and ordinary equipment, including a known custom source
without a standard equipment asset. An unknown renderer registered during client
initialization must never be called. Controls check safe complete Crystalite /
standard owners versus neutral, root/source non-mutation and bare invalid data.
Fixture-only mixins drop one probe callback and reject the second split after the
first prepared successfully: the actual guard/fallback must reject partial output,
disable retries for the failed epoch and recover in a new epoch. The injected
incompatible probe intentionally produces one adapter warning, not warning spam.
No production testing switches or upstream-mod renderer mixins are used.
The two fault-injection mixins use optional string targets so Boots-only profiles
remain runnable without Leggings; the reduced no-viewer Boots-only gate passed.
The real armor-layer/deferred renderer draws one bounded native/mixed gallery:
both orientations, double Crystalite on a posed small stand, native/mixed crouch,
walking and root foil with a dyed/trimmed ordinary half. The hidden client captures
`crystalite-panel.png` and `crystalite-panel-after-reload.png`; both fresh nonempty
panels and both proof files are mandatory before `matrix.ok`. In coexistence,
the gallery also requires both native Boots halves to render before/after reload.
These focused screenshots do not add unrelated compatibility pictures. Agent
inspection is separate from owner visual acceptance.
The owner confirmed the final Fabric model checklist on 2026-11-05: both
orientations, movement/posed presentation, root foil and ordinary-side trim,
resource reload, and unchanged icon/tooltips. The rendering plan is closed;
this does not certify arbitrary shaders or a present-mod NeoForge integration.
Evidence uses `betterEnd[-boots]` beneath the usual
`build/{reports,verification}/<baseline>/` directories, including `server.ok`,
`client.ok` and `matrix.ok`. No present-mod NeoForge support is claimed.

## Optional JEI/REI and user-guide acceptance

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:Fabric:prepareViewerArtifacts
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:prepareViewerArtifacts
.\gradlew.bat :MismatchedLeggings:RuntimeTests:Fabric:verifyViewers -PleggingsViewer=jei -PleggingsBoots=true --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:Fabric:verifyViewers -PleggingsViewer=rei -PleggingsBoots=true --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:Fabric:verifyViewers -PleggingsViewer=none --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:Fabric:verifyViewers -PleggingsViewer=jei -PleggingsViewerBootsOnly=true --offline --console=plain
```

Use the same `verifyViewers` commands on NeoForge, sequentially on .99 and .114.
Pass `-Pneoforge_version=26.1.2.99` for the floor and leave normal outputs on .114.
Boots can be omitted or supplied as the current packaged build. JEI and REI are tested individually, never
together. Run each viewer with no Boots flag (Leggings alone), `-PleggingsBoots=true`
(both current products), `-PleggingsViewerBootsOnly=true` (Boots alone, no Leggings
product staged). The no-viewer control covers both
standalone products. Paths use `viewers-<none|jei|rei>[-boots|-previous-boots|-boots-only]`. The disposable
client world is reset before copying the dedicated server's seed. Clients stay
hidden before GLFW creation, muted, with NeoForge's early window disabled. No
screenshots or indev JARs are needed.

The pinned NeoForge REI JAR still uses deprecated `@OnlyIn` annotations. In this
isolated REI profile only, `neoforge.warnings.onlyin.hide=true` prevents NeoForge's
development-only warning screen from blocking quick play. Its diagnostics remain
in logs; actual loading errors and other warnings are not suppressed. Production
code and normal indev run settings are unchanged.

With pinned NeoForge REI 26.1.819, the dedicated dev fixture also logs its own
`DefaultRuntimePlugin`/`DefaultPlugin` failures loading client-only `LocalPlayer`,
followed by failed server-side recipe display filling (including ordinary vanilla
recipes). These are REI registration failures, not successful coverage of those
REI server facilities. They remain visible in `server.log`; product server checks
and actual client category/query/reload checks are separate gates. REI's reload
task/DisplayRegistry warnings also remain visible. This suite does not repair
upstream REI or infer that every server-side viewer feature works.

The profile starts packaged dedicated and integrated endpoints. Actual JEI/REI
queries and screens verify one linked cycle, both orientations, repeated opening
while already open, closing/reopening, and independent product contributions in
one Things-owned category. It rejects separate current-product categories and
checks the shared cycle count against installed products. The historical
published-Boots category control is not a supported current-core graph.
For current products, REI additionally obtains both output slots from the actual
category widgets, collects their hovered tooltips and invokes the installed
platform tooltip renderer. It requires the two source boundaries and rendered
text, and rejects a boundary classified as both text and image (which would append
duplicate separators). These checks repeat across recipe reloads and reconnect;
the Boots-only control also renders both tooltips.
A real datapack overrides the Leggings recipe with an ordinary crafting recipe, then a
fixture workbench recipe that reverses its results, then restores the native
recipe. Fresh examples must disappear/change/return accordingly, without touching
the production cache directly, and Boots' contribution must remain available.
After disconnect, authority must be empty; the
same world then reopens with a different server policy, and the displayed armor
values must follow that policy. The no-viewer case exercises real recipe/rule
synchronization and reload without resolving optional APIs at runtime.

The Boots-only control deliberately omits the Leggings product: its dedicated
endpoint checks Boots' loaded workbench recipe and rejects a Leggings route; its
hidden client checks only Boots examples, repeated opening and world reconnect.
Fixture loader metadata therefore requires Things, with explicit product-graph
assertions selecting the appropriate profile. Server and client checks stay in
separate classes so dedicated startup never resolves client screen classes.

The verifier rejects the historical explicit-previous-Boots positive option.
Use `verifyLegacyBootsRefusal` for native rejection instead; persisted old data
is tested through Things' original-core seed/current-product upgrade path.

Both loaders use Things' shared SHA-256-pinned
[catalog and resolver](../../MismatchedThings/RuntimeTests/README.md#third-party-test-artifacts).
The local [viewer profiles](viewer-fixtures.gradle) select JEI/REI and their dependencies. Run
`prepareViewerArtifacts` online once before offline verification. Optional APIs
are compile-only and are never bundled in the production product. Human appearance
and discoverability acceptance remain separate; the player workflow is in the
[product README](../README.md).

### Native mixed-usage regression

Normal JEI viewer profiles query bare and valid mixed Leggings (both orientations),
plus current Boots when installed. Generic smithing usages must be absent while
ordinary armor retains them. The check repeats after reconnect. Historical Boots
keeps its separate published-consumer checks; tag-information pages are not
transformation examples and remain available.

REI's development registry can lack static smithing displays even for ordinary
armor, so an empty query would be an invalid success criterion. Its profile instead
invokes the installed upstream trim-display factory on a real loaded recipe,
requires ordinary boots/leggings entries and rejects mixed inputs/outputs. These
displays are inspected separately, not injected or claimed as registered queries.
No dynamic source-aware usages are implemented. The temporary contrast datapack,
opt-in investigation flag and verbose sample logs were retired after the spike.
Enchanting and gameplay coverage lives in the presentation and smithing profiles,
not duplicated here. Clients retain the hidden/muted contract without screenshots.

## Missing-source preservation and recovery

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:Fabric:verifyRecovery --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyRecovery --offline --console=plain
```

Use the sequential NeoForge .99/.114 baselines and optional `-PleggingsBoots=true`
with `-PleggingsBootsJar=<unchanged jar>` as below. Artifacts come from packaged
outputs/that explicit read-only binary, never indev. Paths use isolated
`recovery[-boots|-previous-boots]`; `write` resets only that disposable profile.
Clients are hidden before window creation, muted, and NeoForge's early window is
disabled. There are no screenshots. The separate launcher is
[recovery.gradle](recovery.gradle).

One actual barrel/world crosses independent dedicated JVMs: `write`, `absent`,
`absentagain`, `partial`, `sources`, `restore`, `reloaded`. A temporary source item
and foreign paid-wallet registration disappear/return through fixture registration,
not an alternate decoder. `partial` registers both sources but fails the foreign
component's codec; `sources` returns both sources without the wallet component.
Only full native readiness may activate the result. Source snapshots, root-only
foreign state, paid longs above double precision, typed NBT, live damage,
enchantments, passive naming/removal, repeated saves and ordinary/bare controls
are checked. Policies change after the first save to detect accidental recomposition.
Optional unchanged Boots exercises its own suspended/recovered root in the same
barrel, proving both early wrappers participate without cross-capturing products.

`write`, `absent` and `restore` also use independent TCP clients, not integrated
servers. Full equipment/inventory snapshots are compared after synchronization.
The absent phase exercises native death, a real client respawn packet, pickup and
re-equipping; the other root persists as a native item entity and must recover
after reconnect. Focused actual-codec checks cover early source checks, conflict/
quarantine stability, native JSON and safety refusal; native menus cover safe
rename versus blocked mutations, combat wear and Mending. `refused` and `bypassed`
alter the real recursive-codec factory/operation and require refusal before world
creation (not just a nonzero exit). Common unit tests cover defensive archive
encoding, network length/heap bounds and nested-history admission.

`-PleggingsRecoveryStages=<comma-separated stages>` selects an ordered subset for
investigation; later stages require earlier saved evidence. A subset marker is
not a full-matrix result. These controlled registrations do not claim a particular
third-party version-upgrade guarantee. Owner normal-play acceptance remains separate.

## Source-wise smithing and recomposition

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:Fabric:verifySmithing --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySmithing --offline --console=plain
```

Use the sequential baselines and optional Boots/current-or-unchanged-JAR switches
below. Isolated paths use `smithing[-boots|-previous-boots]`. Only packaged
products are staged, never indev files. The disposable client world is reset;
the client stays hidden/muted and NeoForge's early window is disabled. This gate
adds no screenshots.

Dedicated checks use native menus/recipes and normal/shift extraction: one/both
eligible sources, both orientations, netherite, source-wise trims including a
one-sided trim and repeated no-op trim, native slot admission, exact payment and
unpaid close. Native transform-recipe fixtures installed through recipe-manager
apply cover two distinct template-free recipes, unsupported/no-op/wrong-slot/
multi-count results and dedicated root precedence. The original recipe graph is
restored afterwards. This tests native apply/finalization, not filesystem datapack
discovery. Actual crafted-recipe calls are observed by a test-only probe: both
distinct recipes are credited on take, while two sources using one recipe are
not credited twice. Removed/replaced recipes and newly loaded dedicated root
priority must block stale normal/shift extraction without spending inputs.

Assertions distinguish derived capacity/attributes/materials from live root
damage/enchantments/name/prior work and spent/removed opaque resources. They also
check an unchanged projected field following its new source, a live override
winning, and paid damage clamping under a smaller new capacity. Native items and
optional Boots remain controls at shared vanilla hook boundaries. The hidden
client opens the actual smithing table by packet, compares complete synchronized
previews and paid outputs, and upgrades then trims that same live result using
normal and shift pickup. Manual appearance acceptance remains separate.

The server also tests new-enchantment grants from source transformations: both
orientations, independent second-source and duplicate grants without a composition bonus, stronger live levels,
deliberately removed source enchantments, live name/damage/prior work/resources,
input non-mutation and actual normal/shift pickup/payment. Add `-PleggingsBoots=true`
to run those cases for current packaged Boots as well; unchanged historical Boots
is excluded from the new-grant assertions. These controlled native recipe fixtures
do not require Better Nether or any indev JARs.

### Smithing reload regression

Add `-PleggingsSmithingReload=true -PleggingsBoots=true` to `verifySmithing`,
using current products, not a historical Boots JAR. The isolated
`smithing-boots-reload` variant extends the normal hidden packet-driven client
with 24 cases: Boots, Leggings and vanilla equipment; normal/shift result
clicks; no change, recipe removal, replacement and equivalent-body reload.

Recipes come from a disposable filesystem datapack applied by native resource
reload while the menu stays open. The fixture verifies actual loaded recipe bodies
and captures authoritative state after the server handles each result-click
packet, then waits for the client's slots, cursor and inventory to match that
authoritative snapshot. Original packs are restored afterward. It does not force preview refresh,
alter production code, use indev JARs or take screenshots.

Both current mixed products must reject an existing source-wise preview after
removal, replacement or equivalent-body reload, without spending inputs. No-reload
positive controls must succeed. Native equipment retains its own behavior and
is not patched by this guard. The ordinary server profile additionally checks
Boots' distinct source-recipe credits, fallback beneath a native empty result,
and newly added dedicated-root priority while preserving source holder identity.
Root-owned JDT installation and terminal rejection have their own Boots gates;
this fixture does not claim coverage of arbitrary paid compatibility handlers.

## Grindstone and bounded XP

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:Fabric:verifyGrindstone --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyGrindstone --offline --console=plain
```

Use the same sequential baselines, `-PleggingsBoots=true` and optional unchanged
`-PleggingsBootsJar=<path>` controls as repair below. Paths use isolated
`grindstone[-boots|-previous-boots]` variants, with a fresh disposable client world.
Only packaged artifacts are staged; client windows stay hidden/muted and
NeoForge's early window stays disabled. This profile adds no screenshots.

Dedicated tests use actual menus, normal/shift extraction and real XP orbs.
They prepare the fixture chunk before acceptance so its entities are observable,
then check a native XP-award control. Tests cover either single-input slot, both
root orientations and donor identities/orders, unchanged provenance/live state,
root capacity versus a larger donor, native curse priority/name/prior work,
unenchanted and curse-only inputs, invalid/bare/malformed/count/cross-product
negatives, cancelled previews and exactly-once payment. Orb totals include merged
orb counts, not just entity count. A test-only invoker observes the native
per-input XP helper after the product hook; the real payout must also lie in the
bounded vanilla random range. Protection I + I proves the nonlinear merged-cost
cap, an odd one-sided baseline proves downward rounding, and later paid root
enchantments/ordinary donor value retain their full positive contribution.

Ordinary items and optional Boots remain pass-through controls at the shared
menu/XP hooks. NeoForge additionally exercises its native combine-repair veto.
The hidden client opens the native screen through a block-use packet, compares
the full synchronized preview and confirms authoritative extraction, input
consumption and XP rather than relying on client pickup prediction. Owner manual
acceptance remains separate. Smithing has its own gate above.

## Anvil and crafting donor repair

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:Fabric:verifyRepair --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyRepair --offline --console=plain
```

Use the sequential baseline rules and optional `-PleggingsBoots=true` switch
below; `-PleggingsBootsJar=<path>` can retain an unchanged earlier Boots binary.
Runs/reports/verification use isolated `repair[-boots|-previous-boots]` paths.
The profile uses packaged products, never indev JARs, and its client must stay
hidden/muted with NeoForge's early loading window disabled. It adds no screenshot.

Dedicated checks exercise actual native anvil previews and normal/shift extraction:
both source identities/orientations, material count and XP payment, rename/name
removal, prior-work/cost limits, compatible/conflicting/wrong-slot books, native
level caps, unpaid close and invalid/bare/malformed/cross-product inputs.
Crafting checks use actual sparse 2x2/3x3 menus and a real Crafter's native
dispense method with barrel output. They check input order/consumption, the
five-percent bonus/capacity bound, curse/name/prior-work rules, no player XP
payment and preserved provenance/opaque live components. Native ordinary repair
and optional Boots hooks remain controls, rather than isolated policy calls.
NeoForge additionally uses a fixture item that vetoes combine repair.

Repair-material reload checks apply native pending item tags (including holder
memberships), restoring them afterwards. Newly composed roots use the new tag;
existing roots retain the union stored during composition, matching Boots. This
is the native tag-apply boundary, not filesystem datapack discovery coverage.
The client opens the real anvil with a block-use packet, checks full synchronized
previews and paid output/XP, then extracts an inventory-grid repair through a real
container packet. Owner manual acceptance remains separate. Grindstone has its
own gate above, as does source-wise smithing.

## Tooltips and vanilla leggings semantics

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:Fabric:verifyPresentation --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyPresentation --offline --console=plain
```

Use the same sequential baseline rules and optional `-PleggingsBoots=true`
coexistence switch as the profiles below. Disposable paths use
`presentation[-boots]`. The dedicated server reuses the existing source/equipment
and native combat-wear/Unbreaking/Mending controls, without rerunning the separate
composition-arithmetic fixture under this profile's nondefault workbench config.
Controls check narrow armor/leggings enchantment tags without broad slot/trim
membership, supported/primary eligibility for every loaded enchantment against
native iron leggings, native table
candidates and survival-anvil source admission/conflicts, invalid roots and native
pass-through. Actual equipment updates apply/remove Swift Sneak's sneaking-speed
attribute, with a wrong-slot control. Native piglin-safe armor and freezing queries
exercise gold/leather behavior in both orientations, plus absent-source,
malformed/foreign-root and unrelated-tag negatives. Optional Boots checks exercise
its own tag and book-admission paths alongside Leggings' locally gated hooks.

The hidden client checks ordered source headers, natural/custom names, native
trim/lore/blank lines, effective-root attributes/enchantments, live state versus
provenance, advanced source IDs, diagnostics and native hide-tooltip settings.
It exercises ordinary and advanced tooltips through the real item-tooltip route
and captures one relevant `tooltip.png` showing native separator rendering.
Source providers retain their normal/Shift behavior; no artificial Shift mode or
optional-mod tooltip bridge is introduced. Owner readability acceptance remains
separate. Suspended-state diagnostics and their registered schema belong to the
recovery gate above. The workstation gates above cover H–J.

## Item rendering

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:Fabric:verifyItems --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyItems --offline --console=plain
```

Use the same sequential loader/baseline rules and `-PleggingsBoots=true` option
as equipped rendering. This profile has isolated `items[-boots]` run/report paths.
The shared server seeds a disposable world; the hidden client resolves actual
factory-created products in every display context and exercises native GUI,
third-person hands, ground/frame entity renderers and actual first-person hands.
Controlled source geometry checks anatomical orientation, half area/full scale,
both source orders, live-root foil, preserved provenance and existing output layers.
Native leather/trim layers, special-renderer pair-wide fallback, empty/missing
assets, bare diagnostics, unrelated-item pass-through and stable GUI identities
have focused controls. Fabric repeats resolution with API-emitted mesh-only sources.
The warning for `leggings_test:absent` is deliberate missing-asset coverage;
other model/mixin errors must still be investigated.
The client really reloads resources, requires a new native model identity and
repeats assertions and actual submissions. One `items-panel.png` is relevant
visual evidence; automated/agent inspection is not owner manual acceptance.

The earlier `items-previous-boots` positive is retired with the native old-Boots
constraint. Use current Boots for item coexistence, the focused native-refusal
gate for the old binary, and Things' seed/upgrade driver for its saved data.
Normal profiles still load Things only from Leggings.

### Opt-in empty-source item-model regression

Add `-PleggingsEmptyItems=true -PleggingsBoots=true` to `verifyItems`, using both
current products, not historical Boots. The isolated `items-boots-empty-model`
variant assigns test models through source `item_model` components. It verifies
that `minecraft:empty` contributes zero layers and that a baked model with no
elements contributes a layer with no drawable geometry. Fourteen pairs cover
normal controls, either source empty, and both sources empty for each model
format and product, in all display contexts before and after native resource
reload. Fabric also repeats these assertions with the visible source geometry
emitted as Fabric meshes. The fixture uses its own packaged resources.

The relevant `empty-item-models.png` replaces the ordinary item panel. It renders
the actual GUI hook and native third-person hands. The actual first-person player
hands cycle the two empty-layer orientations for both products. Submission
observations must repeat after reload. Clients retain the hidden/muted contract.

Both products must select their complete diagnostic geometry if either source
has nothing to draw. Actual hand submissions must contain both diagnostic
materials. Root foil overrides are checked with and without glint in every
context. FIXED controls preserve preceding geometry, identity and state flags.
The root components and source provenance remain intact. The ordinary item
assertions run alongside these checks.

## Equipped rendering

The maintained [Ice and Fire block C checks](#ice-and-fire-presentation-and-lifecycle-block-c)
run automatically with the native equipped profile; historical spike evidence is
retained separately from production and owner acceptance.

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:Fabric:verifyEquipped --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyEquipped --offline --console=plain
```

As with the workbench profiles below, optional `'-PleggingsBoots=true'` stages
current packaged Boots. For NeoForge, `'-PleggingsIceAndFire=true'` additionally
resolves the existing exact pinned Ice and Fire/Uranus/Jupiter artifacts through
Boots' hash-checked resolver, never from indev. Add `'-Pneoforge_version=26.1.2.99'`
for the floor and restore .114 afterwards. Loader/baseline runs remain sequential.

The client profiles share [client-profiles.gradle](client-profiles.gradle);
they do not share run/report state. Equipped paths use
`build/{run,reports,verification}/<baseline>/equipped[-boots][-ice-and-fire]`.
The server checks the packaged item/recipe setup and saves the disposable world;
the hidden client loads a copy and renders **real factory-created mixed leggings**
through the production armor mixin, not the old spike marker/interceptor.

The maintained scene now also runs bounded real `HumanoidArmorLayer.submit`
accounting with native HEAD/CHEST and both source orders. Standalone Leggings
keeps FEET native; with current Boots, both mixed slots contribute exactly their
two source calls, with no root/duplicate draw. A transparent test-only
`WrapOperation` delegates the original equipment call once and must still see
only the unclaimed native slots. It never selects priorities or patches a product
JAR. Serialized histories and light/outline are checked alongside actual deferred
submissions. These checks repeat after the scene's real resource reload, producing
fresh `armor-entry-before.txt` and `armor-entry-after.txt`; the verifier requires
both. The client disconnects the integrated world before stopping.

Boots' existing [optional NeoForge geometry gate](../../MismatchedBoots/RuntimeTests/README.md#roots-classic-production-equipment-rendering)
separately covers native armor-layer entry for Sylvan, Wildwood and Dragonsteel
Fire Boots, with native positives and both orientations. The ordinary joint scene
does not need those extra mods, another gallery or a release-graph manifest.

The equipped-entry symmetry spike is fully retired. These maintained profiles
use ordinary packaged products without an init script, candidate mixin, patched
JAR or legacy spike acceptance marker.

Focused checks retain the spike's native vertex-area/UV/normal, mirrored/rotated
child, empty ancestor, independently animated child, crouch/seated/player/slim/
baby/stand and queued A → B → A controls. They also verify all buffered native
material fields/pose/state, source dye/trim, live-root foil on both sides,
pair-wide rejection of unknown submissions, complete-owner/neutral fallbacks and
native admission of valid pairs whose owner has no asset. Fabric registers a
synthetic custom renderer that must never be called by mixed rendering. NeoForge
checks final replacement resolution once per source, unsupported models and,
optionally, all 29 pinned Ice and Fire replacements/13 decorated waists.

Cache controls require only two geometry builds across 30 repeated two-side
frames with at least 60 hits, bound retention to 128 native waist identities under
fresh-model churn, preserve an already queued view after eviction, and require a
real resource reload to clear/rebuild templates and recreate native renderers.
Fresh success/failure markers and process exit remain mandatory. The profile
saves one relevant `equipped-panel.png` for visual inspection; it does not capture
unrelated UI screens. Agent visual inspection is not owner manual acceptance.
No product/Things version changes or native-mod gameplay compatibility are implied.
The optional pinned graph can warn about absent `AutoConfig`/`AutoConfigClient`
targets from Jupiter's `jupiter.mixins.json` when that integration is not installed;
these are foreign integration warnings, not Leggings renderer/mixin failures.

## Workbench and synchronization

On Fabric, Leggings checks its own revisioned channel during connection
configuration. The current client and server reject a missing mod or older
protocol before gameplay. The play packets still deliver the authoritative
rules snapshot after a compatible connection. NeoForge uses its existing
required play-payload registration.

The client checks also inspect the screen's actual native cycling-icon inputs:
only installed products contribute sprites, either occupied slot filters its
partner, unsupported inputs produce no matching hint, source stacks remain
unchanged, and committed inputs hide hints until the transaction completes.
The native animation counters and indices must remain synchronized through
multiple cycles of inserting, removing, and replacing either input.
Use `-PleggingsBoots=true` to cover both product registrations together.

Run sequentially from the repository root:

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:Fabric:verifyWorkbench --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifyWorkbench --console=plain
```

Add `'-PleggingsBoots=true'` to either command to stage both packaged products.
For NeoForge's floor, add `'-Pneoforge_version=26.1.2.99'`; afterwards rerun without
that override to restore the normal .114 outputs. Optional `--offline` and both
properties propagate to the bounded child Gradle launches. Do not run loader
suites or NeoForge baselines concurrently: they share production build outputs.

Each command starts a separate dedicated server and hidden client. The client
loads a copy of the saved fixture world, then uses actual block-use and container
packets against its integrated server. Following
[Boots' composition-rule client test](../../MismatchedBoots/RuntimeTests/Fabric/src/gametest/java/games/alejandrocoria/mismatchedboots/gametest/CompositionRulesClientGameTest.java),
it verifies two real sessions with different config files. The first starts
with maximum attribute rules and separate durability; editing the files during
play must not alter either authority or client previews, including a paid inverse.
After a real disconnect and same-world reopen, normal server-start hooks must load
minimum attribute rules and average durability and the new connection must receive
both together. Native join/ready/S2C handlers deliver the complete snapshot; the
fixture never overrides server-start loading or directly installs successful
client rules. No production command or testing-only production hook is needed.
Full `ItemStack` equality checks both previews and paid inventory outputs on each
side, not merely their item IDs. The client also checks disconnect reset and the
absence of fabricated previews before synchronization.

Dedicated checks cover source admission, loaded product routes, rejection of
cross-slot inputs, either output taken first, exactly-once payment, input locks,
shift-click and paid/unpaid close cleanup. A test-only native recipe-manager apply
invoker exercises removal and holder replacement, including stale pickup/shift
rejection and preservation of a paid inverse. This is the apply boundary of a
reload, not a separate filesystem datapack-discovery test. Rule codec checks cover
registered/absent numeric declarations, full atomic round trips, trailing data,
invalid counts, duplicate IDs and protected structural fields.

Disposable runs are under `build/run/<baseline>/workbench[-boots]/<server|client>`.
Fresh markers are under `build/reports/<baseline>/workbench[-boots]/`; subprocess
logs and `matrix.ok` are under `build/verification/<baseline>/workbench[-boots]/`.
The normal skeleton profiles remain separate and exclude Boots. The client-window
contract below applies to both suites; no screenshots are required for these
transaction/state assertions.

## Skeleton commands

Run sequentially from the repository root:

```powershell
.\gradlew.bat :MismatchedLeggings:verifySkeleton --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySkeleton '-Pneoforge_version=26.1.2.99' --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySkeleton --console=plain
```

The aggregate checks packaging and both loaders sequentially at the selected baseline. The
last command restores and checks the usual NeoForge .114 artifact after testing
the .99 floor. Fabric uses the root Loader/API versions. Add `--offline` when
dependencies are cached; child runs inherit that flag and the NeoForge version.
Do not run both NeoForge versions concurrently: build outputs are shared.

`verifyPackaging` checks identity, dependency bounds, exact nested-core bytes,
required product resources, absence of Boots/test/spike content, and independent
indev classpaths. Each runtime suite then starts a dedicated server and client in
separate bounded JVMs, requiring fresh success markers and successful process exit.
The client opens a copy of the disposable server world so item components are
bound by real world/datapack loading, not synthesized at the title screen.
They check standalone loader selection, packaged class origin, inert bare-item
registration and the shared station. The server also exercises defensive source
snapshots, same-item component distinctions, ordered persistent/network root
round trips (including explicit component removals), missing items, invalid
counts/native components, disguised/nested sources and hostile recursive wire
input. A successful round trip after rejection checks recursion-guard cleanup.
Equipment checks cover the owner's flags/asset, custom sound selection, strict
root classification and actual player use/slot/dispenser queries, with vanilla
leggings as a pass-through control. The client checks the bare diagnostic tooltip,
round-trips the registered pair component and draws its current item model for
several frames. Factory checks additionally cover asymmetric/same-item pairs,
owner/unknown/removed fields, durability rounding and numeric resource bounds,
prior work, repair material union, enchantments, identity/operation/slot arithmetic,
invalid modifiers, explicit policies and TOML schemas. Native combat-wear entry,
seeded armor Unbreaking and real XP pickup exercise both roots without changing
their provenance. NeoForge injects a test-only effective modifier and mutates the
query copy to verify the native boundary and source isolation. This does not claim
workbench, synchronization, mixed rendering or missing-mod recovery acceptance.

Per-phase logs live in each loader's `build/verification/<baseline>/`; assertion
reports live in `build/reports/<baseline>/`. No test IDE configurations are generated.
Development authentication/profile lookup warnings, the loopback server's explicit
offline-mode warning and native loader/Gradle warnings are not skeleton failures.
Inspect new errors rather than treating a zero exit code alone as acceptance.

## Silent Gear Wielder and independent LEGS sets (wearer block C)

The maintained `verifySgFoundation` gate enables `sgWielderVariant` fixtures for
the actual packaged production tick and native callers. Research recognition
and dispatch remain disabled. Run sequentially from the repository root:

```powershell
.\gradlew.bat :MismatchedLeggings:NeoForge:test --tests '*SilentGearWearerFoundationTest' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgWielderVariant=normal --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgFoundationGraph=boots -PsgEffectsOrder=before -PsgWielderVariant=normal --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgFoundationGraph=boots -PsgEffectsOrder=after -PsgWielderVariant=normal --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgFoundationGraph=boots -PsgWielderVariant=compatible --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgFoundationGraph=boots -PsgWielderVariant=type --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgFoundationGraph=boots -PsgWielderVariant=trait --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgWielderVariant=callback --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgWielderVariant=potion --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgFoundationGraph=boots -PsgWielderVariant=definition --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgFoundationGraph=boots -PsgWielderVariant=actor --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgFoundationAbsent=true -PsgWielderVariant=normal --offline --console=plain
.\gradlew.bat :MismatchedLeggings:NeoForge:test --tests '*SilentGearWearerFoundationTest' :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgFoundationGraph=boots -PsgWielderVariant=normal '-Pneoforge_version=26.1.2.99' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgFoundationGraph=boots -PsgWielderVariant=trait '-Pneoforge_version=26.1.2.99' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgFoundationAbsent=true -PsgWielderVariant=normal '-Pneoforge_version=26.1.2.99' --offline --console=plain
.\gradlew.bat :MismatchedBoots:NeoForge:assemble :MismatchedLeggings:NeoForge:assemble --offline --console=plain
```

`before`/`after` change only the mixin priority in a disposable packaged copy;
the fixture inspects the actual sorted production mixins. `compatible` inserts
same-input identity chains at both native predicates. `type`/`trait` change only
one local callback's provenance and must disable both LEGS recognition and its
dispatcher, retaining current Boots, Brilliant and existing state/repair/wear.
`callback`/`potion` add an opaque runtime-identical call in the native Wielder /
PotionData boundary and run standalone because they also violate Boots' own
native contracts. `definition` replaces
current native potion data with supported duration changes, restores it, then
checks an unsupported branch revokes production work before any actor call.
`actor` throws at the product boundary after a native potion change and requires
one call, no replay/rollback/erasure and coherent runtime set revocation.

Independent native controls cover each family's 0..4 thresholds, non-armor and
gear branches, exact potions/visibility/duration, selected hands/equipment,
cadence, refresh and expiry. Both paid orientations, duplicate/unequal/conditional
sources, disjoint traits, missing state and invalid roots traverse real item
ticks. Mixed-only LEGS/FEET count as two; native head/chest reach four. Carried
copies add zero. Scoped carrier/equipment/root snapshots and a calibrated
recalculation tripwire exclude wearer writes; seeded combined Stellar ticks
retain exactly the existing repair roll/heal. Unknown companions, Wielder and
PotionData subclasses, unsafe receivers and unsupported data refuse admission.
Flame Ward retains the existing `damage_resistant` composition.

Reports use `sg-foundation-<graph>[-<order>]-wielder-<variant>` (with `-absent`
after the graph for native absence) under NeoForge's `build/reports/<baseline>`
and `build/verification/<baseline>`. Require fresh `server.ok`, `foundation.txt`,
successful bounded child exit, no failure marker and fresh `matrix.ok`. The gate
permits exactly the pinned Bonsai recipe ERROR and one specifically expected
Leggings Wielder warning in refusal profiles; other ERRORs or SG warnings fail.
Data checks replace current native instances and run the actual SG trait-resource
reload listener against the server's loaded resources, retaining paid roots and
trait instances across definition replacement. This is not filesystem datapack
discovery or a complete server/client reload. The maintained D lifecycle below adds connected clients, complete server reload,
save/reopen/reconnect and full spike retirement. Owner acceptance is separate.

## Silent Gear wearer lifecycle (wearer block D)

Reuse `verifySgState` with `-PsgWearerLifecycle=true`. Its default stages become
`write,reopen,reconnect`, in independent dedicated JVMs with the same saved world
and fixed TCP username. The ordinary attributes/state gate retains its six stages.
Run sequentially:

```powershell
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgState -PsgWearerLifecycle=true --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgState -PsgWearerLifecycle=true -PsgFoundationGraph=boots -PsgLiveInfusion=true --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgState -PsgWearerLifecycle=true -PsgFoundationGraph=boots '-PsgStateStages=write,reopen' '-Pneoforge_version=26.1.2.99' --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgWielderVariant=normal -PsgBrilliantVariant=normal -PsgFoundationGraph=boots --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgWielderVariant=trait -PsgFoundationGraph=boots --offline --console=plain
.\gradlew.bat :MismatchedLeggings:RuntimeTests:NeoForge:verifySgFoundation -PsgFoundationAbsent=true -PsgFoundationGraph=boots -PsgWielderVariant=normal -PsgBrilliantVariant=normal --offline --console=plain
.\gradlew.bat :MismatchedLeggings:NeoForge:test --tests '*SilentGear*Test' :MismatchedLeggings:verifyPackaging :MismatchedBoots:NeoForge:assemble --offline --console=plain
```

Eight additional paid leggings preserve both orientations of each Wielder family,
with native repair/enchantment and trim before disk save. Stellar's second source
is Brilliant gold. Saved native head/chest and native or optional mixed Boots
supply full sets. The reopened barrel and reconnecting player's full equipment,
sources and state must match their saved manifest before fixture setup. Reconnect
then retains the original saved worn roots for 60 actual player ticks and requires
ordinary effect packets on the client before replacing any gear for later cases.
Reopened Stellar success/nonactivation seeds each consume exactly one existing repair roll.
An Unbreakable fixture marker freezes incidental repair during packet comparisons;
it is removed only on disposable copies for the seeded repair check.

Each connected client observes 24 cases: native full-set control, both paid
orientations, selected offhand with three equipped members, idle natural expiry,
and mixed-only LEGS/optional FEET for each family. Each case waits 60 actual
server-player ticks, beyond the native 38-tick potion lifetime. Exact native
levels/visibility, ordinary TCP item/effect packets and Stellar's actual movement
attribute/jump impulse are checked without client effect synthesis. Moving gear
never removes the external Luck potion. Full root snapshots detect writes across
ordinary ticks and client queries. A complete server resource reload retains the
paid roots and revalidates effects. Existing state client presentation and resource
reload checks still run, with no native SG detail-tooltip work or pixel acceptance.

These are targeted SG profiles, not an all-modpack integration matrix. Stage the
real packaged Leggings JAR and its nested Things, SG/Silent Lib and optionally
current Boots. The existing `-PsgLiveInfusion=true` control adds only Undergarden
for its specific live-reserve regression. Each endpoint records staged artifact
hashes in `<endpoint>-graph.txt`; no indev artifacts/worlds or viewer/configuration
mods are added for this plan.

Paths use `sg-state-<graph>[-infusion]-wearer`. Every stage needs fresh `server.ok`,
`state.txt`, no failure marker and successful bounded exits. Connected stages also
need `client.ok`, all 24 `wearer-<n>.ok`, `wearer.txt` and `wearer-reload.ok`.
Reconnect additionally requires `wearer-rejoin.ok` for the original saved player
items. Full default runs write fresh `matrix.ok`; explicit subsets write `subset.ok`.
`write/wearer-manual.txt` contains 20 verified native part commands for five traits
and four slots, plus actual ingredient-tag contents. Native construction is a
prepared API fixture, not a promise of stock material acquisition.

Diagnostics remain strict: connected native servers require exactly two pinned
Bonsai recipe errors (startup and complete server reload); reopen requires one.
TCP clients require the four known Stone Anvil subtitle errors (startup and local
resource reload). Absent profiles require zero errors. Other errors and unexpected
SG refusal warnings fail. The separate foundation refusal/absence commands retain
all prior state/repair/projection checks. This automatic evidence and the owner's
[manual checklist](../local-docs/SILENT-GEAR-WEARER-IMPLEMENTATION.md#8-validation-and-manual-checklist)
are recorded independently.

Automatic controlled coverage passed on 2026-11-10: full `.114` standalone
and current-Boots + infusion write/reopen/reconnect; focused `.99` current-Boots
write/reopen; 13 SG units, both-loader packaging and final current-Boots normal,
independent type/trait/Brilliant refusal and quiet absence profiles. Ordinary
`.114` products are restored; no native SG/Lib or test/spike content is bundled.
The owner confirmed the complete separate manual checklist on 2026-11-10,
covering Brilliant, the four Wielder families, joint slot counting, Stellar
repair ownership and save/reopen/dedicated reconnect. Broad modpack/viewer
integration is outside this bounded SG acceptance, not a pending gate.

## Client window contract

Automated clients must be hidden before window creation, not hidden on the first
tick. The test-only [window mixin](Common/src/main/java/games/alejandrocoria/mismatchedleggings/test/mixin/HiddenWindowMixin.java)
sets `GLFW_VISIBLE=false` before `glfwCreateWindow` and checks initial visibility.
Tick checks assert it stays hidden without silently hiding it again. Disposable
options mute master volume and disable narration; NeoForge's early loading window
is disabled. Keep this contract for new client fixtures and focused runs. These
hooks must never enter production artifacts or ordinary indev configurations.

For native block interactions, server-fixture completion does not mean the client
has received its teleport and block updates. Wait for the actual client block and
nearby player, plus native server load/teleport acknowledgments, before the opening
click. The test-only `ServerInteractionAccessor` observes the pending teleport;
it does not clear it or bypass admission. Retain the normal interaction packets
and bounded failure timeout rather than opening menus directly or retrying blindly.
