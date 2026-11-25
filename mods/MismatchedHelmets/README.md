# Mismatched Helmets

Independent helmet-composition mod in development for Minecraft 26.1.2 on
Fabric and NeoForge.

Combine two helmets in the shared Mismatched Workbench to get two mixed
helmets with opposite orientations. Both sources are shown when equipped,
in the inventory and hand, on the ground, and in item frames.

## Development

Import the root Gradle project in IntelliJ to use the MismatchedHelmets Fabric
and NeoForge client and server configurations. Each loader keeps its own
`runs/client` and `runs/server` directories under this mod.

Build the two artifacts from the repository root with
`:MismatchedHelmets:Fabric:assemble` and `:MismatchedHelmets:NeoForge:assemble`.
Both bundle MismatchedThings and can run independently of Boots and Leggings.

The [joint development runs](../../DevelopmentRuns/README.md) load all three
armor products. The server loads `config/mismatchedhelmets-attributes.toml`
and `config/mismatchedhelmets-components.toml` when it starts. In singleplayer,
the rules are loaded when the world opens.

See the [runtime test guide](RuntimeTests/README.md) for dedicated-server checks.
