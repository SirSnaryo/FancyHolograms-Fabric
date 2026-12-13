package xyz.sirsnaryo.fancyhologramsfabric.mixins;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.sirsnaryo.fancyhologramsfabric.HologramActions;

@Mixin(Interaction.class)
public abstract class InteractionMixin {
    @Inject(method = "interact", at = @At("TAIL"))
    private void fancyHolograms$onUse(Player player, InteractionHand hand, Vec3 hitPosition,
                                     CallbackInfoReturnable<InteractionResult> callback) {
        if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            HologramActions.handle((Interaction) (Object) this, serverPlayer, false);
        }
    }

    @Inject(method = "hurtServer", at = @At("TAIL"))
    private void fancyHolograms$onAttack(ServerLevel level, DamageSource source, float amount,
                                         CallbackInfoReturnable<Boolean> callback) {
        if (source.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
            HologramActions.handle((Interaction) (Object) this, player, true);
        }
    }
}
