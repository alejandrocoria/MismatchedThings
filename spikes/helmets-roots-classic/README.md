# Roots Classic equipped helmet spike

This opt-in probe exercises the packaged Mismatched Helmets renderer against
the pinned Roots Classic 1.6.7 JAR. The Gradle init script adds Roots Classic
to the existing server and hidden, muted equipped client. It generates copies
of the gallery and checks in the spike build directory, leaving the normal
test modules and release artifacts on their ordinary paths.

```powershell
.\gradlew.bat -I spikes/helmets-roots-classic/observe.init.gradle :MismatchedHelmets:RuntimeTests:NeoForge:runEquippedClient --offline --console=plain
```

Add `'-Pneoforge_version=26.1.2.99'` to repeat on the minimum supported NeoForge.
Look in `build/helmets-roots-classic-spike/run/<loader-version>/equipped/` for
`equipped.ok`, `equipped.png`, and `logs/latest.log`. The probe runs before and
after client resource reload.

The checks compare the actual mixed submissions against the native Roots HEAD
models, including clipped child geometry, pose, texture, trim and foil. Both
source orientations, the Hood/Mask combination, item sprites and native source
tooltip lines are covered. The synthetic trim exercises the equipped layer
renderer and does not establish smithing recipe eligibility.
