package BuildMenu.modclass.ui;

import BuildMenu.modclass.config.BuildMenuConfig;
import BuildMenu.modclass.util.BuildMenuRecipeUnlockClientUtil;
import java.awt.Color;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import necesse.engine.GlobalData;
import necesse.engine.gameLoop.tickManager.TickManager;
import necesse.engine.localization.message.LocalMessage;
import necesse.engine.localization.message.StaticMessage;
import necesse.engine.registries.ItemRegistry;
import necesse.engine.state.MainGame;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.forms.Form;
import necesse.gfx.forms.MainGameFormManager;
import necesse.gfx.forms.components.FormCheckBox;
import necesse.gfx.forms.components.FormContentBox;
import necesse.gfx.forms.components.FormContentIconButton;
import necesse.gfx.forms.components.FormFlow;
import necesse.gfx.forms.components.FormInputSize;
import necesse.gfx.forms.components.FormTextButton;
import necesse.gfx.forms.components.FormTextInput;
import necesse.gfx.gameTexture.GameTexture;
import necesse.gfx.ui.ButtonColor;
import necesse.gfx.ui.ButtonTexture;
import necesse.inventory.Inventory;
import necesse.inventory.InventoryItem;
import necesse.inventory.InventoryRange;
import necesse.inventory.InventoryUpdateListener;
import necesse.inventory.item.Item;
import necesse.inventory.item.ItemCategory;
import necesse.inventory.item.ItemSearchTester;
import necesse.inventory.item.placeableItem.PlaceableItem;
import necesse.inventory.item.placeableItem.objectItem.ObjectItem;
import necesse.inventory.item.placeableItem.tileItem.TileItem;
import necesse.level.maps.Level;

public class BuildingMenuForm extends Form {

    private static BuildingMenuForm activeInstance;

    private static final ItemCategory UNCATEGORIZED_OBJECTS =
            ItemCategory.createCategory("Z-Z-Y", new StaticMessage("Found Objects"), "objects", "founditems");
    private static final ItemCategory UNCATEGORIZED_TILES =
            ItemCategory.createCategory("Z-Z-Y", new StaticMessage("Found Tiles"), "tiles", "founditems");
    private static final HashSet<String> EXCLUDED_ITEM_STRING_IDS = new HashSet<>(java.util.Arrays.asList(
            "chromakeycyan", "chromakeygreen", "chromakeypink", "chromakeyblue"));
    private static final HashSet<String> INCLUDED_PLACEABLE_ITEM_STRING_IDS = new HashSet<>(java.util.Arrays.asList(
            "landfill",
            "stone", "sandstone", "swampstone", "snowstone", "granite", "deepstone",
            "deepsnowstone", "basalt", "deepswampstone", "deepsandstone", "slimestone",
            "cryptstone", "spiderstone", "crystalstone", "junk",
            "grassseed", "overgrowngrassseed", "swampgrassseed",
            "overgrownswampgrassseed", "plainsgrassseed", "overgrownplainsgrassseed"));

    private static final int FORM_X = 30;
    private static final int FORM_Y = 100;
    private static final int FORM_WIDTH = 607;
    private static final int FORM_HEIGHT = 760;

    private static final int HEADER_HEIGHT = 60;
    private static final int TAB_COLUMN_WIDTH = 130;
    private static final int TAB_BUTTON_HEIGHT = 22;
    private static final int TAB_BUTTON_GAP = 4;
    private static final int CONTENT_X = TAB_COLUMN_WIDTH + 8;

    private static final int CHECKBOX_ROW_Y = 8;
    private static final int CHECKBOX_ROW_HEIGHT = 14;
    private static final int CHECKBOX_ROW_GAP = 4;
    private static final int TOOL_ICON_SIZE = CHECKBOX_ROW_HEIGHT * 2 + CHECKBOX_ROW_GAP;
    private static final int TOOL_ICON_SPACING = 5;
    private static final Color ACTIVE_TAB_COLOR = new Color(155, 155, 155);
    private static final int CLOSE_BUTTON_SIZE = 20;
    private static final int PANEL_GAP = 8;

    private int tabDepth = 2;
    private int sectionDepth = 3;
    private final HashSet<ItemCategory> forceCategorySolo = new HashSet<>();

