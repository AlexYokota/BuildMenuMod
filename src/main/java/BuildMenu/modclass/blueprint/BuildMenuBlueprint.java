package BuildMenu.modclass.blueprint;

public class BuildMenuBlueprint {

    public static final int MAX_NAME_LENGTH = 40;

    public final int id;
    public String name;
    public String script;
    public String previewImage;
    public boolean hasPreview;

    public BuildMenuBlueprint(int id, String name, String script, String previewImage) {
        this(id, name, script, previewImage, previewImage != null && !previewImage.isEmpty());
    }

    public BuildMenuBlueprint(int id, String name, String script, String previewImage, boolean hasPreview) {
        this.id = id;
        this.name = name;
        this.script = script;
        this.previewImage = previewImage == null ? "" : previewImage;
        this.hasPreview = hasPreview;
    }
}