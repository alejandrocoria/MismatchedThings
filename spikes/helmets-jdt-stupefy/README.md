# Mixed Helmets Stupefy spike

This opt-in NeoForge mod probes JDT 1.6.11 against the packaged armor mods.
It exercises the native cast and target event, uses the real mixed HEAD stack
for payment, and compares both cooldown phases and sounds with native helmets.
Its hidden, muted client compares native HUD draw commands in both phases.
With siblings enabled, mixed Ground Stomp and Decoy must still draw.

From the repository root on Windows:

```powershell
.\gradlew.bat --offline '-PhelmetsJdtStupefySpike=true' :HelmetsJdtStupefySpike:runSpikeServer
.\gradlew.bat --offline '-PhelmetsJdtStupefySpike=true' '-PhelmetsJdtStupefySiblings=true' :HelmetsJdtStupefySpike:runSpikeClient
```

`runSpikeClient` runs its matching server fixture first. Add
`'-Pneoforge_version=26.1.2.99'` for the minimum NeoForge version. Results are
in `build/run/<NeoForge version>/<standalone or siblings>/<server or client>/`
under this spike. Look for `spike.ok` and `logs/latest.log`.

The candidate is called directly by the server fixture. Input packets, upgrade
purchases and settings UI are outside this spike. The production integration
and development worlds are separate from the probe.
