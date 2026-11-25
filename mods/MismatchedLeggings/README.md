# MismatchedLeggings

MismatchedLeggings takes two ordinary pairs of leggings and produces two mixed
results with the left and right sides swapped between them. It runs on Fabric
and NeoForge.

## Installation

Install the mod on both the client and the server. Use the same mod loader
on both sides. Fabric also requires Fabric API.

MismatchedThings is bundled with the mod. Other Mismatched armor mods are
optional. When installed together, they share one workbench and keep their own
items and configuration.

If you install MismatchedBoots alongside another Mismatched armor mod using
MismatchedThings 1.1.0, use Boots 1.1.0 or newer.

## Crafting

Craft a **Mismatched Workbench** with six planks (any combination), shears and a
diamond in the arrangement below.

```text
plank  shears   plank
plank  diamond  plank
plank  empty    plank
```

Place one ordinary pair of leggings in each workbench input. The left input
supplies the left side of the primary result and the right input supplies its
right side. The other result swaps the two sides. Taking either result consumes
the two inputs once. You can claim the other result by taking it or closing the
screen.

Use a crafting grid or Crafter to repair a mixed item with an ordinary pair of
leggings matching either stored source.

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

Swift Sneak works normally while the mixed leggings are worn.

An anvil repairs a mixed item with a material or an ordinary pair of leggings
matching either stored source. It also supports renaming and compatible
enchantments.

A grindstone can disenchant a mixed item or repair it with an ordinary pair of
leggings matching either stored source. It awards a bounded amount of XP when
you take the result. Anvils and grindstones accept one mixed item at a time.

Smithing applies loaded trim and upgrade recipes to each eligible source.
You pay one addition and one template if the recipe requires a template.
Smithing updates the stored sources with the recipe results.
New enchantments granted by a source upgrade also reach the mixed item.
Each grant keeps the higher of the granted level and the current level.

## Rendering and compatibility

Item views combine both source appearances. The artwork is front-facing, so
the wearer's left appears on the viewer's right.

Equipped standard humanoid armor takes one leg from each source and splits
the waist, preserving native animation, dye and trims. Unsupported equipped
geometry can fall back to the complete left source or neutral leggings.

Custom item or armor renderers can require dedicated compatibility. In item
views, an unsupported split can fall back to two overlapping source models.
If either source has nothing to draw, the item shows a diagnostic model.
The tooltip identifies the left and right sources.

Compatibility is automatic when other mods use normal equipment semantics,
data components, attributes, durability, enchantments and standard equipment
models. Custom gameplay behavior can require dedicated compatibility.

If a source mod is removed, the mixed item retains its saved data and becomes
inactive. You can move it or rename it. It can stay equipped when its saved
equipment state can be preserved. Loading the world with the source mod
installed again restores the item if its saved data can be read.

The creative inventory omits the bare item. Commands that create a mixed item
without source data produce a diagnostic item with a workbench hint. The game
blocks equipping this item by ordinary use, armor slots or a dispenser.

## Optional recipe viewers

JEI and REI show examples in the shared **Mismatched Workbench** category
provided by MismatchedThings. Each installed Mismatched armor mod contributes
examples of its inputs and both results using loaded recipes and synchronized
server rules. Place the items in the workbench by hand.

## Development

Run the Gradle wrapper from the [MismatchedThings repository](../../README.md)
root. See the [runtime test guide](RuntimeTests/README.md) for validation
commands and paths.

The production client tasks are `:MismatchedLeggings:Fabric:runClient` and
`:MismatchedLeggings:NeoForge:runClient`. Generated IntelliJ launch names identify
the mod, loader and side. Each loader has its own `runs/client` and `runs/server`
directories. Mod identity and version live in [mod.properties](mod.properties).

Build both loader artifacts with `:MismatchedLeggings:Fabric:assemble` and
`:MismatchedLeggings:NeoForge:assemble`. The
[joint development runs](../../DevelopmentRuns/README.md) load all three armor
mods together.

For promotional photos and Replay Mod recordings, use the separate
[shared Fabric media client](../../DevelopmentRuns/media/README.md), not the ordinary indev client.

The publication entry is `:MismatchedLeggings:publishMod` (both loaders).
The packaged product verification entry is `:MismatchedLeggings:verifyProduct`;
its required inputs and coverage are documented in the runtime guide.

### Release changelogs

All family mods use one change list for the upcoming release, without version
headings or accumulated beta history. Use `Added:` followed by the new functionality
as a natural continuation of "Added", `Changed:` for the new observable behavior,
and `Fixed:` for the problem that occurred, normally without implementation details.
New compatibilities belong in a separate generated section, not duplicate `Added:`
entries. Only compatibilities added in that release belong there; an empty loader
list must omit the entire section.

[doc/changelog.md](doc/changelog.md) is the shared release template. The
[Fabric](doc/compatibility/fabric.md) and [NeoForge](doc/compatibility/neoforge.md)
fragments contain only Markdown list entries for compatibility added in the
release being prepared, not a cumulative catalog. Replace their contents for
each release; leave a fragment empty when that loader has no new compatibility.

Each loader's `processDocs` task inserts its fragment under `Added compatibility`,
with no blank line between the heading and list. An empty or whitespace-only
fragment omits the entire section. Both CurseForge and Modrinth publication
tasks depend on this generation and use the resulting `build/doc/changelog.md`.
To preview both changelogs without publishing, run
`./gradlew :MismatchedLeggings:Fabric:processDocs :MismatchedLeggings:NeoForge:processDocs`.
