package games.alejandrocoria.mismatchedhelmets.mixin.compatibility.oritech.render;

import games.alejandrocoria.mismatchedhelmets.client.compatibility.oritech.OritechHelmetEquipmentSource;
import games.alejandrocoria.mismatchedhelmets.client.compatibility.oritech.OritechRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(HumanoidRenderState.class)
abstract class ExoRenderStateMixin implements OritechRenderState {
    @Unique
    private OritechHelmetEquipmentSource.Frame mismatchedhelmets$frame;

    @Override
    public OritechHelmetEquipmentSource.Frame mismatchedhelmets$exoFrame() {
        return mismatchedhelmets$frame;
    }

    @Override
    public void mismatchedhelmets$exoFrame(OritechHelmetEquipmentSource.Frame frame) {
        mismatchedhelmets$frame = frame;
    }
}
