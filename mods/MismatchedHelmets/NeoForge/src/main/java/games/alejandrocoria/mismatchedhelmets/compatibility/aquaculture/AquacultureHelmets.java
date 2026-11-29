package games.alejandrocoria.mismatchedhelmets.compatibility.aquaculture;

import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class AquacultureHelmets {
    private static final ResourceKey<Item> NEPTUNIUM_HELMET = ResourceKey.create(Registries.ITEM,
            Identifier.parse("aquaculture:neptunium_helmet"));

    private AquacultureHelmets() {
    }

    public static boolean isNeptuniumHelmet(ItemStack source) {
        return source.is(NEPTUNIUM_HELMET);
    }

    public static void tick(ItemStack root, Entity entity, EquipmentSlot slot) {
        if (slot != EquipmentSlot.HEAD || !(entity instanceof ServerPlayer wearer)
                || wearer.getItemBySlot(slot) != root || !wearer.isEyeInFluid(FluidTags.WATER)) {
            return;
        }

        var data = MixedHelmetStructure.validData(root).orElse(null);
        if (data != null && (isNeptuniumHelmet(data.left().source()) || isNeptuniumHelmet(data.right().source()))) {
            // Aquaculture 2.9.4 refreshes this effect while submerged. Its full tick also manages other armor slots.
            wearer.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20, 0, false, false, false));
        }
    }
}
