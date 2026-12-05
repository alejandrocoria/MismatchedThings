package games.alejandrocoria.mismatchedhelmets;

import games.alejandrocoria.mismatchedhelmets.client.compatibility.justdirethings.JustDireTooltipClient;
import games.alejandrocoria.mismatchedhelmets.compatibility.allthemodium.AllTheModiumHelmets;
import games.alejandrocoria.mismatchedhelmets.compatibility.aquaculture.AquacultureHelmets;
import games.alejandrocoria.mismatchedhelmets.compatibility.iceandfire.IceAndFireTideCompatibility;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireHelmetAction;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireHelmetPassives;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireLavaRepair;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireStupefy;
import games.alejandrocoria.mismatchedhelmets.compatibility.rootsclassic.RootsTickCompatibility;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetItem;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;

import java.util.function.Consumer;

public final class NeoForgeMixedHelmetItem extends MixedHelmetItem {
    public NeoForgeMixedHelmetItem(Properties properties) {
        super(properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, EquipmentSlot slot) {
        super.inventoryTick(stack, level, entity, slot);
        AllTheModiumHelmets.tick(stack, level, entity, slot);
        AquacultureHelmets.tick(stack, entity, slot);
        JustDireHelmetPassives.tick(stack, level, entity, slot);
        JustDireStupefy.tick(stack, entity, slot);
        JustDireHelmetAction.tick(stack, entity, slot);
        IceAndFireTideCompatibility.activate(stack, level, entity, slot);
        RootsTickCompatibility.tick(stack, level, entity, slot);
    }

    @Override
    public boolean canBeHurtBy(ItemStack stack, DamageSource source) {
        return !(source.is(DamageTypeTags.IS_FIRE) && JustDireLavaRepair.eligible(stack)) && super.canBeHurtBy(stack, source);
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        JustDireLavaRepair.tick(stack, entity);
        return false;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            JustDireTooltipClient.appendRootState(stack, display, tooltip);
        }
    }

    @Override
    public boolean makesPiglinsNeutral(ItemStack stack, LivingEntity wearer) {
        return super.makesPiglinsNeutral(stack, wearer) || AllTheModiumHelmets.eligible(stack);
    }

    @Override
    public boolean canGrindstoneRepairWith(ItemStack stack, ItemStack donor) {
        return super.canGrindstoneRepairWith(stack, donor)
                && stack.isCombineRepairable() && donor.isCombineRepairable();
    }

    @Override
    public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
        var data = MixedHelmetStructure.validData(stack).orElse(null);
        return data != null && (data.left().source().supportsEnchantment(enchantment)
                || data.right().source().supportsEnchantment(enchantment));
    }
}
