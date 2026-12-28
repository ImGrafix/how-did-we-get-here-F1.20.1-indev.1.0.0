package com.ancient.client;
import com.ancient.AncientMod;
import com.ancient.ModContent;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.MerchantScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

public class AncientClient implements ClientModInitializer {
    private static float stamina = 20;
    private static boolean choose = false;

    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(ModContent.GOLEM, AncientGolemRenderer::new);
        KeyBinding evade = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.ancient.evade",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.categories.movement"));

        ClientPlayNetworking.registerGlobalReceiver(AncientMod.OPEN, (client, handler, buf, sender) ->
                client.execute(() -> choose = true));
        ClientPlayNetworking.registerGlobalReceiver(AncientMod.STAMINA, (client, handler, buf, sender) -> {
            float value = buf.readFloat();
            client.execute(() -> stamina = value);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> choose = false);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;
            // wait until the loading screen has closed
            if (choose && client.currentScreen == null) {
                choose = false;
                client.setScreen(new DifficultyScreen());
            }
            while (evade.wasPressed()) {
                float f = client.player.input.movementForward, s = client.player.input.movementSideways;
                if (f == 0 && s == 0) f = -1; // standing still: hop backwards
                float yaw = client.player.getYaw() * MathHelper.RADIANS_PER_DEGREE;
                PacketByteBuf out = PacketByteBufs.create();
                out.writeDouble(s * MathHelper.cos(yaw) - f * MathHelper.sin(yaw));
                out.writeDouble(f * MathHelper.cos(yaw) + s * MathHelper.sin(yaw));
                ClientPlayNetworking.send(AncientMod.EVADE, out);
            }
        });

        HudRenderCallback.EVENT.register((context, delta) -> {
            var client = net.minecraft.client.MinecraftClient.getInstance();
            var p = client.player;
            if (p == null || client.options.hudHidden || p.isCreative() || p.isSpectator()) return;
            int right = context.getScaledWindowWidth() / 2 + 91;
            boolean bubbles = p.getAir() < p.getMaxAir();
            int y = context.getScaledWindowHeight() - (bubbles ? 59 : 49);
            for (int i = 0; i < 10; i++) {
                int x = right - i * 8 - 9;
                bolt(context, x, y, 0xFF303030, 9);
                float fill = MathHelper.clamp((stamina - i * 2) / 2f, 0, 1);
                if (fill > 0) bolt(context, x, y, 0xFF3CE05A, Math.round(fill * 9));
            }
        });

        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof MerchantScreen)) return;
            Screens.getButtons(screen).add(ButtonWidget.builder(Text.literal("Cycle"),
                            b -> ClientPlayNetworking.send(AncientMod.CYCLE, PacketByteBufs.create()))
                    .dimensions((width - 276) / 2 + 224, (height - 166) / 2 - 22, 52, 20).build());
        });
    }

    private static void bolt(DrawContext c, int x, int y, int color, int rows) {
        String[] shape = {"....###..", "...###...", "..###....", ".######..", "...###...", "..###....", "..##.....", ".##......", ".#......."};
        for (int row = 9 - rows; row < 9; row++)
            for (int col = 0; col < 9; col++)
                if (shape[row].charAt(col) == '#') c.fill(x + col, y + row, x + col + 1, y + row + 1, color);
    }
}