    private final MainGameFormManager formManager;
    private final Form headerPanel;
    private final Form tabPanel;
    private final Form contentPanel;
    private FormTextInput search;
    private FormCheckBox onlyBuildable;
    private FormCheckBox noCrafting;
    private FormCheckBox useSettlementStorage;
    private final ArrayList<TabEntry> tabs = new ArrayList<>();
    private int activeTabIndex = -1;

    private InventoryItem selectedPlaceItem;
    private final java.util.HashMap<String, Integer> lastRotationByItem = new java.util.HashMap<>();

    private final java.util.HashMap<Inventory, InventoryUpdateListener> trackedInventoryListeners = new java.util.HashMap<>();
    private boolean pendingFilterRefresh;
    private List<InventoryRange> remoteStorageRanges = new ArrayList<>();
    private boolean storageSubscriptionActive;

    public BuildingMenuForm(MainGameFormManager formManager) {
        super("buildingMenu", FORM_WIDTH, FORM_HEIGHT);
        this.setX(FORM_X);
        this.setY(FORM_Y);
        activeInstance = this;
        this.formManager = formManager;

        this.headerPanel = this.addComponent(new Form("buildingMenuHeader", FORM_WIDTH, HEADER_HEIGHT));
        this.headerPanel.setPosition(0, 0);
        this.headerPanel.drawBase = true;

        this.tabPanel = this.addComponent(new Form("buildingMenuTabs", TAB_COLUMN_WIDTH, FORM_HEIGHT - HEADER_HEIGHT - PANEL_GAP));
        this.tabPanel.setPosition(0, HEADER_HEIGHT + PANEL_GAP);
        this.tabPanel.drawBase = true;

        this.contentPanel = this.addComponent(new Form("buildingMenuContent", FORM_WIDTH - CONTENT_X, FORM_HEIGHT - HEADER_HEIGHT - PANEL_GAP));
        this.contentPanel.setPosition(CONTENT_X, HEADER_HEIGHT + PANEL_GAP);
        this.contentPanel.drawBase = true;

        FormFlow headerFlow = new FormFlow(4);

        ButtonTexture moveIcon = new ButtonTexture(GameTexture.fromFile("buildmenu/tool_move.png"), Color.WHITE);
        FormContentIconButton moveToolButton = this.headerPanel.addComponent(new FormContentIconButton(
                headerFlow.next(TOOL_ICON_SIZE + TOOL_ICON_SPACING), CHECKBOX_ROW_Y, TOOL_ICON_SIZE,
                FormInputSize.SIZE_32, ButtonColor.BASE, moveIcon, new StaticMessage("Move")));
        moveToolButton.onClicked(e -> {
            this.setHidden(true);
            BuildMenu.modclass.tool.BuildMenuToolUtil.startMoveTool(this);
        });

        ButtonTexture deleteIcon = new ButtonTexture(GameTexture.fromFile("buildmenu/tool_delete.png"), Color.WHITE);
        FormContentIconButton deleteToolButton = this.headerPanel.addComponent(new FormContentIconButton(
                headerFlow.next(TOOL_ICON_SIZE + TOOL_ICON_SPACING), CHECKBOX_ROW_Y, TOOL_ICON_SIZE,
                FormInputSize.SIZE_32, ButtonColor.BASE, deleteIcon, new StaticMessage("Delete")));
        deleteToolButton.onClicked(e -> {
            this.setHidden(true);
            BuildMenu.modclass.tool.BuildMenuToolUtil.startDeleteTool(this);
        });

        ButtonTexture tileDeleteIcon = new ButtonTexture(GameTexture.fromFile("buildmenu/tool_tiledelete.png"), Color.WHITE);
        FormContentIconButton tileDeleteToolButton = this.headerPanel.addComponent(new FormContentIconButton(
                headerFlow.next(TOOL_ICON_SIZE + TOOL_ICON_SPACING), CHECKBOX_ROW_Y, TOOL_ICON_SIZE,
                FormInputSize.SIZE_32, ButtonColor.BASE, tileDeleteIcon, new StaticMessage("Delete Tile")));
        tileDeleteToolButton.onClicked(e -> {
            this.setHidden(true);
            BuildMenu.modclass.tool.BuildMenuToolUtil.startTileDeleteTool(this);
        });

        ButtonTexture pipetteIcon = new ButtonTexture(GameTexture.fromFile("buildmenu/tool_pipette.png"), Color.WHITE);
        FormContentIconButton pipetteToolButton = this.headerPanel.addComponent(new FormContentIconButton(
                headerFlow.next(TOOL_ICON_SIZE + TOOL_ICON_SPACING), CHECKBOX_ROW_Y, TOOL_ICON_SIZE,
                FormInputSize.SIZE_32, ButtonColor.BASE, pipetteIcon, new StaticMessage("Pipette")));
        pipetteToolButton.onClicked(e -> {
            this.setHidden(true);
            BuildMenu.modclass.tool.BuildMenuToolUtil.startPipetteTool(this);
        });

        ButtonTexture blueprintSaveIcon = new ButtonTexture(GameTexture.fromFile("buildmenu/blueprint_save.png"), Color.WHITE);
        FormContentIconButton blueprintSaveButton = this.headerPanel.addComponent(new FormContentIconButton(
                headerFlow.next(TOOL_ICON_SIZE + TOOL_ICON_SPACING), CHECKBOX_ROW_Y, TOOL_ICON_SIZE,
                FormInputSize.SIZE_32, ButtonColor.BASE, blueprintSaveIcon, new StaticMessage("Copy Blueprint")));
        blueprintSaveButton.onClicked(e -> {
            this.setHidden(true);
            BuildMenu.modclass.ui.BuildMenuBlueprintForm.hide();
            BuildMenu.modclass.tool.BuildMenuToolUtil.startCopyTool(this);
        });

        ButtonTexture blueprintLoadIcon = new ButtonTexture(GameTexture.fromFile("buildmenu/blueprint_load.png"), Color.WHITE);
        FormContentIconButton blueprintLoadButton = this.headerPanel.addComponent(new FormContentIconButton(
                headerFlow.next(TOOL_ICON_SIZE + TOOL_ICON_SPACING), CHECKBOX_ROW_Y, TOOL_ICON_SIZE,
                FormInputSize.SIZE_32, ButtonColor.BASE, blueprintLoadIcon, new StaticMessage("Blueprints")));
        blueprintLoadButton.onClicked(e -> BuildMenu.modclass.ui.BuildMenuBlueprintForm.toggle());

        this.search = this.headerPanel.addComponent(new FormTextInput(headerFlow.next(10) + 170, 4, FormInputSize.SIZE_24, 170, 100));
        this.search.rightClickToClear = true;
        this.search.placeHolder = new LocalMessage("ui", "searchtip");
        this.search.onChange(e -> this.refreshFilter());

        int checkboxX = headerFlow.next(190);
        this.onlyBuildable = this.headerPanel.addComponent(new FormCheckBox("Only buildable", checkboxX, CHECKBOX_ROW_Y, false));
        this.onlyBuildable.onClicked(e -> this.refreshFilter());

        this.noCrafting = this.headerPanel.addComponent(new FormCheckBox(
                "No Crafting", checkboxX, CHECKBOX_ROW_Y + CHECKBOX_ROW_HEIGHT + CHECKBOX_ROW_GAP, false));
        this.noCrafting.onClicked(e -> this.refreshFilter());

        this.useSettlementStorage = this.headerPanel.addComponent(new FormCheckBox(
                "Use Settlement Storage", checkboxX, CHECKBOX_ROW_Y + (CHECKBOX_ROW_HEIGHT + CHECKBOX_ROW_GAP) * 2, true));
        this.useSettlementStorage.onClicked(e -> this.onUseSettlementStorageToggled());

        FormTextButton closeButton = this.headerPanel.addComponent(new FormTextButton(
                "X", FORM_WIDTH - CLOSE_BUTTON_SIZE - 4, 4, CLOSE_BUTTON_SIZE, FormInputSize.SIZE_20, ButtonColor.BASE));
        closeButton.onClicked(e -> this.setHidden(true));

        this.rebuildCategoryForms();
        this.refreshFilter();
    }

