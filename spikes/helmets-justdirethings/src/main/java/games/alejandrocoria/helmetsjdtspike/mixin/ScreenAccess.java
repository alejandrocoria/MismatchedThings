package games.alejandrocoria.helmetsjdtspike.mixin;

import com.direwolf20.justdirethings.client.screens.ToolSettingScreen;
import com.direwolf20.justdirethings.common.items.interfaces.Ability;
import net.minecraft.client.gui.components.Button;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(value = ToolSettingScreen.class, remap = false)
public interface ScreenAccess {
    @Accessor("tool")
    ItemStack helmetsSpike$tool();

    @Accessor("toolSlot")
    int helmetsSpike$slot();

    @Accessor("buttonToAbilityMap")
    Map<Button, Ability> helmetsSpike$buttons();

    @Accessor("sliders")
    Map<Button, ?> helmetsSpike$sliders();
}
