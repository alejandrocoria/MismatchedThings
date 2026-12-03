package games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings;

import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;
import org.spongepowered.asm.mixin.transformer.ext.Extensions;
import org.spongepowered.asm.mixin.transformer.ext.IExtension;
import org.spongepowered.asm.mixin.transformer.ext.ITargetClassContext;
import org.spongepowered.asm.service.MixinService;

import java.util.List;
import java.util.Set;

public final class JustDireCooldownHudMixinPlugin implements IMixinConfigPlugin, IExtension {
    private boolean available;

    @Override
    public void onLoad(String mixinPackage) {
        try {
            var overlay = MixinService.getService().getBytecodeProvider().getClassNode(JustDireCooldownHudShape.HUD.replace('/', '.'));
            var transformer = MixinEnvironment.getCurrentEnvironment().getActiveTransformer();
            if (JustDireCooldownHudShape.entry(overlay) && transformer instanceof IMixinTransformer mixin
                    && mixin.getExtensions() instanceof Extensions extensions) {
                extensions.add(this);
                available = true;
            } else {
                HelmetsContent.LOG.warn("Just Dire Things cooldown overlay shape is unsupported; mixed helmet HUD disabled");
            }
        } catch (ClassNotFoundException absent) {
            // The optional native client overlay is absent.
        } catch (Exception | LinkageError failure) {
            HelmetsContent.LOG.warn("Could not inspect the Just Dire Things cooldown overlay; mixed helmet HUD disabled", failure);
        }
    }

    @Override
    public boolean shouldApplyMixin(String target, String mixin) {
        return available;
    }

    @Override
    public void export(MixinEnvironment environment, String name, boolean force, ClassNode node) {
        if (node.name.equals(JustDireCooldownHudShape.HUD) && !JustDireCooldownHudShape.publish(node)) {
            HelmetsContent.LOG.warn("Just Dire Things transformed cooldown overlay is unsupported; mixed helmet HUD disabled");
        }
    }

    @Override public boolean checkActive(MixinEnvironment environment) { return true; }

    @Override public void preApply(ITargetClassContext context) {}

    @Override public void postApply(ITargetClassContext context) {}

    @Override public String getRefMapperConfig() { return null; }

    @Override public void acceptTargets(Set<String> mine, Set<String> others) {}

    @Override public List<String> getMixins() { return null; }

    @Override public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}

    @Override public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
