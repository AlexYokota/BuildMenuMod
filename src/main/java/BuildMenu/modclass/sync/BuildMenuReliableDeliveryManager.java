package BuildMenu.modclass.sync;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import BuildMenu.modclass.blueprint.BuildMenuBlueprint;
import BuildMenu.modclass.packet.PacketBuildMenuBlueprintPreviewResponse;
import BuildMenu.modclass.packet.PacketBuildMenuBlueprintSync;
import BuildMenu.modclass.packet.PacketBuildMenuMoveDragPickupResponse;
import BuildMenu.modclass.packet.PacketBuildMenuRecipeUnlockSync;
import necesse.engine.network.Packet;
import necesse.engine.network.server.ServerClient;

public class BuildMenuReliableDeliveryManager {

    private static final long RESEND_INTERVAL_MS = 1200L;
    private static final int MAX_ATTEMPTS = 5;
    private static final String SLOT_BLUEPRINT_SYNC = "blueprintSync";
    private static final String SLOT_MOVE_PICKUP = "movePickup";
    private static final String SLOT_PREVIEW_PREFIX = "preview:";
    private static final String SLOT_RECIPE_UNLOCK_SYNC = "recipeUnlockSync";

    private static final AtomicLong deliveryIDCounter = new AtomicLong();

    private static final Map<ServerClient, Map<String, PendingDelivery>> pending = new HashMap<>();

    private static class PendingDelivery {
        final long deliveryID;
        final Packet packet;
        final String failureMessage;
        long lastSentTime;
        int attempts;

        PendingDelivery(long deliveryID, Packet packet, String failureMessage, long lastSentTime) {
            this.deliveryID = deliveryID;
            this.packet = packet;
            this.failureMessage = failureMessage;
            this.lastSentTime = lastSentTime;
            this.attempts = 1;
        }
    }

    public static void sendBlueprintSync(ServerClient client, List<BuildMenuBlueprint> blueprints) {
        long deliveryID = deliveryIDCounter.incrementAndGet();
        Packet packet = new PacketBuildMenuBlueprintSync(deliveryID, blueprints);
        BuildMenuReliableDeliveryManager.send(client, SLOT_BLUEPRINT_SYNC, deliveryID, packet,
                "[BuildMenu] Could not sync blueprint list to your client. Reopen the blueprint menu to retry.");
    }

    public static void sendMoveDragPickupResponse(ServerClient client, String script) {
        long deliveryID = deliveryIDCounter.incrementAndGet();
        Packet packet = new PacketBuildMenuMoveDragPickupResponse(deliveryID, script);
        BuildMenuReliableDeliveryManager.send(client, SLOT_MOVE_PICKUP, deliveryID, packet,
                "[BuildMenu] Could not deliver the picked-up selection to your client. Please try again.");
    }

    public static void sendBlueprintPreview(ServerClient client, int blueprintID, String previewImage) {
        long deliveryID = deliveryIDCounter.incrementAndGet();
        Packet packet = new PacketBuildMenuBlueprintPreviewResponse(deliveryID, blueprintID, previewImage);
        BuildMenuReliableDeliveryManager.send(client, SLOT_PREVIEW_PREFIX + blueprintID, deliveryID, packet,
                "[BuildMenu] Could not deliver a blueprint preview to your client.");
    }

    public static void sendRecipeUnlockSync(ServerClient client, HashSet<Integer> recipeHashes) {
        long deliveryID = deliveryIDCounter.incrementAndGet();
        Packet packet = new PacketBuildMenuRecipeUnlockSync(deliveryID, recipeHashes);
        BuildMenuReliableDeliveryManager.send(client, SLOT_RECIPE_UNLOCK_SYNC, deliveryID, packet,
                "[BuildMenu] Could not sync your unlocked recipes from the server. Try reopening the build menu.");
    }

    private static void send(ServerClient client, String slot, long deliveryID, Packet packet, String failureMessage) {
        Map<String, PendingDelivery> clientPending = pending.computeIfAbsent(client, c -> new HashMap<>());
        clientPending.put(slot, new PendingDelivery(deliveryID, packet, failureMessage, System.currentTimeMillis()));
        client.sendPacket(packet);
    }

    public static void onAck(ServerClient client, long deliveryID) {
        Map<String, PendingDelivery> clientPending = pending.get(client);
        if (clientPending == null) {
            return;
        }
        Iterator<Map.Entry<String, PendingDelivery>> iterator = clientPending.entrySet().iterator();
        while (iterator.hasNext()) {
            PendingDelivery delivery = iterator.next().getValue();
            if (delivery.deliveryID == deliveryID) {
                iterator.remove();
                break;
            }
        }
    }

    public static void tick() {
        if (pending.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        for (Map.Entry<ServerClient, Map<String, PendingDelivery>> clientEntry : pending.entrySet()) {
            ServerClient client = clientEntry.getKey();
            Iterator<Map.Entry<String, PendingDelivery>> iterator = clientEntry.getValue().entrySet().iterator();
            while (iterator.hasNext()) {
                PendingDelivery delivery = iterator.next().getValue();
                if (now - delivery.lastSentTime < RESEND_INTERVAL_MS) {
                    continue;
                }
                if (delivery.attempts >= MAX_ATTEMPTS) {
                    iterator.remove();
                    client.sendChatMessage(delivery.failureMessage);
                    continue;
                }
                delivery.lastSentTime = now;
                ++delivery.attempts;
                client.sendPacket(delivery.packet);
            }
        }
    }

    public static void clear(ServerClient client) {
        pending.remove(client);
    }
}