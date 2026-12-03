package BuildMenu.modclass.util;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import necesse.engine.GlobalData;

public class BuildMenuBlueprintPreviewCacheUtil {

    private static File getCacheFolder() {
        File folder = new File(GlobalData.appDataPath() + "mods/BuildMenu/previewcache");
        folder.mkdirs();
        return folder;
    }

    public static String hashScript(String script) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(script.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException ex) {
            return String.valueOf(script.hashCode());
        }
    }

    public static String get(String hash) {
        try {
            File file = new File(BuildMenuBlueprintPreviewCacheUtil.getCacheFolder(), hash + ".txt");
            if (!file.exists()) {
                return null;
            }
            String content = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
            return content.isEmpty() ? null : content;
        } catch (IOException ex) {
            return null;
        }
    }

    public static void put(String hash, String previewImage) {
        if (previewImage == null || previewImage.isEmpty()) {
            return;
        }
        try {
            File file = new File(BuildMenuBlueprintPreviewCacheUtil.getCacheFolder(), hash + ".txt");
            FileWriter writer = new FileWriter(file);
            writer.write(previewImage);
            writer.close();
        } catch (IOException ex) {
        }
    }
}