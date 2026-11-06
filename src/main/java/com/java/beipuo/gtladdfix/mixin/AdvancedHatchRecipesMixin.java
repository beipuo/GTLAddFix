package com.java.beipuo.gtladdfix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = {
        "com.xingmot.gtmadvancedhatch.common.data.recipe.AHRecipes",
        "com.xingmot.gtmadvancedhatch.integration.gtlcore.ExGTLRecipes"
}, remap = false)
public abstract class AdvancedHatchRecipesMixin {
}
