# Oritech Exo Helmet spike

Run the probe from the repository root with NeoForge 26.1.2.114:

```powershell
.\gradlew.bat -I spikes/helmets-oritech/observe.init.gradle :MismatchedHelmets:RuntimeTests:NeoForge:runEquippedClient --offline --console=plain
```

The init script loads the pinned Oritech and GeckoLib artifacts and uses the
maintained client launcher, which hides the window before startup and mutes
audio. All spike classes and mixins are confined to the disposable test mod.
Look under `build/helmets-oritech-spike/run/26.1.2.114/` for the gameplay marker
`structure/exo-vision.ok`, `equipped/equipped.ok`, and `equipped/equipped.png`.

The server probe drives the actual NeoForge equipment change detection. It
compares the stock behavior with two experimental adapters, native dispatch
for mixed Exo and the same dispatch with continuity across Exo-to-Exo changes.
Its persistence check serializes and reloads a player, then runs the first
equipment scan of the restored player.

The client captures the native GeckoLib HEAD material and vertices for the
local player's avatar. A scoped test mixin clips baked quads before the
renderer applies the native pose matrix, then the probe submits owned vertex
lists. The probe tests the two boxes in Oritech's pinned asset, repeats after
resource reload, and makes no performance claim for normal world rendering.
