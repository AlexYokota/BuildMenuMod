package BuildMenu.modclass.util;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongConsumer;
import BuildMenu.modclass.packet.PacketBuildMenuBlueprintPreviewUpload;
import necesse.level.maps.Level;

public class BuildMenuReliabilityClientUtil {

    private static final long RESEND_INTERVAL_MS = 1200L;
    private static final int MAX_ATTEMPTS = 5;

    private static final AtomicLong requestIDCounter = new AtomicLong(new Random().nextLong());

    private static final Map<Long, PendingRequest> pendingRequests = new HashMap<>();

    private static class PendingRequest {
        final Runnable resendAction;
        final LongConsumer onSuccess;
        final Runnable onGiveUp;
        long lastSentTime;
        int attempts;

        PendingRequest(Runnable resendAction, LongConsumer onSuccess, Runnable onGiveUp, long lastSentTime) {
            this.resendAction = resendAction;
            this.onSuccess = onSuccess;
            this.onGiveUp = onGiveUp;
            this.lastSentTime = lastSentTime;
            this.attempts = 1;
        }
    }

    public static long nextRequestID() {
        return requestIDCounter.incrementAndGet();
    }

    public static void trackRequest(long requestID, Runnable resendAction, Runnable onGiveUp) {
        BuildMenuReliabilityClientUtil.trackRequest(requestID, resendAction, extra -> {
        }, onGiveUp);
    }

    public static void trackRequest(long requestID, Runnable resendAction, LongConsumer onSuccess, Runnable onGiveUp) {
        pendingRequests.put(requestID, new PendingRequest(resendAction, onSuccess, onGiveUp, System.currentTimeMillis()));
    }

    public static void onRequestAck(long requestID) {
        BuildMenuReliabilityClientUtil.onRequestAck(requestID, 0L);
    }

    public static void onRequestAck(long requestID, long extraPayload) {
        PendingRequest pending = pendingRequests.remove(requestID);
        if (pending != null && pending.onSuccess != null) {
            pending.onSuccess.accept(extraPayload);
        }
    }

    public static void uploadPreview(Level level, int blueprintID, String previewImage) {
        long requestID = BuildMenuReliabilityClientUtil.nextRequestID();
        PacketBuildMenuBlueprintPreviewUpload uploadPacket =
                new PacketBuildMenuBlueprintPreviewUpload(requestID, blueprintID, previewImage);
        level.getClient().network.sendPacket(uploadPacket);
        BuildMenuReliabilityClientUtil.trackRequest(requestID,
                () -> level.getClient().network.sendPacket(uploadPacket),
                () -> level.getClient().chat.addMessage(
                        "[BuildMenu] Blueprint preview could not sync to the server; it will stay available on this device only."));
    }

    public static void tick() {
        if (pendingRequests.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<Long, PendingRequest>> iterator = pendingRequests.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Long, PendingRequest> entry = iterator.next();
            PendingRequest pending = entry.getValue();
            if (now - pending.lastSentTime < RESEND_INTERVAL_MS) {
                continue;
            }
            if (pending.attempts >= MAX_ATTEMPTS) {
                iterator.remove();
                if (pending.onGiveUp != null) {
                    pending.onGiveUp.run();
                }
                continue;
            }
            pending.lastSentTime = now;
            ++pending.attempts;
            pending.resendAction.run();
        }
    }

    public static void resetForNewSession() {
        pendingRequests.clear();
    }
}