    private List<TabGroupDefinition> buildTabGroupDefinitions() {
        List<TabGroupDefinition> list = new ArrayList<>();
        list.add(new TabGroupDefinition(null, ItemCategory.getCategory("tiles", "terrain")));
        list.add(new TabGroupDefinition(null, ItemCategory.getCategory("tiles", "liquids")));
        list.add(new TabGroupDefinition(null, ItemCategory.getCategory("tiles", "floors")));
        list.add(new TabGroupDefinition("Walls",
                ItemCategory.getCategory("objects", "wallsanddoors"),
                ItemCategory.getCategory("objects", "fencesandgates")));
        list.add(new TabGroupDefinition(null,
                ItemCategory.getCategory("objects", "furniture"),
                ItemCategory.getCategory("objects", "columns")));
        list.add(new TabGroupDefinition(null, ItemCategory.getCategory("objects", "decorations")));
        list.add(new TabGroupDefinition("Crafting", ItemCategory.getCategory("objects", "craftingstations")));
        list.add(new TabGroupDefinition(null, ItemCategory.getCategory("objects", "lighting")));
        list.add(new TabGroupDefinition(null,
                ItemCategory.getCategory("wiring"),
                ItemCategory.getCategory("objects", "traps")));
        list.add(new TabGroupDefinition(null, ItemCategory.getCategory("objects", "landscaping")));
        list.add(new TabGroupDefinition(null,
                ItemCategory.getCategory("objects", "seeds"),
                ItemCategory.getCategory("materials", "flowers"),
                ItemCategory.getCategory("consumable", "rawfood")));
        list.add(new TabGroupDefinition("Misc.",
                ItemCategory.getCategory("objects", "misc"),
                ItemCategory.getCategory("misc")));
        return list;
    }

