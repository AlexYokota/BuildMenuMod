package BuildMenu.modclass.tool;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import necesse.engine.GlobalData;
import necesse.engine.input.InputEvent;
import necesse.engine.state.MainGame;
import necesse.gfx.gameTooltips.GameTooltipManager;
import necesse.gfx.gameTooltips.GameTooltips;
import necesse.gfx.gameTooltips.InputTooltip;
import necesse.gfx.gameTooltips.ListGameTooltips;

public abstract class BuildMenuMouseGameTool extends BuildMenuGameTool {

    protected Function<InputEvent, Boolean> scroll;
    protected Function<InputEvent, Boolean> mouseMove;
    protected String scrollUsage;
    protected HashMap<Integer, Function<InputEvent, Boolean>> keyEvents = new HashMap<>();
    protected HashMap<Integer, String> keyUsages = new HashMap<>();

    public BuildMenuMouseGameTool(String name) {
        super(name);
    }

    public void setKeyUsage(int key, String usage) {
        this.keyUsages.put(key, usage);
    }

    public void onKeyEvent(int key, Function<InputEvent, Boolean> event, String usage) {
        this.keyEvents.put(key, event);
        this.setKeyUsage(key, usage);
    }

    public void onKeyClick(int key, Function<InputEvent, Boolean> event, String usage) {
        this.onKeyEvent(key, e -> e.state ? true : event.apply(e), usage);
    }

    public void onLeftClick(Function<InputEvent, Boolean> event, String usage) {
        this.onKeyClick(-100, event, usage);
    }

    public void onRightClick(Function<InputEvent, Boolean> event, String usage) {
        this.onKeyClick(-99, event, usage);
    }

    @Override
    public boolean inputEvent(InputEvent event) {
        if (!(GlobalData.getCurrentState() instanceof MainGame)) {
            return false;
        }
        if (((MainGame) GlobalData.getCurrentState()).formManager.isMouseOver(event)) {
            return false;
        }
        try {
            if (event.isMouseMoveEvent()) {
                if (this.mouseMove != null) {
                    return this.mouseMove.apply(event);
                }
            } else if (event.isMouseWheelEvent()) {
                if (this.scroll != null) {
                    return !event.state || this.scroll.apply(event) != false;
                }
            } else {
                Function<InputEvent, Boolean> listener = this.keyEvents.get(event.getID());
                if (listener != null) {
                    return listener.apply(event);
                }
            }
            return false;
        } catch (Exception ex) {
            return true;
        }
    }

    @Override
    public GameTooltips getTooltips() {
        GameTooltipManager.setTooltipFocusOffset(15, 0);
        ListGameTooltips list = new ListGameTooltips(super.getTooltips());
        ArrayList<Map.Entry<Integer, String>> usages = new ArrayList<>();
        for (Map.Entry<Integer, String> entry : this.keyUsages.entrySet()) {
            if (entry.getValue() == null || entry.getValue().isEmpty()) {
                continue;
            }
            usages.add(entry);
        }
        if (this.scrollUsage != null && !this.scrollUsage.isEmpty()) {
            usages.add(new Map.Entry<Integer, String>() {
                @Override
                public Integer getKey() {
                    return -98;
                }

                @Override
                public String getValue() {
                    return BuildMenuMouseGameTool.this.scrollUsage;
                }

                @Override
                public String setValue(String value) {
                    return value;
                }
            });
        }
        usages.sort(Comparator.comparingInt(Map.Entry::getKey));
        for (Map.Entry<Integer, String> entry : usages) {
            list.add(new InputTooltip(entry.getKey(), entry.getValue()));
        }
        return list;
    }
}