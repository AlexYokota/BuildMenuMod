package BuildMenu.modclass.packet;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import BuildMenu.modclass.blueprint.BuildMenuBlueprintPreset;
import BuildMenu.modclass.sync.BuildMenuReliableDeliveryManager;
import BuildMenu.modclass.tool.BuildMenuToolUtil;
import BuildMenu.modclass.util.BuildMenuMoveStateUtil;
import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.client.Client;
import necesse.engine.network.packet.PacketRegionData;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;
import necesse.level.maps.Level;
import necesse.level.maps.regionSystem.Region;

public class PacketBuildMenuMoveDragPickupRequest extends Packet {

    private static final int MAX_DRAG_SIDE = 20;

    public final int levelIdentifierHashCode;
    public final int startTileX;
    public final int startTileY;
    public final int endTileX;
    public final int endTileY;

    public PacketBuildMenuMoveDragPickupRequest(byte[] data) {
        super(data);
        PacketReader reader = new PacketReader(this);
        this.levelIdentifierHashCode = reader.getNextInt();
        this.startTileX = reader.getNextInt();
        this.startTileY = reader.getNextInt();
        this.endTileX = reader.getNextInt();
        this.endTileY = reader.getNextInt();
    }

    public PacketBuildMenuMoveDragPickupRequest(Level level, int startTileX, int startTileY, int endTileX, int endTileY) {
        this.levelIdentifierHashCode = level.getIdentifierHashCode();
        this.startTileX = startTileX;
        this.startTileY = startTileY;
        this.endTileX = endTileX;
        this.endTileY = endTileY;
        PacketWriter writer = new PacketWriter(this);
        writer.putNextInt(this.levelIdentifierHashCode);
        writer.putNextInt(startTileX);
        writer.putNextInt(startTileY);
        writer.putNextInt(endTileX);
        writer.putNextInt(endTileY);
    }

    @Override
    public void processServer(NetworkPacket packet, Server server, ServerClient client) {
        Level level = server.world.getLevel(client);
        if (level == null || level.getIdentifierHashCode() != this.levelIdentifierHashCode) {
            BuildMenuReliableDeliveryManager.sendMoveDragPickupResponse(client, "");
            return;
        }

        int[] bounds = BuildMenuToolUtil.clampDragBounds(this.startTileX, this.startTileY, this.endTileX, this.endTileY, MAX_DRAG_SIDE);
        int minX = bounds[0], minY = bounds[1], maxX = bounds[2], maxY = bounds[3];
        int width = maxX - minX + 1;
        int height = maxY - minY + 1;

        List<BuildMenuMoveStateUtil.SettlementAssignmentSnapshot> settlementSnapshots =
                BuildMenuMoveStateUtil.captureSettlementAssignments(server, level, minX, minY, maxX, maxY);

        BuildMenuBlueprintPreset preset = BuildMenuBlueprintPreset.copyFromLevel(level, minX, minY, width, height);
        Arrays.fill(preset.tiles, -1);
        Arrays.fill(preset.wires, (byte) 0);

        level.startDirtyRegionTracking();
        HashSet<Region> touchedRegions = new HashSet<>();
        for (int layer = 0; layer < preset.objects.length; ++layer) {
            for (int x = 0; x < width; ++x) {
                for (int y = 0; y < height; ++y) {
                    int tx = minX + x;
                    int ty = minY + y;
                    int index = x + y * width;
                    if (!level.objectLayer.isPlayerPlaced(layer, tx, ty)) {
                        preset.objects[layer][index] = -1;
                        continue;
                    }
                    level.objectLayer.setObject(layer, tx, ty, 0);
                    touchedRegions.add(level.regionManager.getRegionByTile(tx, ty, true));
                }
            }
        }
        for (Region region : touchedRegions) {
            level.addDirtyRegion(region);
        }
        level.runDirtyRegionSync();
        for (Region region : touchedRegions) {
            level.getServer().network.sendPacket(new PacketRegionData(region), client);
        }

        boolean hasContent = false;
        for (int[] layerObjects : preset.objects) {
            for (int object : layerObjects) {
                if (object > 0) {
                    hasContent = true;
                    break;
                }
            }
            if (hasContent) {
                break;
            }
        }
        if (!hasContent) {
            BuildMenuReliableDeliveryManager.sendMoveDragPickupResponse(client, "");
            return;
        }

        String script = preset.getScript();
        BuildMenuMoveStateUtil.setPending(client, new BuildMenuMoveStateUtil.PendingMoveGroup(
                this.levelIdentifierHashCode, minX, minY, script, settlementSnapshots));
        BuildMenuReliableDeliveryManager.sendMoveDragPickupResponse(client, script);
    }

    @Override
    public void processClient(NetworkPacket packet, Client client) {
    }
}