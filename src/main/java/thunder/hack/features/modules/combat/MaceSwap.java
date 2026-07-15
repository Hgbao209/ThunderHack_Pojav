package thunder.hack.features.modules.combat;

import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.item.Items;
import net.minecraft.item.MaceItem;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import thunder.hack.events.impl.PacketEvent;
import thunder.hack.features.modules.Module;
import thunder.hack.setting.Setting;
import thunder.hack.utility.player.InventoryUtility;
import thunder.hack.utility.player.SearchInvResult;

import static thunder.hack.features.modules.combat.Criticals.getEntity;
import static thunder.hack.features.modules.combat.Criticals.getInteractType;

public final class MaceSwap extends Module {
    public final Setting<Boolean> onlyFall = new Setting<>("OnlyFall", true);
    public final Setting<Float> minFall = new Setting<>("MinFall", 1.5f, 0.0f, 20.0f);
    public final Setting<Boolean> swapBack = new Setting<>("SwapBack", true);
    public final Setting<Boolean> silent = new Setting<>("Silent", true);
    public final Setting<Boolean> skipCrystal = new Setting<>("SkipCrystal", true);

    private int prevSlot = -1;

    public MaceSwap() {
        super("MaceSwap", Category.COMBAT);
    }

    @EventHandler
    public void onPacketSend(PacketEvent.Send event) {
        if (fullNullCheck()) return;
        if (!(event.getPacket() instanceof PlayerInteractEntityC2SPacket pie)) return;
        if (getInteractType(pie) != Criticals.InteractType.ATTACK) return;

        var ent = getEntity(pie);
        if (ent == null) return;
        if (skipCrystal.getValue() && ent instanceof EndCrystalEntity) return;
        if (mc.player.getMainHandStack().getItem() instanceof MaceItem) return;
        if (onlyFall.getValue() && mc.player.fallDistance < minFall.getValue()) return;

        SearchInvResult mace = InventoryUtility.findInHotBar(s -> s.getItem() == Items.MACE || s.getItem() instanceof MaceItem);
        if (!mace.found()) return;

        prevSlot = mc.player.getInventory().selectedSlot;
        if (silent.getValue()) mace.switchToSilent();
        else mace.switchTo();
    }

    @EventHandler
    public void onPacketSendPost(PacketEvent.SendPost event) {
        if (!swapBack.getValue() || prevSlot < 0) return;
        if (!(event.getPacket() instanceof PlayerInteractEntityC2SPacket pie)) return;
        if (getInteractType(pie) != Criticals.InteractType.ATTACK) return;

        if (silent.getValue()) InventoryUtility.switchToSilent(prevSlot);
        else InventoryUtility.switchTo(prevSlot);
        prevSlot = -1;
    }

    @Override
    public void onDisable() {
        if (prevSlot >= 0 && mc.player != null) {
            if (silent.getValue()) InventoryUtility.switchToSilent(prevSlot);
            else InventoryUtility.switchTo(prevSlot);
        }
        prevSlot = -1;
    }
}
