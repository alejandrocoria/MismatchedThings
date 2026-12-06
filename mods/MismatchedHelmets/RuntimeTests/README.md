# Mismatched Helmets runtime tests

## Guide index

- **Base gameplay:** [Packaging and structure](#packaging-and-structure),
  [missing-source recovery](#missing-source-recovery), [dedicated client and server](#dedicated-client-and-server).
- **Presentation:** [Equipped rendering](#equipped-rendering), [item rendering](#item-rendering),
  [tooltips](#tooltips), [JEI and REI](#optional-recipe-viewers).
- **Compatibility:** [Advanced Netherite](#advanced-netherite), [AllTheModium](#allthemodium-helmets),
  [Aquaculture 2](#aquaculture-2-helmet), [Better End](#better-end), [Better Nether](#better-nether-piglin-recognition),
  [Create Fly](#create-fly-cardboard-and-diving), [Forbidden Arcanus](#forbidden-arcanus-helmets),
  [Ice and Fire](#ice-and-fire-community-edition-helmets), [Just Dire Things](#just-dire-things-helmets),
  [Neo Vitae](#neo-vitae-sentient-set), [Oritech](#oritech-exo-helmet), [Roots Classic](#roots-classic-helmets),
  [The Undergarden](#the-undergarden-rogdorium).

## Packaging and structure

From the repository root, `./gradlew :MismatchedHelmets:verifyPackaging`
checks both production JARs and their bundled Things archive, including the
loader metadata, recovery and viewer entry points, and shipped recipes.

Run the source data, equipment, composition, workbench transaction, vanilla
armor behavior, repair, grindstone and smithing checks from the repository root.

```powershell
.\gradlew.bat :MismatchedHelmets:RuntimeTests:Fabric:runStructureServer :MismatchedHelmets:RuntimeTests:NeoForge:runStructureServer
```

Each check uses a dedicated server and installs the corresponding packaged
Helmets JAR in a disposable instance under
`RuntimeTests/<loader>/build/run/<loader-version>/structure/`. The server
log and `structure.ok` marker are in that instance. The vanilla checks compare
both turtle orientations with the native shell over a dry, submerged, surfaced
and unequipped cycle. They also cover wearer effects, enchantment eligibility
and native wear and repair.

The repair checks take results from the anvil, both crafting grids and a
Crafter. They cover matching either source, level and material payment,
name and enchantment rules, rejected inputs and preservation of composed data.

The grindstone checks compare repeated previews with normal and shift-click
extraction. They verify donor identity, root preservation, native curse rules
and actual XP awarded in the world, including the inherited XP cap.

The smithing checks take trims and upgrades from the native menu and verify
source attribution, input payment, live state and recipe credit. A resource
reload while the preview is open exercises both pickup paths.

## Advanced Netherite

Run the equipped client on each loader with the pinned Advanced Netherite
artifact. Each command first runs the dedicated structure server with the
same optional mod.

```powershell
.\gradlew.bat :MismatchedHelmets:RuntimeTests:Fabric:runEquippedClient '-PhelmetsAdvancedNetherite=true'
.\gradlew.bat :MismatchedHelmets:RuntimeTests:NeoForge:runEquippedClient '-PhelmetsAdvancedNetherite=true'
```

The server checks native and mixed wearer predicates for all four tiers,
both orientations, combined effects, bare and unequipped controls, and
payment and state preservation for all four native smithing upgrades. Use
`runStructureServer` for the server-only profile, including on NeoForge .99.
The ordinary structure profile provides the absence check.

The hidden client runs with Boots and Leggings and checks an equipped
trimmed Diamond helmet's native material and trim passes, plus the
upstream Shift hint on both mixed orientations. The `equipped.png` capture
shows the native helmet and both orientations as items and equipped. Find
the results in `build/run/<loader-version>/equipped-advanced-netherite/`
under each runtime test project.

## Better End

Run the Fabric client and its dedicated server with the pinned Better End
artifact graph and packaged Helmets, Leggings and Boots.

```powershell
.\gradlew.bat :MismatchedHelmets:RuntimeTests:Fabric:runEquippedClient '-PhelmetsBetterEnd=true'
```

The server checks blindness immunity in both mixed orientations, double
Crystalite and a non-Crystalite control. It also checks the native
Regeneration I effect, including a set with mixed Leggings and Boots, live
tag membership and incomplete-set controls. Use `runStructureServer` with
the same property to run only the server checks.

The hidden, muted client checks the native immunity description and the
single native set-bonus line with the complete and incomplete colors in
normal and advanced tooltips. It compares both mixed orientations and
double Crystalite against the native layers and head pose, including
intentionally hidden geometry and complete-head fallbacks. It checks the
ordinary source's dye and trim and the mixed root glint. The checks repeat
after resource reload. The equipped gallery is saved as `equipped.png`.
Find logs and success markers in `structure-better-end` and
`equipped-better-end` under `Fabric/build/run/<loader-version>/`.

## Better Nether piglin recognition

The Fabric profile resolves the pinned Better Nether, BCLib and WorldWeaver
JARs from the shared artifact catalog. The dedicated endpoint runs first
with Helmets alone and can also check coexistence with packaged Boots and
Leggings.

```powershell
.\gradlew.bat :MismatchedHelmets:RuntimeTests:Fabric:runStructureServer '-PhelmetsBetterNether=true'
.\gradlew.bat :MismatchedHelmets:RuntimeTests:Fabric:runStructureServer '-PhelmetsBetterNether=true' '-PhelmetsBetterNetherSiblings=true'
```

The checks evaluate Better Nether's live option on, off, and on again for
all three native helmets and both mixed orientations. They cover invalid,
suspended, wrong-slot and inventory-only stacks, independent vanilla gold
and the optional mixed pieces separately and together. Success markers
and logs are under `structure-better-nether` and
`structure-better-nether-siblings` in `Fabric/build/run/<loader-version>/`.

## Create Fly Cardboard and diving

Run the Fabric profile with the pinned Create Fly JAR and packaged Helmets,
Leggings and Boots.

```powershell
.\gradlew.bat :MismatchedHelmets:RuntimeTests:Fabric:runEquippedClient '-PhelmetsCreateFly=true'
```

The dedicated server checks both workbench orientations, Create's native
disguise and box hitbox with mixed head, legs and feet, and paid source-wise
trimming. It also checks air consumption during water and lava ticks and
the native fire-set requirements for both diving helmets. Use
`runStructureServer` with the same property for server checks alone.

The hidden, muted client checks the native box renderer, equipped trim,
and the Cardboard and diving source descriptions with Shift and with
Create's tooltip option on and off. It compares the first-person overlay
and native fade for both mixed orientations and double Cardboard. It also
checks the tank icon and time label sent to the diving HUD and the native
fog range with the camera in lava.
The client repeats the checks after resource reload. The gallery
`equipped.png` and success markers are in the corresponding
`*-create-fly` run directories under `Fabric/build/run/<loader-version>/`.

## AllTheModium helmets

The NeoForge profile installs the pinned AllTheModium JAR and its required
dependencies from the shared catalog. It runs the packaged family mods on
the dedicated server and on the hidden, muted client.

```powershell
.\gradlew.bat :MismatchedHelmets:RuntimeTests:NeoForge:runEquippedClient '-PhelmetsAllTheModium=true'
.\gradlew.bat :MismatchedHelmets:RuntimeTests:NeoForge:runEquippedClient '-PhelmetsAllTheModium=true' '-Pneoforge_version=26.1.2.99'
```

The dedicated server verifies the wearer tick and its cadence and stack
identity, piglin neutrality, paid smithing for each tier, and NeoForge's
damage checks with and without mixed sibling pieces equipped. Use
`runStructureServer` with the same properties to run only those checks.
The client compares native fog distance and native equipped/item passes,
including the Vibranium trim, before and after a resource reload. Its
experimental-world confirmation is limited to the disposable test world.
Logs and success markers are in the `*-allthemodium` directories under
`NeoForge/build/run/<loader-version>/`.

## Aquaculture 2 helmet

The NeoForge profile installs the pinned Aquaculture JAR with the packaged
family mods. The dedicated server checks Night Vision activation and expiry
for both mixed orientations, coexistence with native and mixed sibling
pieces, and the stronger potion and foreign gravity controls. The hidden,
muted client compares the native source tooltip with and without left
Shift and F3+H, including a hidden-source control and a resource reload.

```powershell
.\gradlew.bat :MismatchedHelmets:RuntimeTests:NeoForge:runEquippedClient '-PhelmetsAquaculture=true'
.\gradlew.bat :MismatchedHelmets:RuntimeTests:NeoForge:runEquippedClient '-PhelmetsAquaculture=true' '-Pneoforge_version=26.1.2.99'
```

Use `runStructureServer` for the server checks alone. Find logs and success
markers in the `*-aquaculture` directories under `NeoForge/build/run/<loader-version>/`.

## Neo Vitae Sentient set

The NeoForge profile uses pinned Neo Vitae 1.1.53. The dedicated server checks
both mixed helmet orientations with the native Sentient chestplate, including
native set recognition, chest attribute refresh and the damaged-chestplate
gate. The joint run also equips mixed Sentient Boots and Leggings. The hidden
client checks native material and equipped trim passes plus inventory and
held-item source models in both orientations.

The server pays for native Hellfire Forge infusion and Blood Mending, then
extracts real workbench results to verify charge, capacity, stored type and
marker inheritance. It checks live state after paid source smithing and
serialization, equipped repair and EV debit, and HEAD recognition by the
native Deus recipient check.

The server also activates a real Hellforging layout and checks operation
payment, inherited and direct HEAD bonuses, item fire protection, and the
read-only recognition of an older inverse result. The equipped client
compares native tooltip lines and source tints in inventory and hand, before
and after resource reload.

The dedicated profile uses focused Neo Vitae checks. Modonomicon's inventory
slot-change listener expects a network channel on a
connected player. The pinned Modonomicon 2.20.2 requires NeoForge 26.1.2.109
or later, so use the normal .114 baseline.

```powershell
.\gradlew.bat :MismatchedHelmets:RuntimeTests:NeoForge:runEquippedClient '-PhelmetsNeoVitae=true'
.\gradlew.bat :MismatchedHelmets:RuntimeTests:NeoForge:runStructureServer '-PhelmetsNeoVitae=true' '-PhelmetsNeoVitaeStandalone=true'
```

Find `structure.ok` in `structure-neo-vitae` or `structure-neo-vitae-standalone`,
and `equipped.ok` in `equipped-neo-vitae`, under
`RuntimeTests/NeoForge/build/run/<loader-version>/`.

## The Undergarden Rogdorium

The NeoForge profile uses pinned The Undergarden 0.9.8. The dedicated check
charges a native helmet in the Infuser, combines it, and checks both mixed
orientations, paid recharge through the native menu, and native HEAD
consumption in a lethal biome. It checks exact live-state preservation during
source-wise recomposition. The joint profile also pays for mixed Boots and
Leggings recharges so each local adapter must survive the other two. The hidden
client compares actual native tooltip and bar output at zero, partial and full
charge, before and after resource reload.

```powershell
.\gradlew.bat :MismatchedHelmets:RuntimeTests:NeoForge:runEquippedClient '-PhelmetsUndergarden=true'
.\gradlew.bat :MismatchedHelmets:RuntimeTests:NeoForge:runStructureServer '-PhelmetsUndergarden=true' '-PhelmetsUndergardenStandalone=true'
```

Reports are `structure.ok` in `structure-undergarden` or
`structure-undergarden-standalone`, and `equipped.ok` in
`equipped-undergarden`, under `RuntimeTests/NeoForge/build/run/<loader-version>/`.

## Oritech Exo Helmet

```powershell
.\gradlew.bat :MismatchedHelmets:RuntimeTests:NeoForge:runStructureServer '-PhelmetsOritech=true'
.\gradlew.bat :MismatchedHelmets:RuntimeTests:NeoForge:runStructureServer '-PhelmetsOritech=true' '-PhelmetsOritechVisionFault=dispatch'
.\gradlew.bat :MismatchedHelmets:RuntimeTests:NeoForge:runStructureServer '-PhelmetsOritech=true' '-PhelmetsOritechVisionFault=receiver'
.\gradlew.bat :MismatchedHelmets:RuntimeTests:NeoForge:runEquippedClient '-PhelmetsOritech=true'
```

Run with NeoForge 26.1.2.114. The pinned Oritech build requires at least .109.
The dedicated server drives NeoForge's equipment scan on a test player and
checks native and mixed equip and removal, Exo-to-Exo continuity, existing
potions, invalid and held stacks, and the first scan after loading player data.
The fault modes change the dispatcher argument or the callback's stack use.
Mixed Night Vision should be refused once in the log while native effects
continue to work.

Find `structure.ok` and logs under `NeoForge/build/run/<loader-version>/` in
`structure-oritech` or the matching `structure-oritech-<fault>` directory.

The hidden, muted equipped client loads the packaged Helmets, Boots and
Leggings with Oritech, GeckoLib and Athena. It compares native and mixed Exo
geometry on the player and an armor stand, including both orientations, seam
UVs, deferred pose isolation, trim and glint passes, and the complete-left and
neutral fallbacks. It checks the mixed icon in inventory and hand and the
native source tooltip before and after reload. Find `equipped.png` and
`equipped.ok` under `equipped-oritech` in the same build directory.

## Roots Classic helmets

```powershell
.\gradlew.bat :MismatchedHelmets:RuntimeTests:NeoForge:runStructureServer '-PhelmetsRootsClassic=true'
.\gradlew.bat :MismatchedHelmets:RuntimeTests:NeoForge:runStructureServer '-PhelmetsRootsClassic=true' '-PhelmetsRootsTickFault=true'
.\gradlew.bat :MismatchedHelmets:RuntimeTests:NeoForge:runEquippedClient '-PhelmetsRootsClassic=true' '-PhelmetsRootsSiblings=true'
```

These profiles load the pinned Roots Classic JAR and exercise native self-repair
and Sylvan Terra on the mixed helmet. They force the native random rolls while
checking damage on the live root, stored sources, and equipped, held and backpack
dispatch. The fault case introduces an unknown Sylvan stack consumer. Mixed
Sylvan dispatch must be refused while native Sylvan and mixed Wildwood still
work. The ordinary structure run covers startup without Roots Classic.

The server also verifies both native staff casts and Wildwood healing with
mixed helmets. The sibling flag equips mixed Roots boots and leggings alongside
the mixed helmet and native chest piece and checks that all three can tick
independently. Each set bonus still requires the other armor slots. Use
`runStructureServer` with the sibling flag for those server checks alone.

The hidden, muted client checks both orientations of Sylvan + Wildwood with
native head meshes and texture passes, a turned head, trim, glint, inventory and
hand sprites, and normal and advanced source tooltips. It repeats the assertions
after resource reload. Add `'-Pneoforge_version=26.1.2.99'` for the minimum loader.

Find `structure.ok` and logs under `NeoForge/build/run/<loader-version>/` in
`structure-roots-classic`, `structure-roots-classic-tick-fault` and
`structure-roots-classic-siblings`. The joint client's `equipped.ok` and
`equipped.png` are in `equipped-roots-classic-siblings`.

## Forbidden Arcanus helmets

The NeoForge profile installs the pinned Forbidden Arcanus and Valhelsia Core
JARs with the packaged family mods. The dedicated server compares the native and
mixed Aureal rates, including equipped mixed siblings. It also exercises
modifier inheritance in the workbench, both purchase orders in smithing, native
wear and respawn, trim recomposition, and item codecs. The hidden, muted client
checks the native model passes and sprites, modifier title and texture selection,
and the custom-name exception. The client stages pinned JEI for the upstream
recipe sync path.

```powershell
.\gradlew.bat :MismatchedHelmets:RuntimeTests:NeoForge:runEquippedClient '-PhelmetsForbiddenArcanus=true'
.\gradlew.bat :MismatchedHelmets:RuntimeTests:NeoForge:runEquippedClient '-PhelmetsForbiddenArcanus=true' '-Pneoforge_version=26.1.2.99'
```

Use `runStructureServer` for the server checks alone. Logs and success markers
are in the `*-forbidden-arcanus` directories under `NeoForge/build/run/<loader-version>/`.

## Ice and Fire Community Edition helmets

The optional NeoForge profile resolves the pinned Ice and Fire CE 2.2, Uranus
and Jupiter JARs through the shared catalog. The server checks native damage
events and Tide effects with mixed HEAD, LEGS and FEET. The hidden, muted
client compares Red Dragon Scale, Forest Troll, Green Tide and Sheep Helmets
against the native models. It covers both orientations, head poses, trim and
glint, inventory and hand sprites, and native descriptions under the correct
source before and after resource reload.

```powershell
.\gradlew.bat :MismatchedHelmets:NeoForge:test
.\gradlew.bat :MismatchedHelmets:RuntimeTests:NeoForge:runEquippedClient '-PhelmetsIceAndFire=true'
.\gradlew.bat :MismatchedHelmets:RuntimeTests:NeoForge:runEquippedClient '-PhelmetsIceAndFire=true' '-Pneoforge_version=26.1.2.99'
.\gradlew.bat :MismatchedHelmets:RuntimeTests:NeoForge:runStructureServer '-PhelmetsIceAndFire=true' '-PhelmetsIceAndFireStandalone=true'
```

The standalone server stages Helmets without Boots and Leggings. Find logs
and success markers in the `*-ice-and-fire*` directories under
`NeoForge/build/run/<loader-version>/`.

## Just Dire Things helmets

The [NeoForge server test entry point](NeoForge/src/main/java/games/alejandrocoria/mismatchedhelmets/test/StructureTestNeoForge.java#L56)
lists the checks run by the JDT structure profile.

The optional NeoForge profile resolves the pinned JDT 1.6.11 through the shared
catalog. It checks the Workbench results, live FE and Pocket Generator transfers,
paid passive and Stupefy upgrades, recipe reload, native tier transforms, and typed
state saved to disk. The regular structure run covers optional absence.
The Stupefy server checks compare the native cast and worn target event,
payment and rollback, both clock phases, native sound and smoke calls, and
cooldown inheritance. They also exercise accepted, stale and repeated input
batches.

The incoming armor-wear checks compare native Celestigem and Eclipse Alloy
helmets with both mixed orientations at full, exact, partial and zero charge.
They also check Unbreaking, ordinary direct durability damage, and rollback
after a short extraction. The sibling variant uses a single hit against all
three equipped mixed pieces to check that they settle independently.

```powershell
.\gradlew.bat :MismatchedHelmets:RuntimeTests:NeoForge:runStructureServer '-PhelmetsJustDireThings=true'
.\gradlew.bat :MismatchedHelmets:RuntimeTests:NeoForge:runStructureServer '-PhelmetsJustDireThings=true' '-PhelmetsJdtWearSiblings=true'
```

Find the log and `structure.ok` in `structure-just-dire-things` or
`structure-just-dire-things-wear-siblings` under
`NeoForge/build/run/<loader-version>/`.

The same server verifies JDT refund credits from the workbench and paid
smithing, their preservation through tier changes, and actual upgrade item
drops after equipped wear or a stored Blazegold Stupefy cast. It compares
the owner and inverse outputs and checks cancelled wear and FE protection.
The joint profile also checks refunds from Boots and Leggings. Find the
break results in `refunds.txt` beside `structure.ok`.

The hidden, muted JDT settings client reuses that profile's world. It opens the
native menu from empty hands and drives the actual edit packets, including
keyboard and mouse capture, equipped and offhand slots, a charge while editing,
the Stupefy particle switch, and closing and reopening. It edits the intrinsic
Lava Repair switch and bindings on both orientations of a Blazegold/Eclipse
hybrid. The dedicated checks cover stale and invalid edits, equipped and
inventory binding admission, and hiding Lava Repair after a tier transform
while retaining its preferences. An intentionally invalid Lava settings
profile logs one warning and verifies that the other rows and repair stay
available.
The sibling variant also edits a native tool, mixed Boots and mixed Leggings
through their own controls. Find `settings.ok` in `jdt-settings` or
`jdt-settings-siblings` under the same loader-version directory.

```powershell
.\gradlew.bat :MismatchedHelmets:RuntimeTests:NeoForge:runJdtSettingsClient '-PhelmetsJustDireThings=true'
.\gradlew.bat :MismatchedHelmets:RuntimeTests:NeoForge:runJdtSettingsClient '-PhelmetsJustDireThings=true' '-PhelmetsJdtSettingsSiblings=true'
```

The JDT structure server also compares real target acquisition and equipped
Water Breathing ticks with native helmets. Its Debuff Remover checks cover
the native effect order, per-effect FE payment, interrupted casts and
the worn cooldown in both mixed orientations. The No AI checks compare
native mob selection, per-mob payment and feedback, and the concurrent
helmet cooldowns. The passive client exercises the
lightmap at the 25 FE threshold and checks vanilla potions, mixed Phase
Leggings and mixed Neptunium Helmets. It writes `passives.ok` under
`NeoForge/build/run/<loader-version>/jdt-passives/`.

```powershell
.\gradlew.bat :MismatchedHelmets:RuntimeTests:NeoForge:runJdtPassivesClient '-PhelmetsJustDireThings=true' '-PhelmetsAquaculture=true'
```

The presentation client drives the live keyboard and extra mouse routes with
all three armor products, including worn and stored Stupefy, Debuff Remover
and No AI casts. Dedicated checks reject stale or expanded input batches and compare
shared-bind FE spending with a native Eclipse Alloy Helmet. The client checks
native held priority, root tooltip components including the Shift-only
Lava Repair row, and
the extracted FE and durability rectangles at zero, partial and full charge.
It also compares the native Stupefy, Debuff Remover and No AI HUD draw commands
alongside mixed Ground Stomp and Decoy, including a combined helmet
overlay with one malformed cooldown record.
Find `presentation.ok` in `NeoForge/build/run/<loader-version>/jdt-presentation/`.

```powershell
.\gradlew.bat :MismatchedHelmets:RuntimeTests:NeoForge:runJdtPresentationClient '-PhelmetsJustDireThings=true'
```

The JDT structure server also checks Lava Repair against native helmets.
It covers hybrid and two-provider roots, fire protection while disabled,
saved preferences and progress cleanup, refused writes, and one repair
and sound per lava block in contested cases. It also interrupts a ritual by
replacing the stack or picking it up, then checks a fresh redrop. The sibling
profile checks that a disabled helmet leaves Boots and Leggings free to use
the same source. Results are in `lava-server.txt` beside `structure.ok`.

The hidden, muted Lava Repair client runs the matching structure server
first, then checks native particles, fast ascent, late tracking and repaired
stack synchronization. Find `lava.ok` and `lava.txt` in
`NeoForge/build/run/<loader-version>/jdt-lava[-siblings]/`.

```powershell
.\gradlew.bat :MismatchedHelmets:RuntimeTests:NeoForge:runJdtLavaClient '-PhelmetsJustDireThings=true'
.\gradlew.bat :MismatchedHelmets:RuntimeTests:NeoForge:runJdtLavaClient '-PhelmetsJustDireThings=true' '-PhelmetsJdtWearSiblings=true'
```

The JDT lifecycle uses packaged Helmets, Boots and Leggings with the pinned
JDT. Start the dedicated server and wait for
`NeoForge/build/run/<loader-version>/jdt-lifecycle/server.ready`, then launch
the hidden, muted client in a second terminal. It edits native settings,
then casts Stupefy, Debuff Remover and No AI from the inventory with one
real key event. It reconnects with the same helmet and verifies that all
three paused cooldowns resume when equipped. The server then saves a Lava
Repair helmet in mid-ascent. After both processes exit, run the recovery
task. It reopens the same world with JDT installed,
removes JDT for a save, and reinstalls it. The checks cover complete root
and source data, including both particle settings, charge, clocks and
bindings, and the purchased refund credits. Each reopen also checks the
original mob and airborne item by UUID. Recovery restores the item with its
saved damage and Lava preferences.
The interrupted ritual never consumes the old source after loading. A fresh
drop after reinstalling JDT repairs normally. Start the server again to
recreate the disposable world.

```powershell
.\gradlew.bat :MismatchedHelmets:RuntimeTests:NeoForge:runJdtLifecycleServer
.\gradlew.bat :MismatchedHelmets:RuntimeTests:NeoForge:runJdtLifecycleClient
.\gradlew.bat :MismatchedHelmets:RuntimeTests:NeoForge:verifyJdtRecovery
```

The stage markers and server logs are in the same `jdt-lifecycle` directory.
The client log is under its `client/logs/` directory. Use
`-PhelmetsJdtPort=<port>` in both connection commands if the default loopback
port 25596 is in use.

## Missing-source recovery

```powershell
.\gradlew.bat :MismatchedHelmets:RuntimeTests:Fabric:verifyRecovery :MismatchedHelmets:RuntimeTests:NeoForge:verifyRecovery
```

The lifecycle starts separate dedicated servers over one disposable world.
The [recovery script](recovery.gradle) builds the test mod JAR from
[`Common/src/recoveryFixture`](Common/src/recoveryFixture). The test installs that
JAR, removes it for two saves, reinstalls it with a partial decoder, then
restores complete native reads and reopens the world.
It checks both helmet orientations, one on a saved armor stand, and runs the
same cycle for Boots and Leggings in the shared world. Two isolated startup
checks replace or bypass the native capture site and confirm early refusal.

The world, stage logs and markers are under
`RuntimeTests/<loader>/build/run/<loader-version>/recovery/`. For the
NeoForge minimum add `-Pneoforge_version=26.1.2.99`.

## Dedicated client and server

For each loader, start `runWorkbenchServer` in one terminal. Once the server
has started, run `runWorkbenchClient` in another. Both tasks exit after two
sessions on the same dedicated server. The fixture loads the packaged Boots,
Leggings and Helmets builds and runs the client hidden and muted.

```powershell
.\gradlew.bat :MismatchedHelmets:RuntimeTests:Fabric:runWorkbenchServer
.\gradlew.bat :MismatchedHelmets:RuntimeTests:Fabric:runWorkbenchClient
```

Use `NeoForge` in the task path for that loader. Both commands accept
`-PhelmetsWorkbenchPort=25595` for the loopback port. The logs and
`connection.ok` markers are under
`RuntimeTests/<loader>/build/run/<loader-version>/workbench-connection/`.

To use release-generation siblings, supply a directory containing the Boots
and Leggings 1.1.0 JARs for the selected loader. Pass the same
`-PhelmetsPublishedSiblings=<directory>` to both commands. This profile keeps
its evidence under `workbench-connection-release/` and checks loaded recipes
for all three products.

## Equipped rendering

```powershell
.\gradlew.bat :MismatchedHelmets:RuntimeTests:Fabric:runEquippedClient :MismatchedHelmets:RuntimeTests:NeoForge:runEquippedClient
```

The task copies a disposable world from the structure server and opens it in
a hidden, muted client with the three packaged armor mods. It checks the head
split, live model poses, native render passes, fallback for missing assets and
unsupported geometry, and resource reload.
Find `equipped.png`, `equipped.ok` and the client log under
`RuntimeTests/<loader>/build/run/<loader-version>/equipped/`.

## Item rendering

```powershell
.\gradlew.bat :MismatchedHelmets:RuntimeTests:Fabric:runItemsClient :MismatchedHelmets:RuntimeTests:NeoForge:runItemsClient
```

The hidden client checks the native inventory, hand, dropped-item and frame
submissions with ordinary sprites, a cuboid, a special renderer and empty
models. It also checks the prepared models after a resource reload. Find
`items.png`, `items.ok` and the client log under
`RuntimeTests/<loader>/build/run/<loader-version>/items/`.

## Tooltips

```powershell
.\gradlew.bat :MismatchedHelmets:RuntimeTests:Fabric:runTooltipsClient :MismatchedHelmets:RuntimeTests:NeoForge:runTooltipsClient
```

The hidden client checks the native tooltip for both orientations with
advanced tooltips off and on. It verifies source IDs and trims, live root
enchantments and attributes, and bare and malformed diagnostics. Find
`tooltips.png`, `tooltips.ok` and the client log under
`RuntimeTests/<loader>/build/run/<loader-version>/tooltips/`.

For client tests, follow the shared
[client window contract](../../MismatchedThings/RuntimeTests/README.md#client-window-contract).

## Optional recipe viewers

```powershell
.\gradlew.bat :MismatchedHelmets:RuntimeTests:Fabric:verifyViewers :MismatchedHelmets:RuntimeTests:NeoForge:verifyViewers
```

The hidden client runs Helmets alone without a viewer, then JEI and REI each
with Helmets alone and with the full armor family. The fixtures use the shared
pinned artifact catalog. Select individual profiles using
`-PhelmetsViewerProfiles=none,jeiSolo,jeiFamily,reiSolo,reiFamily`.

The viewer runs query the shared category, open it repeatedly and render both
output tooltips through the installed viewer. They check that live examples
use the server's rules and that the Helmets contribution disappears and returns
after real recipe reloads. The vanilla usage controls require ordinary helmet
trims and reject generic mixed helmet trim previews. Logs and `viewer.ok` are
under `RuntimeTests/<loader>/build/run/<loader-version>/viewers/<profile>/`.
