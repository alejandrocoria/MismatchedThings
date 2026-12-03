# Helmets Lava Repair spike

The opt-in project stages the packaged armor mods and JDT 1.6.11 from the
shared test catalog. It generates a candidate from the maintained Leggings
ritual and substitutes Helmets identity and structural validation. The two
item overrides exist only in the spike mixin. Ordinary builds do not load
these classes.

From the repository root, run the server before the hidden, muted client.
The client copies that disposable world into its own run directory and
observes spawned items through the integrated server's normal tracking.

```powershell
.\gradlew.bat ':HelmetsJdtLavaSpike:runSpikeServer' '-PhelmetsJdtLavaSpike=true'
.\gradlew.bat ':HelmetsJdtLavaSpike:runSpikeClient' '-PhelmetsJdtLavaSpike=true'
```

Add `'-PhelmetsJdtLavaSiblings=true'` to both commands to include the current
Boots and Leggings JARs. The server then exercises both siblings separately
and in competition with a mixed helmet for the same source. The client
checks native particle instances, ascent and synchronized repair, including
an item tracked after the ritual has started. The report records the small
settling steps near the top separately from the fast ascent.

Reports and logs are in `build/run/<loader-version>/<standalone|siblings>/`.
The production controls, tooltip and composition-time cleanup are outside
the spike.
