package BuildMenu.modclass.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import necesse.engine.util.GameBlackboard;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.forms.Form;
import necesse.gfx.forms.components.FormBreakLine;
import necesse.gfx.forms.components.FormContentIconButton;
import necesse.gfx.forms.components.FormInputSize;
import necesse.gfx.forms.components.localComponents.FormLocalLabel;
import necesse.gfx.ui.ButtonColor;
import necesse.gfx.gameFont.FontOptions;
import necesse.engine.localization.message.GameMessage;
import necesse.inventory.item.ItemCategory;
import necesse.inventory.item.ItemSearchTester;

public class BuildingMenuCategoryForm extends Form {

    public final ItemCategory category;
    private final boolean addBreakLine;
    private final FormContentIconButton expandButton;
    private final Consumer<necesse.inventory.InventoryItem> onItemSelected;
    private boolean isExpanded;
    private boolean itemsDirty;
    protected Form contentForm;
    protected final List<necesse.inventory.InventoryItem> allItems;
    protected List<necesse.inventory.InventoryItem> categoryItems;
    protected java.util.ArrayList<BuildingMenuItemComponent> itemComponents = new java.util.ArrayList<>();
    private java.util.function.Predicate<necesse.inventory.item.Item> canCraftChecker;
    private java.util.function.Function<necesse.inventory.item.Item, necesse.gfx.gameTooltips.GameTooltips> costTooltipProvider;
    private java.util.function.Function<necesse.inventory.item.Item, Integer> ownedCountProvider;
    private final Runnable onLayoutChanged;

    public BuildingMenuCategoryForm(String name, int width, boolean addBreakLine, ItemCategory category,
                                     List<necesse.inventory.InventoryItem> categoryItems,
                                     Consumer<necesse.inventory.InventoryItem> onItemSelected,
                                     Runnable onLayoutChanged) {
        super(name, width, 100);
        this.isExpanded = false;
        this.addBreakLine = addBreakLine;
        this.category = category;
        this.allItems = categoryItems;
        this.categoryItems = categoryItems;
        this.onItemSelected = onItemSelected;
        this.onLayoutChanged = onLayoutChanged;
        this.drawBase = false;
        this.shouldLimitDrawArea = false;

        if (addBreakLine) {
            this.addComponent(new FormBreakLine(FormBreakLine.ALIGN_BEGINNING, 4, 1, this.getWidth() - 8, true));
        }
        this.expandButton = this.addComponent(new FormContentIconButton(2, 2 + (addBreakLine ? 4 : 0),
                FormInputSize.SIZE_20, ButtonColor.BASE, this.getInterfaceStyle().button_collapsed_16, new GameMessage[0]));
        this.expandButton.onClicked(e -> {
            this.setExpanded(!this.isExpanded);
            if (this.onLayoutChanged != null) {
                this.onLayoutChanged.run();
            }
        });
        this.addComponent(new FormLocalLabel(category.displayName, new FontOptions(16), -1, 24, 4 + (addBreakLine ? 4 : 0), width));

        this.contentForm = this.addComponent(new Form(name + "Content", width, 100));
        this.contentForm.setY(24 + (addBreakLine ? 4 : 0));
        this.contentForm.drawBase = false;

        this.setExpanded(true);
        this.rebuildItems();
    }

    public void setExpanded(boolean expanded) {
        if (this.isExpanded != expanded) {
            this.isExpanded = expanded;
            this.expandButton.setIcon(expanded
                    ? this.getInterfaceStyle().button_expanded_16
                    : this.getInterfaceStyle().button_collapsed_16);
            this.contentForm.setHidden(!expanded);
            if (expanded && this.itemsDirty) {
                this.rebuildItems();
            }
            this.updateDimensions();
        }
    }

    public void ensureItemsUpToDate() {
        if (this.isExpanded && this.itemsDirty) {
            this.rebuildItems();
        }
    }

