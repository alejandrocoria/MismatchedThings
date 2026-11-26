# Create Fly diving helmet spike

This disposable Fabric probe uses the pinned Create Fly artifact and the same
packaged family JARs as the maintained Helmets compatibility profile. The init
script installs the probe mixins only in the runtime test mod and redirects
the test output to `build/helmets-create-fly-diving/runtime`.

```powershell
.\gradlew.bat --offline -I spikes/helmets-create-fly-diving/observe.init.gradle :MismatchedHelmets:RuntimeTests:Fabric:runEquippedClient '-PhelmetsCreateFly=true'
```

The dedicated server writes `diving-server.txt` under `run/<loader>/structure-create-fly`.
The hidden client writes `diving-client.txt` under `run/<loader>/equipped-create-fly`.
The profile also writes its usual equipped scene screenshot.

The worn-item hook returns the actual HEAD stack for a valid mixed helmet
with an exact Copper or Netherite Diving source. The fire-set hook wraps the
first `getItem()` call in the pinned set predicate, where Create checks the
HEAD item class. It supplies a diving source's identity for that check only.
Create reads the root's own lava resistance and all other slots as usual.
Any production version should verify that the targeted call still serves
that HEAD class check.
