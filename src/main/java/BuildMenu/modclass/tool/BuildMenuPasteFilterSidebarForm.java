package BuildMenu.modclass.tool;

import necesse.engine.network.client.Client;
import necesse.gfx.forms.components.FormCheckBox;
import necesse.gfx.forms.components.FormFlow;
import necesse.gfx.forms.components.FormLabel;
import necesse.gfx.forms.presets.sidebar.SidebarForm;
import necesse.gfx.gameFont.FontOptions;

public class BuildMenuPasteFilterSidebarForm extends SidebarForm {
    private boolean isValid = true;
    private boolean replaceFullSquare = false;
    private boolean dropNaturalTiles = false;
    private boolean ignoreNonRotatable = false;
    private Runnable onIgnoreNonRotatableChanged;

    public BuildMenuPasteFilterSidebarForm(String label) {
        super("pasteFilter", 200, 200);
        FormFlow flow = new FormFlow(5);
        this.addComponent(new FormLabel(label, new FontOptions(20), -1, 5, flow.next(25)));
        this.addComponent(new FormCheckBox("Replace Full Square", 5, flow.next(20), this.replaceFullSquare)).onClicked(e -> {
            this.replaceFullSquare = ((FormCheckBox) e.from).checked;
        });
        this.addComponent(new FormCheckBox("Drop Natural Tiles", 5, flow.next(20), this.dropNaturalTiles)).onClicked(e -> {
            this.dropNaturalTiles = ((FormCheckBox) e.from).checked;
        });
        this.addComponent(new FormCheckBox("Ignore Non-Rotatable", 5, flow.next(20), this.ignoreNonRotatable)).onClicked(e -> {
            this.ignoreNonRotatable = ((FormCheckBox) e.from).checked;
            if (this.onIgnoreNonRotatableChanged != null) {
                this.onIgnoreNonRotatableChanged.run();
            }
        });
        this.setHeight(flow.next() + 5);
    }

    public boolean shouldReplaceFullSquare() {
        return this.replaceFullSquare;
    }

    public boolean shouldDropNaturalTiles() {
        return this.dropNaturalTiles;
    }

    public boolean shouldIgnoreNonRotatable() {
        return this.ignoreNonRotatable;
    }

    public void setOnIgnoreNonRotatableChanged(Runnable callback) {
        this.onIgnoreNonRotatableChanged = callback;
    }

    @Override
    public boolean isValid(Client client) {
        return this.isValid;
    }

    public void invalidate() {
        this.isValid = false;
    }
}