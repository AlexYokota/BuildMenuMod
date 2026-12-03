package BuildMenu.modclass.packet;

import BuildMenu.modclass.util.BuildMenuReliabilityClientUtil;
import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.client.Client;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;

public class PacketBuildMenuRequestAck extends Packet {

    public final long requestID;

    public PacketBuildMenuRequestAck(byte[] data) {
        super(data);
        PacketReader reader = new PacketReader(this);
        this.requestID = reader.getNextLong();
    }

    public PacketBuildMenuRequestAck(long requestID) {
        this.requestID = requestID;
        PacketWriter writer = new PacketWriter(this);
        writer.putNextLong(requestID);
    }

    @Override
    public void processServer(NetworkPacket packet, Server server, ServerClient client) {
    }

    @Override
    public void processClient(NetworkPacket packet, Client client) {
        BuildMenuReliabilityClientUtil.onRequestAck(this.requestID);
    }
}