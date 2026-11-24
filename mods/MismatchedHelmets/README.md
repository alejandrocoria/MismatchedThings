# Mismatched Helmets

Independent helmet-composition mod in development for Minecraft 26.1.2 on
Fabric and NeoForge.

The development build currently includes the shared Mismatched Workbench.
Helmet composition is planned for a later stage.

## Development

Import the root Gradle project in IntelliJ to use the MismatchedHelmets Fabric
and NeoForge client and server configurations. Each loader keeps its own
`runs/client` and `runs/server` directories under this mod.

Build the two artifacts from the repository root with
`:MismatchedHelmets:Fabric:assemble` and `:MismatchedHelmets:NeoForge:assemble`.
Both bundle MismatchedThings and can run independently of Boots and Leggings.

See the [runtime test guide](RuntimeTests/README.md) for dedicated-server checks.
