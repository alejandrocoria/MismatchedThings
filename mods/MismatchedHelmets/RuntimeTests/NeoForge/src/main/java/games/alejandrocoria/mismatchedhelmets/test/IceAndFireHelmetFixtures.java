package games.alejandrocoria.mismatchedhelmets.test;

import games.alejandrocoria.mismatchedthings.api.MismatchedWorkbench;
import games.alejandrocoria.mismatchedthings.api.WorkbenchInput;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class IceAndFireHelmetFixtures {
    private IceAndFireHelmetFixtures() {
    }

    static boolean familyInstalled() {
        var mods = ModList.get();
        return mods.isLoaded("mismatchedboots") && mods.isLoaded("mismatchedleggings");
    }

    static Object option(String field) throws ReflectiveOperationException {
        var type = Class.forName("com.iafenvoy.iceandfire.config.IafCommonConfig");
        var armors = type.getField("armors").get(type.getField("INSTANCE").get(null));
        return armors.getClass().getField(field).get(armors);
    }

    static ItemStack mixed(MinecraftServer server, String first, ItemStack partner) {
        return pair(server, item(first), partner).getFirst();
    }

    static List<ItemStack> pair(MinecraftServer server, ItemStack first, ItemStack second) {
        var input = new WorkbenchInput(first, second);
        var level = server.overworld();
        var recipe = level.recipeAccess().getRecipeFor(MismatchedWorkbench.recipeType(), input, level).orElseThrow();
        var pair = recipe.value().assemblePair(input, level.registryAccess());
        require(pair.isComplete(), "Workbench refused " + first + "/" + second);
        return List.of(pair.primary(), pair.inverse());
    }

    static ItemStack item(String name) {
        return new ItemStack(BuiltInRegistries.ITEM.getOptional(Identifier.parse("iceandfire:" + name)).orElseThrow());
    }
}
