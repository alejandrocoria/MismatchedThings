package games.alejandrocoria.helmetsjdtspike.mixin;

import com.direwolf20.justdirethings.client.screens.ToolSettingScreen;
import com.direwolf20.justdirethings.common.items.interfaces.Ability;
import com.direwolf20.justdirethings.common.items.interfaces.AbilityParams;
import com.direwolf20.justdirethings.common.items.interfaces.ToggleableTool;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import games.alejandrocoria.helmetsjdtspike.Candidate;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.EnumSet;

@Mixin(value = ToolSettingScreen.class, priority = 900, remap = false)
abstract class ScreenMixin {
    @Shadow
    protected ItemStack tool;
    @Shadow
    private EnumSet<Ability> abilities;

    @WrapOperation(method = {"<init>", "init", "refreshButtons", "mouseClicked"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;getItem()Lnet/minecraft/world/item/Item;"))
    private Item helmetsSpike$metadata(ItemStack stack, Operation<Item> original) {
        return Candidate.metadata(stack).orElseGet(() -> original.call(stack));
    }

    @WrapOperation(method = {"init", "mouseClicked"}, at = @At(value = "INVOKE",
            target = "Lcom/direwolf20/justdirethings/common/items/interfaces/ToggleableTool;getAbilities()Ljava/util/EnumSet;"))
    private EnumSet<Ability> helmetsSpike$abilities(ToggleableTool item, Operation<EnumSet<Ability>> original) {
        return Candidate.metadata(tool).isPresent() ? Candidate.abilities(tool) : original.call(item);
    }

    @WrapOperation(method = "refreshButtons", at = @At(value = "INVOKE",
            target = "Lcom/direwolf20/justdirethings/common/items/interfaces/ToggleableTool;getAbilityParams(Lcom/direwolf20/justdirethings/common/items/interfaces/Ability;)Lcom/direwolf20/justdirethings/common/items/interfaces/AbilityParams;"))
    private AbilityParams helmetsSpike$parameters(ToggleableTool item, Ability ability, Operation<AbilityParams> original) {
        return Candidate.metadata(tool).isPresent() ? Candidate.donor(tool, ability).getAbilityParams(ability) : original.call(item, ability);
    }

    @WrapOperation(method = "refreshButtons", at = @At(value = "INVOKE",
            target = "Lcom/direwolf20/justdirethings/common/items/interfaces/ToggleableTool;getToolValue(Lnet/minecraft/world/item/ItemStack;Ljava/lang/String;)I"))
    private int helmetsSpike$value(ItemStack stack, String name, Operation<Integer> original) {
        if (Candidate.metadata(stack).isEmpty()) {
            return original.call(stack, name);
        }
        var view = new ItemStack((Item) Candidate.donor(stack, Ability.byName(name)));
        view.applyComponents(stack.getComponents());
        return ToggleableTool.getToolValue(view, name);
    }

    @Inject(method = "refreshButtons", at = @At("HEAD"))
    private void helmetsSpike$refresh(CallbackInfo ci) {
        if (Candidate.metadata(tool).isPresent()) {
            abilities = Candidate.abilities(tool);
        }
    }

    @Inject(method = "toggleSetting", at = @At("HEAD"), cancellable = true)
    private void helmetsSpike$toggle(String name, CallbackInfo ci) {
        if (Candidate.metadata(tool).isPresent()) {
            // This spike observes local widget routing. Real edits will require server validation.
            ToggleableTool.setSetting(tool, name, !ToggleableTool.getSetting(tool, name));
            ci.cancel();
        }
    }
}