    private void rebuildCategoryForms() {
        for (TabEntry tab : this.tabs) {
            this.tabPanel.removeComponent(tab.button);
            this.contentPanel.removeComponent(tab.page);
        }
        this.tabs.clear();

        ArrayList<ItemCategoryPair> pairs = new ArrayList<>();
        this.collectItems(pairs);

        LinkedHashMap<ItemCategory, ArrayList<ItemCategoryPair>> tabGroups = new LinkedHashMap<>();
        java.util.HashMap<String, ItemCategory> tabDisplayNameToCategory = new java.util.HashMap<>();
        for (ItemCategoryPair pair : pairs) {
            ItemCategory tabCategory = this.flattenToDepth(pair.category, this.tabDepth);
            String displayName = tabCategory.displayName.translate();
            ItemCategory existing = tabDisplayNameToCategory.get(displayName);
            if (existing != null) {
                tabCategory = existing;
            } else {
                tabDisplayNameToCategory.put(displayName, tabCategory);
            }
            tabGroups.computeIfAbsent(tabCategory, c -> new ArrayList<>()).add(pair);
        }

        ArrayList<ResolvedTab> resolvedTabs = new ArrayList<>();
        LinkedHashSet<ItemCategory> remaining = new LinkedHashSet<>(tabGroups.keySet());

        for (TabGroupDefinition definition : this.buildTabGroupDefinitions()) {
            ArrayList<ItemCategoryPair> combined = new ArrayList<>();
            for (ItemCategory member : definition.memberCategories) {
                if (member == null) {
                    continue;
                }
                ArrayList<ItemCategoryPair> memberPairs = tabGroups.get(member);
                if (memberPairs == null) {
                    continue;
                }
                combined.addAll(memberPairs);
                remaining.remove(member);
            }
            if (!combined.isEmpty()) {
                resolvedTabs.add(new ResolvedTab(definition.resolveDisplayName(), combined));
            }
        }

        ArrayList<ItemCategory> leftoverSorted = new ArrayList<>(remaining);
        leftoverSorted.sort(null);
        ArrayList<ItemCategoryPair> noCategoryPairs = new ArrayList<>();
        for (ItemCategory leftover : leftoverSorted) {
            noCategoryPairs.addAll(tabGroups.get(leftover));
        }
        if (!noCategoryPairs.isEmpty()) {
            resolvedTabs.add(new ResolvedTab("No Category", noCategoryPairs));
        }

        int contentWidth = this.contentPanel.getWidth();
        int contentHeight = this.contentPanel.getHeight();
        int tabY = 4;

        for (ResolvedTab resolvedTab : resolvedTabs) {
            TabEntry tab = new TabEntry();

            tab.button = this.tabPanel.addComponent(new BuildingMenuTabButton(
                    resolvedTab.displayName, 4, tabY, TAB_COLUMN_WIDTH - 8, FormInputSize.SIZE_20, ButtonColor.BASE));
            tabY += TAB_BUTTON_HEIGHT + TAB_BUTTON_GAP;

            tab.page = this.contentPanel.addComponent(new Form(resolvedTab.displayName + "Page" + this.tabs.size(), contentWidth, contentHeight));
            tab.page.setX(0);
            tab.page.setY(0);
            tab.page.drawBase = false;
            tab.page.setHidden(true);

            tab.contentBox = tab.page.addComponent(new FormContentBox(0, 0, contentWidth, contentHeight));

            java.util.HashMap<ItemCategory, ArrayList<InventoryItem>> sectionGroups = new java.util.HashMap<>();
            java.util.HashMap<String, ItemCategory> sectionDisplayNameToCategory = new java.util.HashMap<>();
            for (ItemCategoryPair pair : resolvedTab.pairs) {
                ItemCategory sectionCategory = this.flattenToDepth(pair.category, this.sectionDepth);
                String displayName = sectionCategory.displayName.translate();
                ItemCategory existing = sectionDisplayNameToCategory.get(displayName);
                if (existing != null) {
                    sectionCategory = existing;
                } else {
                    sectionDisplayNameToCategory.put(displayName, sectionCategory);
                }
                sectionGroups.computeIfAbsent(sectionCategory, c -> new ArrayList<>()).add(pair.item);
            }

            ArrayList<ItemCategory> sortedSections = new ArrayList<>(sectionGroups.keySet());
            sortedSections.sort(null);

            int y = 0;
            for (ItemCategory sectionCategory : sortedSections) {
                BuildingMenuCategoryForm form = new BuildingMenuCategoryForm(
                        resolvedTab.displayName + "_" + sectionCategory.stringID + "BuildingMenuForm" + this.tabs.size(),
                        tab.contentBox.getWidth() - tab.contentBox.getScrollBarWidth(),
                        !tab.categoryForms.isEmpty(),
                        sectionCategory,
                        sectionGroups.get(sectionCategory),
                        this::selectForPlacement,
                        this::refreshFilter);
                form.setY(y);
                tab.contentBox.addComponent(form);
                tab.categoryForms.add(form);
                y += form.getHeight();
            }
            tab.contentBox.setContentBox(new Rectangle(0, 0, tab.contentBox.getWidth(), y));

            tab.button.onClicked(e -> this.setActiveTab(tab));
            this.tabs.add(tab);
        }

        if (!this.tabs.isEmpty()) {
            this.setActiveTab(this.tabs.get(0));
        }
    }

