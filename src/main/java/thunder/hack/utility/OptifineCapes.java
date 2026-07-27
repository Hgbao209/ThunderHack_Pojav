package thunder.hack.utility;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import thunder.hack.core.manager.client.ConfigManager;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;

public final class OptifineCapes {
    /**
     * author: @dragonostic
     * of-capes
     */

    public interface ReturnCapeTexture {
        void response(Identifier id);
    }

    public static boolean loadLocalCape(GameProfile player, ReturnCapeTexture response) {
        try {
            File capeDir = new File(ConfigManager.MISC_FOLDER, "capes");
            if (!capeDir.exists()) {
                capeDir.mkdirs();
            }
            File capeFile = new File(capeDir, player.getName() + ".png");
            if (capeFile.exists() && capeFile.isFile()) {
                try (FileInputStream fis = new FileInputStream(capeFile)) {
                    NativeImageBackedTexture nIBT = getCapeFromStream(fis);
                    if (nIBT != null) {
                        String uuid = player.getId().toString();
                        Identifier capeTexture = MinecraftClient.getInstance().getTextureManager().registerDynamicTexture("th-local-cape-" + uuid, nIBT);
                        response.response(capeTexture);
                        return true;
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    public static void loadPlayerCape(GameProfile player, ReturnCapeTexture response) {
        try {
            String uuid = player.getId().toString();
            NativeImageBackedTexture nIBT = getCapeFromURL(String.format("http://s.optifine.net/capes/%s.png", player.getName()));
            Identifier capeTexture = MinecraftClient.getInstance().getTextureManager().registerDynamicTexture("th-cape-" + uuid, nIBT);
            response.response(capeTexture);
        } catch (Exception ignored) {
        }
    }

    public static NativeImageBackedTexture getCapeFromURL(String capeStringURL) {
        try {
            URL capeURL = new URL(capeStringURL);
            return getCapeFromStream(capeURL.openStream());
        } catch (IOException e) {
            return null;
        }
    }

    public static NativeImageBackedTexture getCapeFromStream(InputStream image) {
        NativeImage cape = null;
        try {
            cape = NativeImage.read(image);
        } catch (IOException e) {
            e.printStackTrace();
        }
        if (cape != null) {
            return new NativeImageBackedTexture(parseCape(cape));
        }
        return null;
    }

    public static NativeImage parseCape(NativeImage image) {
        int imageWidth = 64;
        int imageHeight = 32;
        int imageSrcWidth = image.getWidth();
        int srcHeight = image.getHeight();

        for (int imageSrcHeight = image.getHeight(); imageWidth < imageSrcWidth || imageHeight < imageSrcHeight; imageHeight *= 2) {
            imageWidth *= 2;
        }

        NativeImage imgNew = new NativeImage(imageWidth, imageHeight, true);
        for (int x = 0; x < imageSrcWidth; x++) {
            for (int y = 0; y < srcHeight; y++) {
                imgNew.setColor(x, y, image.getColor(x, y));
            }
        }
        image.close();
        return imgNew;
    }
}
