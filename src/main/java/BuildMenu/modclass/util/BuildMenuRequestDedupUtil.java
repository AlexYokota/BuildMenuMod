package BuildMenu.modclass.util;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import necesse.engine.network.server.ServerClient;

public class BuildMenuRequestDedupUtil {

    private static final int MAX_TRACKED_PER_CLIENT = 64;

    private static final Map<ServerClient, LinkedHashMap<Long, Long>> processedRequests = new HashMap<>();

    public static boolean isProcessed(ServerClient client, long requestID) {
        LinkedHashMap<Long, Long> seen = processedRequests.get(client);
        return seen != null && seen.containsKey(requestID);
    }

    public static long getResult(ServerClient client, long requestID) {
        LinkedHashMap<Long, Long> seen = processedRequests.get(client);
        if (seen == null) {
            return 0L;
        }
        Long result = seen.get(requestID);
        return result == null ? 0L : result;
    }

    public static void markProcessed(ServerClient client, long requestID, long result) {
        LinkedHashMap<Long, Long> seen = processedRequests.computeIfAbsent(client, c -> new LinkedHashMap<Long, Long>(16, 0.75f, false) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<Long, Long> eldest) {
                return this.size() > MAX_TRACKED_PER_CLIENT;
            }
        });
        seen.put(requestID, result);
    }

    public static void clear(ServerClient client) {
        processedRequests.remove(client);
    }
}