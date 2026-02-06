package com.trast.adaptivemobs.mixin;

import com.trast.adaptivemobs.AdaptiveMobs;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MobEntity.class)
public abstract class MobEntityMixin {

    @Shadow
    public abstract LivingEntity getTarget();

    @Inject(method = "tick", at = @At("HEAD"))
    private void onTick(CallbackInfo ci) {
        MobEntity self = (MobEntity) (Object) this;

        if (self.getWorld().isClient()) return;
        if (!self.isAlive()) return;

        LivingEntity target = this.getTarget();
        if (target instanceof ServerPlayerEntity player) {
            if (self.age % 40 == 0) {
                AdaptiveMobs.getAdaptationManager().tryAdapt(self, player);
            }
        }
    }

    @Inject(method = "setTarget", at = @At("HEAD"))
    private void onSetTarget(LivingEntity target, CallbackInfo ci) {
        MobEntity self = (MobEntity) (Object) this;

        if (self.getWorld().isClient()) return;

        if (target instanceof ServerPlayerEntity player) {
            AdaptiveMobs.getAdaptationManager().tryAdapt(self, player);
        }
    }
}
