# Just Dire Things helmet foundation spike

This opt-in NeoForge mod runs against the packaged armor mods and the pinned
Just Dire Things 1.6.11. It probes Workbench outputs, independent root FE and
upgrade flags, native charging, paid smithing, and JDT screen selection. The
screen toggle exercises local widget routing only. Server-side settings edits,
bindings, and ability effects are outside this probe.

From the repository root on Windows, run the server fixture before its hidden,
muted client. The second command runs the same checks with Boots and Leggings
installed alongside Helmets.

```powershell
.\gradlew.bat --offline -PhelmetsJdtSpike=true :HelmetsJdtSpike:runSpikeServer :HelmetsJdtSpike:runSpikeClient
.\gradlew.bat --offline -PhelmetsJdtSpike=true -PhelmetsJdtSpikeSiblings=true :HelmetsJdtSpike:runSpikeServer :HelmetsJdtSpike:runSpikeClient
```

The commands assume the existing Gradle and mod artifact caches are populated.
Use `'-Pneoforge_version=26.1.2.99'` to repeat a graph on the supported floor.
Each side writes `spike.ok` or `spike.failure.txt` in
`build/run/<NeoForge version>/<standalone or siblings>/<server or client>`
under this spike directory.
