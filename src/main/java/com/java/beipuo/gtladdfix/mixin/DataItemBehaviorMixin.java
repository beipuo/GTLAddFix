package com.java.beipuo.gtladdfix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = "com.gregtechceu.gtceu.common.item.DataItemBehavior", priority = 900, remap = false)
public abstract class DataItemBehaviorMixin {
}
