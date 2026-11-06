package com.java.beipuo.gtladdfix.mixin;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.mixin.transformer.Config;

public final class CompatibilityPlugin implements IMixinConfigPlugin {
    private static final String ADDITIONS_MIXIN =
            "com.gtladd.gtladditions.mixin.gtceu.common.item.DataItemBehaviorMixin";
    private static final String CORE_MIXIN =
            "org.gtlcore.gtlcore.mixin.gtm.item.DataItemBehaviorMixin";

    private static void migrateConfigReferences(ClassNode targetClass) {
        String holder = "org/gtlcore/gtlcore/config/ConfigHolder";
        String content = holder + "$ContentOptions";
        Map<String, String> fields = Map.of(
                "enableSkyBlokeMode", "Z",
                "oreMultiplier", "I",
                "durationMultiplier", "D");
        for (MethodNode method : targetClass.methods) {
            for (AbstractInsnNode instruction : method.instructions.toArray()) {
                if (!(instruction instanceof FieldInsnNode field)
                        || field.getOpcode() != Opcodes.GETFIELD
                        || !holder.equals(field.owner)
                        || !field.desc.equals(fields.get(field.name))) continue;
                method.instructions.insertBefore(field,
                        new FieldInsnNode(Opcodes.GETFIELD, holder, "content", "L" + content + ";"));
                field.owner = content;
            }
        }
    }

    private static IMixinInfo findMixin(Map<?, ?> configs, String className) throws ReflectiveOperationException {
        for (Object handle : configs.values()) {
            Object config = ((Config) handle).getConfig();
            Field mixinsField = config.getClass().getDeclaredField("mixins");
            mixinsField.setAccessible(true);
            for (Object value : (List<?>) mixinsField.get(config)) {
                IMixinInfo info = (IMixinInfo) value;
                if (className.equals(info.getClassName())) return info;
            }
        }
        return null;
    }

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (mixinClassName.endsWith(".ConfigReferencesMixin")) {
            migrateConfigReferences(targetClass);
            return;
        }
        try {
            Field configsField = Config.class.getDeclaredField("allConfigs");
            configsField.setAccessible(true);
            Map<?, ?> configs = (Map<?, ?>) configsField.get(null);
            IMixinInfo additions = findMixin(configs, ADDITIONS_MIXIN);
            IMixinInfo core = findMixin(configs, CORE_MIXIN);
            if (additions == null || core == null || additions.getPriority() != 1000 || core.getPriority() != 1000) {
                return;
            }
            Field priority = additions.getClass().getDeclaredField("priority");
            priority.setAccessible(true);
            priority.setInt(additions, 999);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Cannot coordinate GTLAdditions and GTLCore data item mixins", exception);
        }
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
