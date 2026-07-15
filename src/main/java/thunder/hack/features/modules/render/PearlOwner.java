package thunder.hack.features.modules.render;

import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.util.math.Vec3d;
import thunder.hack.core.Managers;
import thunder.hack.events.impl.EventEntityRemoved;
import thunder.hack.events.impl.EventEntitySpawn;
import thunder.hack.features.modules.Module;
import thunder.hack.features.modules.client.HudEditor;
import thunder.hack.gui.font.FontRenderers;
import thunder.hack.setting.Setting;
import thunder.hack.setting.impl.ColorSetting;
import thunder.hack.utility.render.Render2DEngine;
import thunder.hack.utility.render.Render3DEngine;

import java.awt.*;
import java.util.Comparator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class PearlOwner extends Module {
    private final Setting<Float> scale = new Setting<>("Scale", 1f, 0.5f, 2f);
    private final Setting<Float> height = new Setting<>("Height", 0.5f, 0f, 2f);
    private final Setting<Boolean> self = new Setting<>("Self", true);
    private final Setting<Boolean> friends = new Setting<>("Friends", true);
    private final Setting<ColorSetting> fill = new Setting<>("Fill", new ColorSetting(0x80000000));
    private final Setting<ColorSetting> textColor = new Setting<>("Text", new ColorSetting(0xFFFFFFFF));
    private final Setting<Boolean> sync = new Setting<>("Sync", false);

    private final Map<Integer, String> owners = new ConcurrentHashMap<>();

    public PearlOwner() {
        super("PearlOwner", Category.RENDER);
    }

    @Override
    public void onDisable() {
        owners.clear();
    }

    @EventHandler
    public void onSpawn(EventEntitySpawn e) {
        if (!(e.getEntity() instanceof EnderPearlEntity pearl)) return;
        resolveOwner(pearl);
    }

    @EventHandler
    public void onRemove(EventEntityRemoved e) {
        Entity entity = e.getEntity();
        if (entity != null) {
            owners.remove(entity.getId());
        }
    }

    @Override
    public void onRender2D(DrawContext context) {
        if (fullNullCheck() || mc.options.hudHidden) return;

        for (Entity ent : mc.world.getEntities()) {
            if (!(ent instanceof EnderPearlEntity pearl)) continue;

            String name = owners.computeIfAbsent(pearl.getId(), id -> resolveOwner(pearl));
            if (name == null || name.isEmpty()) continue;
            if (!self.getValue() && name.equals(mc.player.getName().getString())) continue;
            if (!friends.getValue() && Managers.FRIEND.isFriend(name)) continue;

            double x = pearl.prevX + (pearl.getX() - pearl.prevX) * Render3DEngine.getTickDelta();
            double y = pearl.prevY + (pearl.getY() - pearl.prevY) * Render3DEngine.getTickDelta() + height.getValue();
            double z = pearl.prevZ + (pearl.getZ() - pearl.prevZ) * Render3DEngine.getTickDelta();

            Vec3d screen = Render3DEngine.worldSpaceToScreenSpace(new Vec3d(x, y, z));
            if (screen.z <= 0 || screen.z >= 1) continue;

            float textWidth = FontRenderers.sf_bold.getStringWidth(name);
            float tagX = (float) (screen.x - textWidth / 2f);
            float tagY = (float) screen.y;

            context.getMatrices().push();
            context.getMatrices().translate(screen.x, tagY, 0);
            context.getMatrices().scale(scale.getValue(), scale.getValue(), 1f);
            context.getMatrices().translate(-screen.x, -tagY, 0);

            Render2DEngine.drawRect(context.getMatrices(), tagX - 2, tagY - 11, textWidth + 4, 11, fill.getValue().getColorObject());
            int color = sync.getValue() ? HudEditor.getColor(0).getRGB() : textColor.getValue().getColor();
            FontRenderers.sf_bold.drawString(context.getMatrices(), name, tagX, tagY - 8, color);

            context.getMatrices().pop();
        }
    }

    private String resolveOwner(EnderPearlEntity pearl) {
        if (pearl.getOwner() != null) {
            String n = pearl.getOwner().getName().getString();
            owners.put(pearl.getId(), n);
            return n;
        }
        if (mc.world == null) return null;

        PlayerEntity nearest = mc.world.getPlayers().stream()
                .min(Comparator.comparingDouble(p -> p.squaredDistanceTo(pearl)))
                .orElse(null);
        if (nearest == null) return null;

        String n = nearest.getName().getString();
        owners.put(pearl.getId(), n);
        return n;
    }
}