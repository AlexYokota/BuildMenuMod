package BuildMenu.modclass.packet;

import java.util.ArrayList;
import java.util.List;
import BuildMenu.modclass.blueprint.BuildMenuBlueprint;
import BuildMenu.modclass.util.BuildMenuBlueprintClientCache;
import BuildMenu.modclass.ui.BuildMenuBlueprintForm;
import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.client.Client;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;

public class PacketBuildMenuBlueprintSync extends Packet {

    public final long deliveryID;
    public final List<BuildMenuBlueprint> blueprints;

    public PacketBuildMenuBlueprintSync(byte[] data) {
        super(data);
        PacketReader reader = new PacketReader(this);
        this.deliveryID = reader.getNextLong();
        int count = reader.getNextShortUnsigned();
        this.blueprints = new ArrayList<>();
        for (int i = 0; i < count; ++i) {
            int id = reader.getNextInt();
            String name = reader.getNextStringLong();
            String script = reader.getNextStringLong();
            boolean hasPreview = reader.getNextBoolean();
            this.blueprints.add(new BuildMenuBlueprint(id, name, script, "", hasPreview));
        }
    }

    public PacketBuildMenuBlueprintSync(long deliveryID, List<BuildMenuBlueprint> blueprints) {
        this.deliveryID = deliveryID;
        this.blueprints = blueprints;
        PacketWriter writer = new PacketWriter(this);
        writer.putNextLong(deliveryID);
        writer.putNextShortUnsigned(blueprints.size());
        for (BuildMenuBlueprint blueprint : blueprints) {
            writer.putNextInt(blueprint.id);
            writer.putNextStringLong(blueprint.name);
            writer.putNextStringLong(blueprint.script);
            writer.putNextBoolean(blueprint.previewImage != null && !blueprint.previewImage.isEmpty());
        }
    }

    @Override
    public void processServer(NetworkPacket packet, Server server, ServerClient client) {
    }

    @Override
    public void processClient(NetworkPacket packet, Client client) {
        BuildMenuBlueprintClientCache.setBlueprints(this.blueprints);
        BuildMenuBlueprintForm.onSync();
        client.network.sendPacket(new PacketBuildMenuDeliveryAck(this.deliveryID));
    }
}