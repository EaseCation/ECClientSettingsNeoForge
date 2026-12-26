package net.easecation.clientsettings.combat;

import net.easecation.neteasebridge.client.common.NeteaseModEvent;
import net.easecation.neteasebridge.client.common.NeteaseRpcCodec;
import net.easecation.neteasebridge.client.neoforge.NeteaseRpcDisconnectedEvent;
import net.easecation.neteasebridge.client.neoforge.NeteaseRpcModEventS2CEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.Map;

public final class ServerSwordDefense {
    // 服务端每秒重发一次快照。丢失结束包时按技能剩余时长复位，失联后恢复个人偏好。
    private static final long TIMEOUT_MS = 3000L;
    private static final long NANOS_PER_MS = 1_000_000L;
    private static LocalPlayer owner;
    private static ClientLevel level;
    private static long expires;
    private static long blockingUntil;
    private static int slot;

    private ServerSwordDefense() {
    }

    public static void receive(NeteaseRpcModEventS2CEvent event) {
        NeteaseModEvent message = event.getModEvent();
        if (!"ECJavaEditionClientMod".equals(message.namespace()) || !"ECRuneLegendSystem".equals(message.system())
                || !"SwordDefenseV1".equals(message.eventName())) {
            return;
        }
        if (!(NeteaseRpcCodec.toJavaObject(message.data()) instanceof Map<?, ?> data)
                || !(data.get("managed") instanceof Boolean managed)
                || !(data.get("slot") instanceof Long selected)
                || !(data.get("remainingMs") instanceof Long remaining)) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (!managed || player == null || !player.isAlive() || selected < 0 || selected > 8
                || remaining < 0) {
            clear();
            return;
        }
        owner = player;
        level = minecraft.level;
        slot = selected.intValue();
        long now = System.nanoTime();
        expires = now + TIMEOUT_MS * NANOS_PER_MS;
        blockingUntil = now + Math.min(remaining, TIMEOUT_MS) * NANOS_PER_MS;
    }

    public static void disconnect(NeteaseRpcDisconnectedEvent event) {
        clear();
    }

    private static void clear() {
        owner = null;
        level = null;
        blockingUntil = 0;
    }

    public static void tick(ClientTickEvent.Post event) {
        if (owner == null) {
            return;
        }
        if (!current()) {
            clear();
        } else if (!holdingSword()) {
            blockingUntil = System.nanoTime();
        }
    }

    private static boolean current() {
        if (owner == null) {
            return false;
        }
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player == owner && minecraft.level == level && owner.isAlive() && !owner.isSpectator()
                && System.nanoTime() - expires < 0;
    }

    private static boolean holdingSword() {
        return owner.getInventory().getSelectedSlot() == slot && SwordBlockingComponents.isSupportedSword(owner.getMainHandItem());
    }

    public static boolean manages(ItemStack stack) {
        return current() && stack == owner.getMainHandItem();
    }

    public static boolean shouldRender(AbstractClientPlayer player, InteractionHand hand, ItemStack stack) {
        return hand == InteractionHand.MAIN_HAND && player == owner && current() && System.nanoTime() - blockingUntil < 0
                && holdingSword() && stack.is(owner.getMainHandItem().getItem())
                && (!owner.isUsingItem() || owner.getUsedItemHand() == InteractionHand.MAIN_HAND);
    }
}
