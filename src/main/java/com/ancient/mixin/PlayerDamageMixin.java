package com.ancient.mixin;
import com.ancient.PlayerData;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(PlayerEntity.class)
public class PlayerDamageMixin {
    @ModifyVariable(method = "applyDamage", at = @At("HEAD"), argsOnly = true)
    private float ancient$scale(float amount, DamageSource source) {
        if ((Object) this instanceof ServerPlayerEntity p) return amount * PlayerData.difficulty(p).damage;
        return amount;
    }
}
