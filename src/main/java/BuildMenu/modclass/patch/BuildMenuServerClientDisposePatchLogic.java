package BuildMenu.modclass.patch;

import BuildMenu.modclass.sync.BuildMenuReliableDeliveryManager;
import BuildMenu.modclass.util.BuildMenuRequestDedupUtil;
import necesse.engine.network.server.ServerClient;

public class BuildMenuServerClientDisposePatchLogic {

    public static void apply(ServerClient client) {
        BuildMenuRequestDedupUtil.clear(client);
        BuildMenuReliableDeliveryManager.clear(client);
    }
}