# Mismatched Helmets runtime tests

Run the source data, equipment and pair composition checks from the repository root.

```powershell
.\gradlew.bat :MismatchedHelmets:RuntimeTests:Fabric:runStructureServer :MismatchedHelmets:RuntimeTests:NeoForge:runStructureServer
```

Each check uses a dedicated server and installs the corresponding packaged
Helmets JAR in a disposable instance under
`RuntimeTests/<loader>/build/run/<loader-version>/structure/`. The server
log and `structure.ok` marker are in that instance.

For client tests, follow the shared
[client window contract](../../MismatchedThings/RuntimeTests/README.md#client-window-contract).