    private ItemCategory flattenToDepth(ItemCategory category, int depth) {
        int desiredDepth = depth;
        ItemCategory checkCategory = category;
        while (checkCategory != null) {
            if (this.forceCategorySolo.contains(checkCategory)) {
                desiredDepth = checkCategory.depth;
                break;
            }
            checkCategory = checkCategory.parent;
        }
        ItemCategory result = category;
        while (result.depth > desiredDepth) {
            result = result.parent;
        }
        return result;
    }

    private void setActiveTab(TabEntry tab) {
        for (TabEntry t : this.tabs) {
            t.page.setHidden(t != tab);
            t.button.setActiveTab(t == tab);
        }
        this.activeTabIndex = this.tabs.indexOf(tab);

        int y = 0;
        for (BuildingMenuCategoryForm form : tab.categoryForms) {
            form.ensureItemsUpToDate();
            if (form.isHidden()) {
                continue;
            }
            form.setY(y);
            y += form.getHeight();
        }
        tab.contentBox.setContentBox(new Rectangle(0, 0, tab.contentBox.getWidth(), y));
    }

    public static boolean isMenuPlaceableItem(Item item) {
        boolean isObject = item instanceof ObjectItem;
        boolean isTile = item instanceof TileItem;
        boolean isIncludedGenericPlaceable = !isObject && !isTile
                && item instanceof PlaceableItem
                && INCLUDED_PLACEABLE_ITEM_STRING_IDS.contains(item.getStringID());
        if (!isObject && !isTile && !isIncludedGenericPlaceable) {
            return false;
        }
        if (!item.shouldShowInItemList()) {
            return false;
        }
        if (!ItemRegistry.isObtainableInCreative(item.getID())) {
            return false;
        }
        return !EXCLUDED_ITEM_STRING_IDS.contains(item.getStringID());
    }

