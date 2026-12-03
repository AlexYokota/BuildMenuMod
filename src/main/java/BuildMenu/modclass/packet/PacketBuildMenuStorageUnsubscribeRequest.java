package BuildMenu.modclass.packet;

import BuildMenu.modclass.sync.BuildMenuStorageSyncManager;
import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.client.Client;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;

public class PacketBuildMenuStorageUnsubscribeRequest extends Packet {

    public PacketBuildMenuStorageUnsubscribeRequest(byte[] data) {
        super(data);
    }

    public PacketBuildMenuStorageUnsubscribeRequest() {
    }

    @Override
    public void processServer(NetworkPacket packet, Server server, ServerClient client) {
        BuildMenuStorageSyncManager.unsubscribe(client);
    }

    @Override
    public void processClient(NetworkPacket packet, Client client) {
    }
}