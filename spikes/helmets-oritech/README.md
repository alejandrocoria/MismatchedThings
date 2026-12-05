# Oritech Exo Helmet rendering spike

Run the probe from the repository root with NeoForge 26.1.2.114:

```powershell
.\gradlew.bat -I spikes/helmets-oritech/observe.init.gradle :MismatchedHelmets:RuntimeTests:NeoForge:runEquippedClient '-PhelmetsOritech=true' --offline --console=plain
```

The init script loads the pinned Oritech and GeckoLib artifacts and uses the
maintained client launcher, which hides the window before startup and mutes
audio. All spike classes and mixins are confined to the disposable test mod.
Look under `build/helmets-oritech-spike/run/26.1.2.114/` for
`structure-oritech/structure.ok`, `equipped-oritech/equipped.ok`, and
`equipped-oritech/equipped.png`.

The server uses the maintained
[Night Vision checks](../../mods/MismatchedHelmets/RuntimeTests/README.md#oritech-exo-helmet)
against the production dispatcher hooks.

The client captures the native GeckoLib HEAD material and vertices for the
local player's avatar. A scoped test mixin clips baked quads before the
renderer applies the native pose matrix, then the probe submits owned vertex
lists. The probe tests the two boxes in Oritech's pinned asset, repeats after
resource reload, and makes no performance claim for normal world rendering.
