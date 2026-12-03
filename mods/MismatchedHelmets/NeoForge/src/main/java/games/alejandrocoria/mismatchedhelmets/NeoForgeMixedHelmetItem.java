package games.alejandrocoria.mismatchedhelmets;

import games.alejandrocoria.mismatchedhelmets.compatibility.allthemodium.AllTheModiumHelmets;
import games.alejandrocoria.mismatchedhelmets.compatibility.aquaculture.AquacultureHelmets;
import games.alejandrocoria.mismatchedhelmets.compatibility.iceandfire.IceAndFireTideCompatibility;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireHelmetPassives;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetItem;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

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
        IceAndFireTideCompatibility.activate(stack, level, entity, slot);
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
