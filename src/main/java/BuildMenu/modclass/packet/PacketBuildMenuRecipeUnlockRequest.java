package BuildMenu.modclass.packet;

import BuildMenu.modclass.sync.BuildMenuReliableDeliveryManager;
import BuildMenu.modclass.util.BuildMenuRecipeUnlockStore;
import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.client.Client;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;

public class PacketBuildMenuRecipeUnlockRequest extends Packet {

    public PacketBuildMenuRecipeUnlockRequest(byte[] data) {
        super(data);
    }

    public PacketBuildMenuRecipeUnlockRequest() {
        new PacketWriter(this);
    }

    @Override
    public void processServer(NetworkPacket packet, Server server, ServerClient client) {
        java.util.HashSet<Integer> unlocks = BuildMenuRecipeUnlockStore.getUnlocks(client.playerMob);
        BuildMenuReliableDeliveryManager.sendRecipeUnlockSync(client, unlocks);
    }

    @Override
    public void processClient(NetworkPacket packet, Client client) {
    }
}