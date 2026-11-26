# Better End Crystalite helmet rendering spike

Run from the repository root.

```powershell
.\gradlew.bat --offline -I spikes/helmets-better-end/observe.init.gradle :MismatchedHelmets:RuntimeTests:Fabric:runEquippedClient
```

The init script extends the existing hidden and muted equipped test with the
pinned Better End graph from the shared artifact catalog. It writes the
generated test sources and all run files under
`build/helmets-better-end-renderer/probe`. The test-only mixins run against the
unmodified Helmets production JAR.

Check `run/<fabric-loader>/equipped/crystalite-spike.ok` for the result and
`equipped.png` in the same directory for the six-example gallery. The client
compares native and mixed geometry and materials, examines queued head poses
and fallbacks, and repeats the checks after a resource reload. The temporary
tag projection is used to observe Better End's own tooltip. Gameplay changes
belong to the production implementation.