    private void collectItems(List<ItemCategoryPair> out) {
        for (Item item : ItemRegistry.getItems()) {
            if (!isMenuPlaceableItem(item)) {
                continue;
            }
            boolean isTile = item instanceof TileItem;
            InventoryItem invItem = item.getDefaultItem(null, 1);
            if (invItem == null) {
                continue;
            }
            ItemCategory category = ItemCategory.getItemsCategory(item);
            if (category == null) {
                category = isTile ? UNCATEGORIZED_TILES : UNCATEGORIZED_OBJECTS;
            }
            if (isTile && ((TileItem) item).getTile().terrainSplatting && !((TileItem) item).getTile().isFloor) {
                category = ItemCategory.getCategory("tiles", "terrain");
            }
            out.add(new ItemCategoryPair(invItem, category));
        }
    }

    private void refreshFilter() {
        String query = this.search.getText();
        ItemSearchTester tester = ItemSearchTester.constructSearchTester(query);
        boolean onlyBuildableChecked = this.onlyBuildable.checked;
        AffordabilityInfo affordability = this.buildAffordabilityInfo();
        java.util.function.Predicate<Item> stationFilter = BuildMenuConfig.skipProgression ? null
                : item -> !BuildMenu.modclass.util.BuildMenuCraftUtil.hasAnyRecipe(item)
                        || BuildMenuRecipeUnlockClientUtil.hasUnlockedAnyRecipeForItem(item);

        boolean[] tabHasMatches = new boolean[this.tabs.size()];
        for (int i = 0; i < this.tabs.size(); ++i) {
            TabEntry tab = this.tabs.get(i);
            boolean isActiveTab = i == this.activeTabIndex;
            int y = 0;
            boolean hasAny = false;
            for (BuildingMenuCategoryForm form : tab.categoryForms) {
                boolean hasMatches = isActiveTab
                        ? form.applyFilter(tester, onlyBuildableChecked, stationFilter,
                                affordability.canCraftChecker, affordability.costTooltipProvider, affordability.ownedCountProvider)
                        : form.applyFilterDeferred(tester, onlyBuildableChecked, stationFilter,
                                affordability.canCraftChecker, affordability.costTooltipProvider, affordability.ownedCountProvider);
                if (hasMatches) {
                    form.setHidden(false);
                    form.setY(y);
                    y += form.getHeight();
                    hasAny = true;
                } else {
                    form.setHidden(true);
                }
            }
            tab.contentBox.setContentBox(new Rectangle(0, 0, tab.contentBox.getWidth(), y));
            tabHasMatches[i] = hasAny;
        }

        if (this.activeTabIndex < 0 || this.activeTabIndex >= this.tabs.size() || !tabHasMatches[this.activeTabIndex]) {
            int fallback = -1;
            for (int i = 0; i < tabHasMatches.length; ++i) {
                if (tabHasMatches[i]) {
                    fallback = i;
                    break;
                }
            }
            if (fallback == -1 && !this.tabs.isEmpty()) {
                fallback = 0;
            }
            if (fallback != -1) {
                this.setActiveTab(this.tabs.get(fallback));
            }
        }
    }

    private static class AffordabilityInfo {
        final java.util.function.Predicate<Item> canCraftChecker;
        final java.util.function.Function<Item, necesse.gfx.gameTooltips.GameTooltips> costTooltipProvider;
        final java.util.function.Function<Item, Integer> ownedCountProvider;

        AffordabilityInfo(java.util.function.Predicate<Item> canCraftChecker,
                           java.util.function.Function<Item, necesse.gfx.gameTooltips.GameTooltips> costTooltipProvider,
                           java.util.function.Function<Item, Integer> ownedCountProvider) {
            this.canCraftChecker = canCraftChecker;
            this.costTooltipProvider = costTooltipProvider;
            this.ownedCountProvider = ownedCountProvider;
        }
    }

