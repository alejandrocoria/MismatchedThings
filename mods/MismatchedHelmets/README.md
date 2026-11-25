# MismatchedHelmets

MismatchedHelmets combines two helmets into two oppositely oriented mixed helmets
on Fabric and NeoForge.

## Installation

Install it on both the client and the server, using the same mod loader on both
sides. Cross-loader connections are unsupported. Fabric also requires Fabric API.

MismatchedThings is bundled. Other Mismatched armor mods are optional. Installed
together, they share one workbench while keeping their own items and configuration.

With the bundled MismatchedThings 1.1.0 core, installed MismatchedBoots must be
version 1.1.0 or newer.

## Crafting

Craft a **Mismatched Workbench** with six planks (any combination), shears and a
diamond in this 3x3 arrangement:

```text
plank  shears   plank
plank  diamond  plank
plank  empty    plank
```

Place one ordinary helmet in each workbench input. The left input supplies the
left side of the primary output. The right supplies its right side. Both inverse
helmets are visible as separate results. Taking either consumes the two inputs
once. The other result remains available until taken or returned when the screen
closes. Workbench inputs must be helmets from the helmet armor tag, which
excludes carved pumpkins, decorative heads and existing mixed helmets.

Crafting grids and Crafters can repair an existing mixed helmet with an ordinary
helmet matching either stored source.

## Combined behavior

- By default, maximum and remaining durability are the conservative average of
  the two sources, rounded down. Mending and Unbreaking operate normally afterward.
- Attributes follow configurable per-attribute policies. Common vanilla bonuses
  average compatible modifiers. Unknown attributes retain the left source's
  contribution in each orientation by default.
- Enchantments from both sources are copied to both results. Equal levels gain
  one level, capped at the enchantment's normal maximum plus one.
- Unknown components are inherited from the left source of each result by
  default. Supported component policies can be configured on the server.

Respiration and Aqua Affinity work normally while the mixed helmet is worn.
Either source can contribute a turtle shell's Water Breathing, gold's piglin
protection or leather's freeze immunity.

An anvil repairs the live mixed helmet with a material or ordinary helmet
matching either source, and supports renaming and compatible enchantments.
A grindstone can disenchant one mixed helmet or repair it with a matching
ordinary helmet. Its XP payout is bounded and occurs only on extraction.
Smithing applies loaded trim and upgrade recipes to each eligible source, using
one addition and one template where required for the mixed result.

Enchantments newly granted by a source upgrade also reach the live helmet.
Each grant keeps the higher granted or live level.

## Rendering and compatibility

Item views combine both source appearances. The artwork is front-facing, so the
wearer's left appears on the viewer's right.

Equipped standard humanoid armor splits the helmet in half and preserves native
animation, dye and trims. Unsupported equipped geometry can fall back to the
complete left source or a neutral helmet. Unsupported item geometry can fall
back to two superimposed complete source models. The tooltip identifies the left
and right sources.

Compatibility is automatic when other mods use normal equipment semantics,
data components, attributes, durability, enchantments and standard equipment
models. Custom behavior can require dedicated compatibility.

If a source mod is removed, the mixed helmet keeps its stored data and becomes
inactive. It can still be worn, moved or renamed. Loading the world with the
source mod installed again restores the helmet when its data can be read.
Commands that create a bare stack produce an unequippable diagnostic item with
a workbench hint.

## Optional recipe viewers

JEI and REI show examples in the shared **Mismatched Workbench** category supplied
by Things. Each current family product contributes its own inputs and both ordered
results only when installed, using loaded recipes and synchronized server rules.

## Development

This mod lives in the [MismatchedThings repository](../../README.md). Run the
Gradle wrapper from the repository root. See
[the runtime test guide](RuntimeTests/README.md) for validation commands and paths.

The production client tasks are `:MismatchedHelmets:Fabric:runClient` and
`:MismatchedHelmets:NeoForge:runClient`. Generated IntelliJ launch names identify
the mod, loader and side. Each loader has its own `runs/client` and `runs/server`.
Mod identity and version live in [mod.properties](mod.properties).

Build both loader artifacts with `:MismatchedHelmets:Fabric:assemble` and
`:MismatchedHelmets:NeoForge:assemble`.

The [joint development runs](../../DevelopmentRuns/README.md) load all three
armor products. The server loads `config/mismatchedhelmets-attributes.toml`
and `config/mismatchedhelmets-components.toml` when it starts. In singleplayer,
the rules are loaded when the world opens.
