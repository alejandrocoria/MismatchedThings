package games.alejandrocoria.mismatchedhelmets.client.compatibility.oritech;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Native Gecko only reads these part transforms; it must never animate a borrowed rig later. */
final class ExoPose extends HumanoidModel<HumanoidRenderState> {
    private static final List<String> PARTS = List.of("head", "body", "left_arm", "right_arm", "left_leg", "right_leg");

    private ExoPose(HumanoidModel<?> source) {
        super(emptyRoot());
        copyTransform(source.root(), root());
        for (String name : PARTS) {
            copyTransform(source.root().getChild(name), root().getChild(name));
        }
        copyTransform(source.hat, hat);
    }

    @Override
    public void setupAnim(HumanoidRenderState state) {
        // Oritech calls setupAnim during deferred bone adjustment. The native pose is already frozen.
    }

    @SuppressWarnings("unchecked")
    static ExoPose freeze(HumanoidModel<?> rig, HumanoidRenderState state) {
        var parts = rig.root().getAllParts();
        var before = parts.stream().map(ModelPart::storePose).toList();
        try {
            ((HumanoidModel<HumanoidRenderState>) rig).setupAnim(state);
            return new ExoPose(rig);
        } finally {
            for (int index = 0; index < parts.size(); index++) {
                parts.get(index).loadPose(before.get(index));
            }
        }
    }

    private static void copyTransform(ModelPart source, ModelPart destination) {
        PartPose pose = source.storePose();
        destination.loadPose(pose);
    }

    private static ModelPart emptyRoot() {
        var children = new LinkedHashMap<String, ModelPart>();
        PARTS.forEach(name -> children.put(name, new ModelPart(List.of(), Map.of())));
        children.put("head", new ModelPart(List.of(), Map.of("hat", new ModelPart(List.of(), Map.of()))));
        return new ModelPart(List.of(), children);
    }
}