    private AffordabilityInfo buildAffordabilityInfo() {
        if (!(GlobalData.getCurrentState() instanceof MainGame)) {
            return new AffordabilityInfo(null, null, null);
        }
        MainGame mainGame = (MainGame) GlobalData.getCurrentState();
        Level level = mainGame.getClient().getLevel();
        PlayerMob player = mainGame.getClient().getPlayer();
        if (level == null || player == null) {
            return new AffordabilityInfo(null, null, null);
        }
        List<InventoryRange> ranges = new ArrayList<>();
        ranges.add(new InventoryRange(player.getInv().main));
        ranges.add(new InventoryRange(player.getInv().cloud));
        ranges.addAll(this.remoteStorageRanges);

        boolean noCraftingChecked = this.isNoCrafting();
        java.util.function.Predicate<Item> canCraftChecker = item ->
                BuildMenu.modclass.util.BuildMenuCraftUtil.canDeductOneUnit(level, player, item, ranges, noCraftingChecked);
        java.util.function.Function<Item, necesse.gfx.gameTooltips.GameTooltips> costTooltipProvider = item ->
                BuildMenu.modclass.util.BuildMenuCraftUtil.getCostTooltip(level, player, item, ranges, new necesse.engine.util.GameBlackboard(), noCraftingChecked);
        java.util.function.Function<Item, Integer> ownedCountProvider = item ->
                BuildMenu.modclass.util.BuildMenuCraftUtil.countAvailable(level, player, item, ranges);
        return new AffordabilityInfo(canCraftChecker, costTooltipProvider, ownedCountProvider);
    }

    public void selectForPlacement(InventoryItem item) {
        this.selectedPlaceItem = item;
        this.setHidden(true);
        BuildMenu.modclass.tool.BuildMenuToolUtil.startPlaceTool(this, item);
    }

    public InventoryItem getSelectedPlaceItem() {
        return this.selectedPlaceItem;
    }

    public int getLastRotation(InventoryItem item) {
        return this.lastRotationByItem.getOrDefault(item.item.getStringID(), 2);
    }

    public void setLastRotation(InventoryItem item, int rotation) {
        this.lastRotationByItem.put(item.item.getStringID(), rotation);
    }

    public MainGameFormManager getFormManager() {
        return this.formManager;
    }

    public boolean isNoCrafting() {
        return this.noCrafting.checked;
    }

    public boolean isUseSettlementStorage() {
        return this.useSettlementStorage.checked;
    }

    @Override
    public void draw(TickManager tickManager, PlayerMob perspective, Rectangle renderBox) {
        if (!this.isHidden()) {
            this.syncTrackedInventoryListeners();
            if (this.pendingFilterRefresh) {
                this.pendingFilterRefresh = false;
                this.refreshFilter();
            }
        }
        super.draw(tickManager, perspective, renderBox);
    }

    @Override
    public void setHidden(boolean hidden) {
        super.setHidden(hidden);
        if (hidden) {
            this.disposeTrackedInventoryListeners();
            this.cancelStorageSubscription();
        }
    }

    @Override
    public void dispose() {
        this.disposeTrackedInventoryListeners();
        this.cancelStorageSubscription();
        super.dispose();
    }

    private void onWatchedInventoryChanged() {
        this.pendingFilterRefresh = true;
    }

    private void onUseSettlementStorageToggled() {
        if (this.useSettlementStorage.checked) {
            this.requestStorageSubscription();
        } else {
            this.cancelStorageSubscription();
        }
        this.refreshFilter();
    }

    private InventoryUpdateListener createRefreshListener() {
        return new InventoryUpdateListener() {
            @Override
            public void onSlotUpdate(int slot) {
                BuildingMenuForm.this.onWatchedInventoryChanged();
            }

            @Override
            public boolean isDisposed() {
                return false;
            }
        };
    }

    private void syncTrackedInventoryListeners() {
        HashSet<Inventory> desiredInventories = new HashSet<>();
        if (GlobalData.getCurrentState() instanceof MainGame) {
            MainGame mainGame = (MainGame) GlobalData.getCurrentState();
            PlayerMob player = mainGame.getClient().getPlayer();
            if (player != null) {
                desiredInventories.add(player.getInv().main);
                desiredInventories.add(player.getInv().cloud);
            }
        }

        java.util.Iterator<java.util.Map.Entry<Inventory, InventoryUpdateListener>> iterator =
                this.trackedInventoryListeners.entrySet().iterator();
        while (iterator.hasNext()) {
            java.util.Map.Entry<Inventory, InventoryUpdateListener> entry = iterator.next();
            if (!desiredInventories.contains(entry.getKey())) {
                entry.getValue().dispose();
                iterator.remove();
            }
        }
        for (Inventory inventory : desiredInventories) {
            if (!this.trackedInventoryListeners.containsKey(inventory)) {
                InventoryUpdateListener listener = this.createRefreshListener();
                inventory.addSlotUpdateListener(listener);
                this.trackedInventoryListeners.put(inventory, listener);
            }
        }
    }

