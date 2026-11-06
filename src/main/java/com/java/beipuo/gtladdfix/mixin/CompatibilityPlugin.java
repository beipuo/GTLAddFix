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
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.mixin.transformer.Config;

public final class CompatibilityPlugin implements IMixinConfigPlugin {
    private static final String ADDITIONS_MIXIN =
            "com.gtladd.gtladditions.mixin.gtceu.common.item.DataItemBehaviorMixin";
    private static final String CORE_MIXIN =
            "org.gtlcore.gtlcore.mixin.gtm.item.DataItemBehaviorMixin";

    private static void guardAdvancedHatchRecipes(ClassNode targetClass) {
        String builderOwner = "com/gregtechceu/gtceu/data/recipe/builder/GTRecipeBuilder";
        String wirelessOwner = "com/hepdd/gtmthings/data/WirelessMachines";
        for (MethodNode method : targetClass.methods) {
            if (targetClass.name.equals("com/xingmot/gtmadvancedhatch/integration/gtlcore/ExGTLRecipes")
                    && "registerLaserRecipe".equals(method.name)
                    && method.desc.equals("(Ljava/util/function/Consumer;IILjava/lang/String;"
                            + "Lcom/gregtechceu/gtceu/api/machine/MachineDefinition;"
                            + "Lcom/gregtechceu/gtceu/api/machine/MachineDefinition;I)V")) {
                InsnList guards = new InsnList();
                for (int slot : new int[]{4, 5}) {
                    LabelNode available = new LabelNode();
                    guards.add(new VarInsnNode(Opcodes.ALOAD, slot));
                    guards.add(new JumpInsnNode(Opcodes.IFNONNULL, available));
                    guards.add(new InsnNode(Opcodes.RETURN));
                    guards.add(available);
                }
                method.instructions.insert(guards);
            }
            if (!"initRecipes".equals(method.name)) continue;
            MethodInsnNode builder = null;
            java.util.List<FieldInsnNode> inputs = new java.util.ArrayList<>();
            for (AbstractInsnNode instruction : method.instructions.toArray()) {
                if (instruction instanceof MethodInsnNode call && "recipeBuilder".equals(call.name)
                        && call.desc.endsWith("L" + builderOwner + ";")) {
                    builder = call;
                    inputs.clear();
                } else if (builder != null && instruction instanceof FieldInsnNode field
                        && field.getOpcode() == Opcodes.GETSTATIC && wirelessOwner.equals(field.owner)
                        && field.desc.equals("[Lcom/gregtechceu/gtceu/api/machine/MachineDefinition;")) {
                    inputs.add(field);
                } else if (builder != null && instruction instanceof MethodInsnNode call
                        && builderOwner.equals(call.owner) && "save".equals(call.name)
                        && "(Ljava/util/function/Consumer;)V".equals(call.desc)) {
                    if (!inputs.isEmpty()) {
                        LabelNode end = new LabelNode();
                        method.instructions.insert(call, end);
                        InsnList guards = new InsnList();
                        for (FieldInsnNode input : inputs) {
                            AbstractInsnNode index = input.getNext();
                            while (index != null && index.getOpcode() < 0) index = index.getNext();
                            AbstractInsnNode load = index == null ? null : index.getNext();
                            while (load != null && load.getOpcode() < 0) load = load.getNext();
                            if (!(index instanceof VarInsnNode variable) || variable.getOpcode() != Opcodes.ILOAD
                                    || load == null || load.getOpcode() != Opcodes.AALOAD) {
                                throw new IllegalStateException("Unsupported AdvancedHatch wireless recipe: " + input.name);
                            }
                            LabelNode available = new LabelNode();
                            guards.add(new FieldInsnNode(Opcodes.GETSTATIC, input.owner, input.name, input.desc));
                            guards.add(new VarInsnNode(Opcodes.ILOAD, variable.var));
                            guards.add(new InsnNode(Opcodes.AALOAD));
                            guards.add(new JumpInsnNode(Opcodes.IFNONNULL, available));
                            guards.add(new InsnNode(Opcodes.POP));
                            guards.add(new JumpInsnNode(Opcodes.GOTO, end));
                            guards.add(available);
                        }
                        method.instructions.insert(builder, guards);
                        method.maxStack += 2;
                    }
                    builder = null;
                    inputs.clear();
                }
            }
        }
    }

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
        if (mixinClassName.endsWith(".AdvancedHatchRecipesMixin")) {
            guardAdvancedHatchRecipes(targetClass);
            return;
        }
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
