package com.warwa.hordehoard.fabric.mixin;

import com.warwa.hordehoard.procedures.HordeStopMultiplyingProcedure;
import com.warwa.hordehoard.procedures.HordeTickProcedure;
import com.warwa.hordehoard.procedures.IntelligentDashAwayProcedure;
import com.warwa.hordehoard.procedures.IntelligentTickProcedure;
import com.warwa.hordehoard.procedures.IronGolemAttackedProcedure;
import com.warwa.hordehoard.procedures.IronGolemHealCooldownProcedure;
import com.warwa.hordehoard.procedures.IronGolemSwooshProcedure;
import com.warwa.hordehoard.procedures.IronGolemTickProcedure;
import com.warwa.hordehoard.procedures.LeapTickProcedure;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Bridges LivingEntity#tick and #hurtServer to the common procedures, replacing the
 * Forge LivingEvent.LivingTickEvent / LivingAttackEvent the source mod subscribed to.
 *
 * If hurtServer's signature/name differs in your 26.1.2 deobfuscated source, adjust the
 * @Inject method= target and the second parameter list. Likely candidates:
 *   - hurtServer(net.minecraft.server.level.ServerLevel, DamageSource, float)Z
 *   - hurt(DamageSource, float)Z   (older)
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    @Inject(method = "tick", at = @At("HEAD"))
    private void horde_hoard$onTick(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level().isClientSide()) return;
        double x = self.getX();
        double y = self.getY();
        double z = self.getZ();
        HordeTickProcedure.execute(self.level(), x, y, z, self);
        IntelligentTickProcedure.execute(self.level(), x, y, z, self);
        IronGolemTickProcedure.execute(self.level(), x, y, z, self);
        LeapTickProcedure.execute(self.level(), x, y, z, self);
    }

    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void horde_hoard$onHurtServer(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        Entity src = source.getEntity();
        Entity directSrc = source.getDirectEntity();
        double x = self.getX();
        double y = self.getY();
        double z = self.getZ();

        // Non-cancelling listeners
        HordeStopMultiplyingProcedure.execute(self);
        IronGolemHealCooldownProcedure.execute(self);
        if (src != null) {
            IronGolemSwooshProcedure.execute(self.level(), src);
        }

        // Cancelling listeners — short-circuit on the first true
        boolean cancel = false;
        if (src != null && IntelligentDashAwayProcedure.execute(self.level(), x, y, z, self, src)) {
            cancel = true;
        }
        if (directSrc != null && IronGolemAttackedProcedure.execute(self, directSrc)) {
            cancel = true;
        }
        if (cancel) {
            cir.setReturnValue(false); // hurtServer returns true when damage was applied; false = cancelled
        }
    }
}
