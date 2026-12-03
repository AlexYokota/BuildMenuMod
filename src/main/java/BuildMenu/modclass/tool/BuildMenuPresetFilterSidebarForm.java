package BuildMenu.modclass.tool;

import necesse.engine.network.client.Client;
import necesse.gfx.forms.components.FormCheckBox;
import necesse.gfx.forms.components.FormFlow;
import necesse.gfx.forms.components.FormLabel;
import necesse.gfx.forms.presets.sidebar.SidebarForm;
import necesse.gfx.gameFont.FontOptions;
import necesse.level.maps.presets.PresetCopyFilter;

public class BuildMenuPresetFilterSidebarForm extends SidebarForm {
    private boolean isValid = true;
    private boolean clearOtherWires = false;
    private boolean acceptLiquids = false;
    private boolean acceptNaturalTiles = false;

    public BuildMenuPresetFilterSidebarForm(String label, PresetCopyFilter filter) {
        super("presetFilter", 200, 200);
        filter.acceptObjectEntities = false;
        FormFlow flow = new FormFlow(5);
        this.addComponent(new FormLabel(label, new FontOptions(20), -1, 5, flow.next(25)));
        this.addComponent(new FormCheckBox("Tiles", 5, flow.next(20), filter.acceptTiles)).onClicked(e -> {
            filter.acceptTiles = ((FormCheckBox) e.from).checked;
        });
        this.addComponent(new FormCheckBox("Liquids", 5, flow.next(20), this.acceptLiquids)).onClicked(e -> {
            this.acceptLiquids = ((FormCheckBox) e.from).checked;
        });
        this.addComponent(new FormCheckBox("Natural Tiles", 5, flow.next(20), this.acceptNaturalTiles)).onClicked(e -> {
            this.acceptNaturalTiles = ((FormCheckBox) e.from).checked;
        });
        this.addComponent(new FormCheckBox("Objects", 5, flow.next(20), filter.acceptObjects)).onClicked(e -> {
            filter.acceptObjects = ((FormCheckBox) e.from).checked;
        });
        this.addComponent(new FormCheckBox("Wires", 5, flow.next(20), filter.acceptWires)).onClicked(e -> {
            filter.acceptWires = ((FormCheckBox) e.from).checked;
        });
        this.addComponent(new FormCheckBox("Clear other wires", 5, flow.next(20), this.clearOtherWires)).onClicked(e -> {
            this.clearOtherWires = ((FormCheckBox) e.from).checked;
        });
        this.setHeight(flow.next() + 5);
    }

    public boolean shouldClearOtherWires() {
        return this.clearOtherWires;
    }

    public boolean shouldAcceptLiquids() {
        return this.acceptLiquids;
    }

    public boolean shouldAcceptNaturalTiles() {
        return this.acceptNaturalTiles;
    }

    @Override
    public boolean isValid(Client client) {
        return this.isValid;
    }

    public void invalidate() {
        this.isValid = false;
    }
}