    private void disposeTrackedInventoryListeners() {
        for (InventoryUpdateListener listener : this.trackedInventoryListeners.values()) {
            listener.dispose();
        }
        this.trackedInventoryListeners.clear();
        this.pendingFilterRefresh = false;
    }

    private void requestRecipeUnlockSyncOnce() {
        if (!(GlobalData.getCurrentState() instanceof MainGame)) {
            return;
        }
        MainGame mainGame = (MainGame) GlobalData.getCurrentState();
        Level level = mainGame.getClient().getLevel();
        if (level == null) {
            return;
        }
        BuildMenuRecipeUnlockClientUtil.requestInitialSyncOnce(level);
    }

    public void requestStorageSubscription() {
        if (!(GlobalData.getCurrentState() instanceof MainGame)) {
            return;
        }
        if (!this.useSettlementStorage.checked) {
            return;
        }
        MainGame mainGame = (MainGame) GlobalData.getCurrentState();
        Level level = mainGame.getClient().getLevel();
        PlayerMob player = mainGame.getClient().getPlayer();
        if (level == null || player == null) {
            return;
        }
        this.storageSubscriptionActive = true;
        level.getClient().network.sendPacket(new BuildMenu.modclass.packet.PacketBuildMenuStorageSubscribeRequest(
                level, player.getTileX(), player.getTileY()));
    }

    private void cancelStorageSubscription() {
        if (!this.storageSubscriptionActive) {
            return;
        }
        this.storageSubscriptionActive = false;
        this.remoteStorageRanges = new ArrayList<>();
        if (GlobalData.getCurrentState() instanceof MainGame) {
            MainGame mainGame = (MainGame) GlobalData.getCurrentState();
            Level level = mainGame.getClient().getLevel();
            if (level != null) {
                level.getClient().network.sendPacket(new BuildMenu.modclass.packet.PacketBuildMenuStorageUnsubscribeRequest());
            }
        }
    }

    public static BuildingMenuForm getActiveInstance() {
        return activeInstance;
    }

    public static void toggle() {
        if (activeInstance == null) {
            return;
        }
        boolean willBecomeVisible = activeInstance.isHidden();
        activeInstance.setHidden(!activeInstance.isHidden());
        if (willBecomeVisible) {
            activeInstance.requestRecipeUnlockSyncOnce();
            activeInstance.requestStorageSubscription();
        }
    }

    public static void onStorageSnapshot(List<InventoryRange> storageRanges) {
        if (activeInstance != null) {
            activeInstance.remoteStorageRanges = storageRanges;
            activeInstance.pendingFilterRefresh = true;
        }
    }

    private static class ItemCategoryPair {
        final InventoryItem item;
        final ItemCategory category;
        ItemCategoryPair(InventoryItem item, ItemCategory category) {
            this.item = item;
            this.category = category;
        }
    }

    private static class TabGroupDefinition {
        final String displayNameOverride;
        final ItemCategory[] memberCategories;

        TabGroupDefinition(String displayNameOverride, ItemCategory... memberCategories) {
            this.displayNameOverride = displayNameOverride;
            this.memberCategories = memberCategories;
        }

        String resolveDisplayName() {
            if (this.displayNameOverride != null) {
                return this.displayNameOverride;
            }
            for (ItemCategory category : this.memberCategories) {
                if (category != null) {
                    return category.displayName.translate();
                }
            }
            return "";
        }
    }

    private static class ResolvedTab {
        final String displayName;
        final ArrayList<ItemCategoryPair> pairs;

        ResolvedTab(String displayName, ArrayList<ItemCategoryPair> pairs) {
            this.displayName = displayName;
            this.pairs = pairs;
        }
    }

    private static class BuildingMenuTabButton extends FormTextButton {
        private boolean active;

        BuildingMenuTabButton(String text, int x, int y, int width, FormInputSize size, ButtonColor color) {
            super(text, x, y, width, size, color);
        }

        void setActiveTab(boolean active) {
            this.active = active;
        }

        @Override
        public Color getDrawColor() {
            if (this.active) {
                return ACTIVE_TAB_COLOR;
            }
            return super.getDrawColor();
        }
    }

    private static class TabEntry {
        BuildingMenuTabButton button;
        Form page;
        FormContentBox contentBox;
        final ArrayList<BuildingMenuCategoryForm> categoryForms = new ArrayList<>();

        TabEntry() {
        }
    }
}