# MismatchedThings

A family of independently installable Minecraft mods built from one repository.
This branch targets Minecraft 26.1.2 with Fabric and NeoForge.

## Mods

- [Mismatched Boots](mods/MismatchedBoots/README.md) combines two pairs of boots
  into two oppositely oriented mixed pairs. It is the currently playable armor product.
- [Mismatched Leggings](mods/MismatchedLeggings/README.md) is in development;
  composition, shared-workbench crafting, rendering, source tooltips and vanilla
  leggings behavior, anvil, crafting donor repair, grindstone, source-wise smithing
  missing-source recovery and optional JEI/REI integration are implemented;
  automated product checks and consolidated owner acceptance are complete.
- [Mismatched Helmets](mods/MismatchedHelmets/README.md) is in development;
  helmet composition is available in the shared workbench on both loaders.
- [MismatchedThings core](mods/MismatchedThings/README.md) owns the shared
  workbench and small shared config, tooltip and composition utilities. It is
  bundled inside each armor product artifact; no separate download is needed.

## Development

The optional [joint development runs](DevelopmentRuns/README.md) provide Fabric
and NeoForge clients/servers with Boots, Leggings, Helmets and pinned armor
compatibility mods. JEI is included on the clients. Individual product runs
remain available.

Run Gradle from this repository root using the checked-in wrapper. Boots sources,
resources and test fixtures live under `mods/MismatchedBoots/`, with projects
under `:MismatchedBoots` such as `:MismatchedBoots:Fabric` and
`:MismatchedBoots:RuntimeTests:NeoForge`. Mod identity and release metadata live
in [mod.properties](mods/MismatchedBoots/mod.properties); root `gradle.properties`
contains the technical baseline, not a default mod identity.

Publication is mod-scoped: `:MismatchedBoots:publishMod` or
`:MismatchedLeggings:publishMod`; there is no root `publishMod` task.
Boots' package checks and startup/network orchestration
belong to `:MismatchedBoots`, with outputs in that mod's `build/` directory.
The shared [test artifact catalog and resolver](mods/MismatchedThings/RuntimeTests/README.md#third-party-test-artifacts)
belong to `:MismatchedThings`, with staging in its `build/test-mods/` directory.
The root retains six explicit verification conveniences:
`prepareTestModArtifacts`, `verifyTestModArtifacts`, `verifyPackagedDependencies`,
`verifyPackagedDependencyChecks`, `verifyLoaderServerStartup` and
`verifyLoaderNetworking`. The two catalog tasks delegate to Things; the other
four delegate to Boots.

See [the runtime test guide](mods/MismatchedBoots/RuntimeTests/README.md) for
maintained validation commands. Production artifacts remain separate Fabric
and NeoForge builds of each armor product, each with its independently versioned
loader-specific core nested inside. Core sources and standalone controls live
under `mods/MismatchedThings/` and `:MismatchedThings`.