    public void rebuildItems() {
        this.itemsDirty = false;
        for (BuildingMenuItemComponent comp : this.itemComponents) {
            this.contentForm.removeComponent(comp);
        }
        this.itemComponents.clear();

        int padding = 2;
        int availableWidth = this.getWidth();
        int elementWidth = 32 + padding * 2;
        int elementsPerRow = Math.max(1, availableWidth / elementWidth);
        int rows = this.categoryItems.size() / elementsPerRow;
        if (this.categoryItems.size() % elementsPerRow != 0) {
            ++rows;
        }

        for (int i = 0; i < this.categoryItems.size(); ++i) {
            int row = i / elementsPerRow;
            int column = i % elementsPerRow;
            necesse.inventory.InventoryItem invItem = this.categoryItems.get(i);
            BuildingMenuItemComponent comp = new BuildingMenuItemComponent(invItem, 0, 0, this.onItemSelected);
            if (this.canCraftChecker != null) {
                comp.setCanCraft(this.canCraftChecker.test(invItem.item));
            }
            if (this.costTooltipProvider != null) {
                comp.setCostTooltipProvider(this.costTooltipProvider);
            }
            if (this.ownedCountProvider != null) {
                comp.setOwnedCountProvider(this.ownedCountProvider);
            }
            this.contentForm.addComponent(comp);
            comp.setPosition(column * elementWidth + padding, row * elementWidth + padding);
            this.itemComponents.add(comp);
        }
        this.contentForm.setHeight(Math.max(1, rows * elementWidth));
        this.updateDimensions();
    }

    public boolean applyFilter(ItemSearchTester tester, boolean onlyBuildable,
                                java.util.function.Predicate<necesse.inventory.item.Item> stationFilter,
                                java.util.function.Predicate<necesse.inventory.item.Item> canCraftChecker,
                                java.util.function.Function<necesse.inventory.item.Item, necesse.gfx.gameTooltips.GameTooltips> costTooltipProvider,
                                java.util.function.Function<necesse.inventory.item.Item, Integer> ownedCountProvider) {
        return this.applyFilterInternal(tester, onlyBuildable, stationFilter, canCraftChecker,
                costTooltipProvider, ownedCountProvider, true);
    }

    public boolean applyFilterDeferred(ItemSearchTester tester, boolean onlyBuildable,
                                java.util.function.Predicate<necesse.inventory.item.Item> stationFilter,
                                java.util.function.Predicate<necesse.inventory.item.Item> canCraftChecker,
                                java.util.function.Function<necesse.inventory.item.Item, necesse.gfx.gameTooltips.GameTooltips> costTooltipProvider,
                                java.util.function.Function<necesse.inventory.item.Item, Integer> ownedCountProvider) {
        return this.applyFilterInternal(tester, onlyBuildable, stationFilter, canCraftChecker,
                costTooltipProvider, ownedCountProvider, false);
    }

    private boolean applyFilterInternal(ItemSearchTester tester, boolean onlyBuildable,
                                java.util.function.Predicate<necesse.inventory.item.Item> stationFilter,
                                java.util.function.Predicate<necesse.inventory.item.Item> canCraftChecker,
                                java.util.function.Function<necesse.inventory.item.Item, necesse.gfx.gameTooltips.GameTooltips> costTooltipProvider,
                                java.util.function.Function<necesse.inventory.item.Item, Integer> ownedCountProvider,
                                boolean allowImmediateRebuild) {
        this.canCraftChecker = canCraftChecker;
        this.costTooltipProvider = costTooltipProvider;
        this.ownedCountProvider = ownedCountProvider;
        ArrayList<necesse.inventory.InventoryItem> filtered = new ArrayList<>();
        for (necesse.inventory.InventoryItem item : this.allItems) {
            if (stationFilter != null && !stationFilter.test(item.item)) {
                continue;
            }
            boolean matchesSearch = tester == null || tester.matches(item, (PlayerMob) null, new GameBlackboard());
            if (!matchesSearch) {
                continue;
            }
            if (onlyBuildable && canCraftChecker != null && !canCraftChecker.test(item.item)) {
                continue;
            }
            filtered.add(item);
        }
        this.categoryItems = filtered;
        this.itemsDirty = true;
        if (allowImmediateRebuild && this.isExpanded) {
            this.rebuildItems();
        } else {
            this.updateDimensions();
        }
        return !this.categoryItems.isEmpty();
    }

    public void updateDimensions() {
        boolean empty = this.categoryItems.isEmpty();
        this.setHidden(empty);
        if (this.contentForm.isHidden()) {
            this.setHeight(24 + (this.addBreakLine ? 4 : 0));
        } else {
            this.setHeight(24 + (this.addBreakLine ? 4 : 0) + this.contentForm.getHeight() + 4);
        }
    }
}