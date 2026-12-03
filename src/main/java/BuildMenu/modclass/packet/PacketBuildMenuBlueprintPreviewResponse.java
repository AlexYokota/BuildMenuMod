package BuildMenu.modclass.packet;

import BuildMenu.modclass.blueprint.BuildMenuBlueprint;
import BuildMenu.modclass.ui.BuildMenuBlueprintForm;
import BuildMenu.modclass.util.BuildMenuBlueprintClientCache;
import BuildMenu.modclass.util.BuildMenuBlueprintPreviewCacheUtil;
import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.client.Client;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;

public class PacketBuildMenuBlueprintPreviewResponse extends Packet {

    public final long deliveryID;
    public final int blueprintID;
    public final String previewImage;

    public PacketBuildMenuBlueprintPreviewResponse(byte[] data) {
        super(data);
        PacketReader reader = new PacketReader(this);
        this.deliveryID = reader.getNextLong();
        this.blueprintID = reader.getNextInt();
        this.previewImage = reader.getNextStringLong();
    }

    public PacketBuildMenuBlueprintPreviewResponse(long deliveryID, int blueprintID, String previewImage) {
        this.deliveryID = deliveryID;
        this.blueprintID = blueprintID;
        this.previewImage = previewImage == null ? "" : previewImage;
        PacketWriter writer = new PacketWriter(this);
        writer.putNextLong(deliveryID);
        writer.putNextInt(blueprintID);
        writer.putNextStringLong(this.previewImage);
    }

    @Override
    public void processServer(NetworkPacket packet, Server server, ServerClient client) {
    }

    @Override
    public void processClient(NetworkPacket packet, Client client) {
        BuildMenuBlueprint blueprint = BuildMenuBlueprintClientCache.getBlueprint(this.blueprintID);
        if (blueprint != null && this.previewImage != null && !this.previewImage.isEmpty()) {
            blueprint.previewImage = this.previewImage;
            if (blueprint.script != null && !blueprint.script.isEmpty()) {
                BuildMenuBlueprintPreviewCacheUtil.put(
                        BuildMenuBlueprintPreviewCacheUtil.hashScript(blueprint.script), this.previewImage);
            }
        }
        BuildMenuBlueprintForm.onPreviewFetched(this.blueprintID);
        client.network.sendPacket(new PacketBuildMenuDeliveryAck(this.deliveryID));
    }
}