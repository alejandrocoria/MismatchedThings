package games.alejandrocoria.mismatchedhelmets.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import games.alejandrocoria.mismatchedhelmets.compatibility.forbiddenarcanus.ForbiddenModifierAdapter;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedhelmets.interaction.HelmetSmithing;
import games.alejandrocoria.mismatchedhelmets.interaction.HelmetSmithingState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(SmithingMenu.class)
abstract class SmithingMenuMixin implements HelmetSmithingState {
    @Shadow
    @Final
    private Level level;
    @Unique
    private HelmetSmithing.Result mismatchedhelmets$match;
    @Unique
    private List<ItemStack> mismatchedhelmets$inputs;
    @Unique
    private boolean mismatchedhelmets$modifierHandled;

    @Inject(method = "createResult", at = @At("HEAD"), cancellable = true)
    private void mismatchedhelmets$begin(CallbackInfo callback) {
        mismatchedhelmets$match = null;
        mismatchedhelmets$inputs = null;
        mismatchedhelmets$modifierHandled = false;
        var menu = (SmithingMenu) (Object) this;
        for (int slot = SmithingMenu.TEMPLATE_SLOT; slot <= SmithingMenu.ADDITIONAL_SLOT; slot++) {
            if (HelmetsContent.suspendedHelmetData(menu.getSlot(slot).getItem()).isPresent()) {
                mismatchedhelmets$clearResult();
                callback.cancel();
                return;
            }
        }
        var base = menu.getSlot(SmithingMenu.BASE_SLOT).getItem();
        if (MixedHelmetStructure.isMixedItem(base) && MixedHelmetStructure.validData(base).isEmpty()) {
            mismatchedhelmets$clearResult();
            callback.cancel();
            return;
        }
        if (level instanceof ServerLevel server && MixedHelmetStructure.isMixedItem(base)) {
            var decision = ForbiddenModifierAdapter.smithing(server, menu.getSlot(SmithingMenu.TEMPLATE_SLOT).getItem(),
                    base, menu.getSlot(SmithingMenu.ADDITIONAL_SLOT).getItem());
            if (decision.handled()) {
                mismatchedhelmets$modifierHandled = true;
                mismatchedhelmets$clearResult();
                decision.result().ifPresent(this::mismatchedhelmets$installMatch);
                callback.cancel();
            }
        }
    }

    @Inject(method = "createResult", at = @At("RETURN"))
    private void mismatchedhelmets$trySources(CallbackInfo callback) {
        var menu = (SmithingMenu) (Object) this;
        var base = menu.getSlot(SmithingMenu.BASE_SLOT).getItem();
        if (mismatchedhelmets$modifierHandled || !(level instanceof ServerLevel server) || MixedHelmetStructure.validData(base).isEmpty()) {
            return;
        }
        var result = (ResultContainer) menu.getSlot(SmithingMenu.RESULT_SLOT).container;
        // Datapacks can add broad armor tags and admit invisible native root-only trims.
        // Only the generic trimmable_armor recipe yields to source-wise application; dedicated results win.
        boolean genericTrim = HelmetSmithing.isGenericRootTrim(result.getRecipeUsed());
        if (!result.getItem(0).isEmpty() && !genericTrim) {
            return;
        }
        if (genericTrim) {
            mismatchedhelmets$clearResult();
        }
        HelmetSmithing.evaluate(server, menu.getSlot(SmithingMenu.TEMPLATE_SLOT).getItem(), base,
                menu.getSlot(SmithingMenu.ADDITIONAL_SLOT).getItem()).ifPresent(this::mismatchedhelmets$installMatch);
    }

    @Override
    public boolean mismatchedhelmets$validateSmithingPreview() {
        if (mismatchedhelmets$match == null || !(level instanceof ServerLevel server)) {
            return true;
        }
        var menu = (SmithingMenu) (Object) this;
        var inputs = List.of(menu.getSlot(SmithingMenu.TEMPLATE_SLOT).getItem(), menu.getSlot(SmithingMenu.BASE_SLOT).getItem(),
                menu.getSlot(SmithingMenu.ADDITIONAL_SLOT).getItem());
        var modifiers = ForbiddenModifierAdapter.smithing(server, inputs.get(0), inputs.get(1), inputs.get(2));
        var fresh = modifiers.handled() ? modifiers.result().orElse(null)
                : HelmetSmithing.hasDirectResult(server, inputs.get(0), inputs.get(1), inputs.get(2)) ? null
                : HelmetSmithing.evaluate(server, inputs.get(0), inputs.get(1), inputs.get(2)).orElse(null);
        if (mismatchedhelmets$sameInputs(inputs) && fresh != null
                && fresh.primary() == mismatchedhelmets$match.primary()
                && fresh.additional() == mismatchedhelmets$match.additional()
                && ItemStack.matches(fresh.output(), mismatchedhelmets$match.output())
                && ItemStack.matches(menu.getSlot(SmithingMenu.RESULT_SLOT).getItem(), mismatchedhelmets$match.output())) {
            return true;
        }
        mismatchedhelmets$clearResult();
        mismatchedhelmets$match = null;
        mismatchedhelmets$inputs = null;
        return false;
    }

    @WrapOperation(method = "onTake", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/inventory/ResultContainer;awardUsedRecipes(Lnet/minecraft/world/entity/player/Player;Ljava/util/List;)V"))
    private void mismatchedhelmets$awardBoth(ResultContainer results, Player player, List<ItemStack> inputs,
                                              Operation<Void> original, @Local(argsOnly = true) ItemStack taken) {
        var match = mismatchedhelmets$match;
        boolean awardAdditional = match != null && match.additional() != null && results.getRecipeUsed() == match.primary()
                && mismatchedhelmets$sameInputs(inputs)
                && (taken.isEmpty() || ItemStack.isSameItemSameComponents(taken, match.output()));
        try {
            original.call(results, player, inputs);
        } finally {
            mismatchedhelmets$match = null;
            mismatchedhelmets$inputs = null;
        }
        if (awardAdditional) {
            player.triggerRecipeCrafted(match.additional(), inputs);
            if (!match.additional().value().isSpecial()) {
                player.awardRecipes(List.of(match.additional()));
            }
        }
    }

    @Unique
    private void mismatchedhelmets$installMatch(HelmetSmithing.Result match) {
        var menu = (SmithingMenu) (Object) this;
        var result = (ResultContainer) menu.getSlot(SmithingMenu.RESULT_SLOT).container;
        result.setRecipeUsed(match.primary());
        result.setItem(0, match.output());
        mismatchedhelmets$match = new HelmetSmithing.Result(match.output().copy(), match.primary(), match.additional());
        mismatchedhelmets$inputs = List.of(menu.getSlot(0).getItem().copy(), menu.getSlot(1).getItem().copy(), menu.getSlot(2).getItem().copy());
    }

    @Unique
    private boolean mismatchedhelmets$sameInputs(List<ItemStack> inputs) {
        if (mismatchedhelmets$inputs == null || inputs.size() != mismatchedhelmets$inputs.size()) {
            return false;
        }
        for (int index = 0; index < inputs.size(); index++) {
            if (!ItemStack.matches(inputs.get(index), mismatchedhelmets$inputs.get(index))) {
                return false;
            }
        }
        return true;
    }

    @Unique
    private void mismatchedhelmets$clearResult() {
        var menu = (SmithingMenu) (Object) this;
        var result = (ResultContainer) menu.getSlot(SmithingMenu.RESULT_SLOT).container;
        result.setRecipeUsed(null);
        result.setItem(0, ItemStack.EMPTY);
    }
}
