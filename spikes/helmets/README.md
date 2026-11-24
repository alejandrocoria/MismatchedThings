# Helmet rendering and behavior spike

This opt-in fixture targets Minecraft 26.1.2. It exercises native admission,
turtle-shell behavior, equipped head geometry and item-model clipping. The
fixture mod id is `helmet_probe`.

Run from the repository root with Java 25:

```powershell
.\gradlew.bat :HelmetsSpike:Fabric:verifyProbe -PhelmetsSpike=true
.\gradlew.bat :HelmetsSpike:NeoForge:verifyProbe -PhelmetsSpike=true
.\gradlew.bat :HelmetsSpike:NeoForge:verifyProbe -PhelmetsSpike=true -PhelmetsFamily=true
.\gradlew.bat :HelmetsSpike:NeoForge:verifyProbe -PhelmetsSpike=true '-Pneoforge_version=26.1.2.99'
```

`-PhelmetsFamily=true` equips current packaged Boots and Leggings alongside
the probe helmet. The default run uses the current Things JAR by itself.
The server creates the disposable world that the hidden, muted client opens.
Each loader writes run data, results (`server.ok`, `client.ok`, `heads.png`
and failure traces) and console logs beneath its own `build/` directory,
partitioned by loader version and mode.

When maintained Helmets tests cover these cases, remove this directory and
the opt-in settings block together.
