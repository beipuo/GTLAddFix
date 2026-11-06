package com.java.beipuo.gtladdfix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = {
        "com.gtladd.gtladditions.common.modify.RecipesModify",
        "com.gtladd.gtladditions.common.modify.SkyTearsAndGregHeart",
        "com.gtladd.gtladditions.utils.ThreadMultiplierStrategy",
        "com.gtladd.gtladditions.data.recipes.NewMultiBlockMachineController",
        "com.gtladd.gtladditions.common.machine.multiblock.MultiBlockMachine",
        "com.gtladd.gtladditions.data.recipes.Misc",
        "com.gtladd.gtladditions.data.recipes.IntegratedOreProcessor"
}, remap = false)
public abstract class ConfigReferencesMixin {
}
