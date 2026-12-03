package BuildMenu.modclass.packet;

import BuildMenu.modclass.blueprint.BuildMenuBlueprint;
import BuildMenu.modclass.blueprint.BuildMenuBlueprintStore;
import BuildMenu.modclass.sync.BuildMenuReliableDeliveryManager;
import BuildMenu.modclass.util.BuildMenuBlueprintItemUtil;
import BuildMenu.modclass.util.BuildMenuRequestDedupUtil;
import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.client.Client;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;

public class PacketBuildMenuBlueprintCreate extends Packet {

    public final long requestID;
    public final String script;
    public final String desiredName;
    public final boolean openAfterCreate;
    public final boolean consumeSourceItem;

    public PacketBuildMenuBlueprintCreate(byte[] data) {
        super(data);
        PacketReader reader = new PacketReader(this);
        this.requestID = reader.getNextLong();
        this.script = reader.getNextStringLong();
        this.desiredName = reader.getNextStringLong();
        this.openAfterCreate = reader.getNextBoolean();
        this.consumeSourceItem = reader.getNextBoolean();
    }

    public PacketBuildMenuBlueprintCreate(long requestID, String script) {
        this(requestID, script, "", true, false);
    }

    public PacketBuildMenuBlueprintCreate(long requestID, String script, String desiredName) {
        this(requestID, script, desiredName, true, false);
    }

    public PacketBuildMenuBlueprintCreate(long requestID, String script, String desiredName, boolean openAfterCreate) {
        this(requestID, script, desiredName, openAfterCreate, false);
    }

    public PacketBuildMenuBlueprintCreate(long requestID, String script, String desiredName, boolean openAfterCreate, boolean consumeSourceItem) {
        this.requestID = requestID;
        this.script = script;
        this.desiredName = desiredName == null ? "" : desiredName;
        this.openAfterCreate = openAfterCreate;
        this.consumeSourceItem = consumeSourceItem;
        PacketWriter writer = new PacketWriter(this);
        writer.putNextLong(requestID);
        writer.putNextStringLong(script);
        writer.putNextStringLong(this.desiredName);
        writer.putNextBoolean(openAfterCreate);
        writer.putNextBoolean(consumeSourceItem);
    }

    @Override
    public void processServer(NetworkPacket packet, Server server, ServerClient client) {
        int createdID;
        if (BuildMenuRequestDedupUtil.isProcessed(client, this.requestID)) {
            createdID = (int) BuildMenuRequestDedupUtil.getResult(client, this.requestID);
        } else {
            createdID = this.createBlueprint(client);
            BuildMenuRequestDedupUtil.markProcessed(client, this.requestID, createdID);
        }
        client.sendPacket(new PacketBuildMenuBlueprintCreateAck(this.requestID, createdID));
    }

    private int createBlueprint(ServerClient client) {
        if (this.script == null || this.script.isEmpty()) {
            return -1;
        }
        BuildMenuBlueprint created = this.desiredName.isEmpty()
                ? BuildMenuBlueprintStore.create(client.playerMob, this.script, "")
                : BuildMenuBlueprintStore.createWithName(client.playerMob, this.desiredName, this.script, "");
        BuildMenuReliableDeliveryManager.sendBlueprintSync(client, BuildMenuBlueprintStore.getBlueprints(client.playerMob));
        if (this.openAfterCreate) {
            client.sendPacket(new PacketBuildMenuBlueprintOpen(created.id));
        }
        if (this.consumeSourceItem) {
            BuildMenuBlueprintItemUtil.consumeMatchingItem(client.playerMob, this.script);
        }
        return created.id;
    }

    @Override
    public void processClient(NetworkPacket packet, Client client) {
    }
}