package net.easecation.clientsettings.mixin.render;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.easecation.clientsettings.combat.ServerSwordDefense;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// 仅修改原版第一人称渲染分支读到的值，不启动客户端使用动作，也不发送使用或释放包。
@Mixin(ItemInHandRenderer.class)
abstract class SwordDefenseRendererMixin {
    @ModifyExpressionValue(method = "renderArmWithItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/AbstractClientPlayer;isUsingItem()Z"))
    private boolean ecclientsettings$renderUsing(boolean actual, @Local(argsOnly = true) AbstractClientPlayer player,
            @Local(argsOnly = true) InteractionHand hand, @Local(argsOnly = true) ItemStack stack) {
        return actual || ServerSwordDefense.shouldRender(player, hand, stack);
    }

    @ModifyExpressionValue(method = "renderArmWithItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/AbstractClientPlayer;getUseItemRemainingTicks()I"))
    private int ecclientsettings$renderDuration(int ticks, @Local(argsOnly = true) AbstractClientPlayer player,
            @Local(argsOnly = true) InteractionHand hand, @Local(argsOnly = true) ItemStack stack) {
        return ticks <= 0 && ServerSwordDefense.shouldRender(player, hand, stack) ? 1 : ticks;
    }

    @ModifyExpressionValue(method = "renderArmWithItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/AbstractClientPlayer;getUsedItemHand()Lnet/minecraft/world/InteractionHand;"))
    private InteractionHand ecclientsettings$renderHand(InteractionHand actual, @Local(argsOnly = true) AbstractClientPlayer player,
            @Local(argsOnly = true) InteractionHand hand, @Local(argsOnly = true) ItemStack stack) {
        return ServerSwordDefense.shouldRender(player, hand, stack) ? hand : actual;
    }

    @ModifyExpressionValue(method = "renderArmWithItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;getUseAnimation()Lnet/minecraft/world/item/ItemUseAnimation;"))
    private ItemUseAnimation ecclientsettings$renderDefense(ItemUseAnimation actual,
            @Local(argsOnly = true) AbstractClientPlayer player, @Local(argsOnly = true) InteractionHand hand,
            @Local(argsOnly = true) ItemStack stack) {
        return ServerSwordDefense.shouldRender(player, hand, stack) ? ItemUseAnimation.BLOCK : actual;
    }
}
