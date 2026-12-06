package pl.astoria.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;
import pl.astoria.Friends;
import pl.astoria.Proj;

public class NameTags extends Module {
    public NameTags() {
        super("NameTags", "Nick + HP + ping nad graczami", "Render");
        nums.put("Zasieg", 128.0);
        nums.put("Pokaz dystans", 0.0);
    }

    @Override
    public void onHud(DrawContext g, float td) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;
        int w = mc.getWindow().getScaledWidth(), h = mc.getWindow().getScaledHeight();
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player) continue;
            double dist = p.distanceTo(mc.player);
            if (dist > num("Zasieg")) continue;
            double[] pr = Proj.project(p.getLerpedPos(td).add(0, p.getHeight() + 0.45, 0));
            if (pr[2] < 0.05 || pr[0] < -50 || pr[0] > w + 50 || pr[1] < -20 || pr[1] > h + 20) continue;

            float hp = p.getHealth() + p.getAbsorptionAmount();
            Formatting c = hp > 14 ? Formatting.GREEN : hp > 7 ? Formatting.YELLOW : Formatting.RED;
            Text out = Text.literal("").append(p.getDisplayName()).append(Text.literal(" " + (int) Math.ceil(hp)).formatted(c));
            var nh = mc.getNetworkHandler();
            var entry = nh == null ? null : nh.getPlayerListEntry(p.getUuid());
            if (entry != null) out = out.copy().append(Text.literal(" " + entry.getLatency() + "ms").formatted(Formatting.WHITE));
            if (num("Pokaz dystans") > 0) out = out.copy().append(Text.literal(" " + (int) dist + "m").formatted(Formatting.GRAY));
            if (Friends.is(p.getName().getString())) out = out.copy().append(Text.literal(" *").formatted(Formatting.GREEN));

            int tw = mc.textRenderer.getWidth(out);
            int x = (int) pr[0] - tw / 2, y = (int) pr[1] - 10;
            g.fill(x - 3, y - 2, x + tw + 3, y + 10, 0x90000000);
            g.drawText(mc.textRenderer, out, x, y, 0xFFFFFFFF, false);
        }
    }
}
