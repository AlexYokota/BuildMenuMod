package BuildMenu.modclass.packet;

import BuildMenu.modclass.blueprint.BuildMenuBlueprintStore;
import BuildMenu.modclass.util.BuildMenuRequestDedupUtil;
import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.client.Client;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;

public class PacketBuildMenuBlueprintPreviewUpload extends Packet {

    public final long requestID;
    public final int blueprintID;
    public final String previewImage;

    public PacketBuildMenuBlueprintPreviewUpload(byte[] data) {
        super(data);
        PacketReader reader = new PacketReader(this);
        this.requestID = reader.getNextLong();
        this.blueprintID = reader.getNextInt();
        this.previewImage = reader.getNextStringLong();
    }

    public PacketBuildMenuBlueprintPreviewUpload(long requestID, int blueprintID, String previewImage) {
        this.requestID = requestID;
        this.blueprintID = blueprintID;
        this.previewImage = previewImage == null ? "" : previewImage;
        PacketWriter writer = new PacketWriter(this);
        writer.putNextLong(requestID);
        writer.putNextInt(blueprintID);
        writer.putNextStringLong(this.previewImage);
    }

    @Override
    public void processServer(NetworkPacket packet, Server server, ServerClient client) {
        if (!BuildMenuRequestDedupUtil.isProcessed(client, this.requestID)) {
            BuildMenuBlueprintStore.updatePreviewImage(client.playerMob, this.blueprintID, this.previewImage);
            BuildMenuRequestDedupUtil.markProcessed(client, this.requestID, 0L);
        }
        client.sendPacket(new PacketBuildMenuRequestAck(this.requestID));
    }

    @Override
    public void processClient(NetworkPacket packet, Client client) {
    }
}