package com.ancient.client;
import com.ancient.AncientMod;
import com.ancient.Difficulty;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;

public class DifficultyScreen extends Screen {
    private static final String[] SKULL = {
            "..########..", ".##########.", "############", "##...##...##", "##...##...##",
            "############", "#####..#####", ".##########.", "..#.#..#.#..", "..########.."};

    public DifficultyScreen() { super(Text.literal("Choose your difficulty")); }

    @Override
    protected void init() {
        for (Difficulty d : Difficulty.values()) {
            addDrawableChild(ButtonWidget.builder(Text.literal(d.label), b -> {
                PacketByteBuf out = PacketByteBufs.create();
                out.writeVarInt(d.ordinal());
                ClientPlayNetworking.send(AncientMod.CHOOSE, out);
                close();
            }).dimensions(width / 2 - 154 + d.ordinal() * 78, height / 2 + 10, 74, 20).build());
        }
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        renderBackground(c);
        super.render(c, mouseX, mouseY, delta);
        c.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 70, 0xFFFFFF);
        for (Difficulty d : Difficulty.values()) {
            int x = width / 2 - 135 + d.ordinal() * 78, y = height / 2 - 35;
            for (int row = 0; row < SKULL.length; row++)
                for (int col = 0; col < 12; col++)
                    if (SKULL[row].charAt(col) == '#')
                        c.fill(x + col * 3, y + row * 3, x + col * 3 + 3, y + row * 3 + 3, d.color);
            int bx = width / 2 - 154 + d.ordinal() * 78;
            if (mouseX >= bx && mouseX < bx + 74 && mouseY >= y && mouseY < height / 2 + 30)
                c.drawCenteredTextWithShadow(textRenderer, d.description, width / 2, height / 2 + 45, d.color);
        }
    }

    @Override public boolean shouldCloseOnEsc() { return false; }
    @Override public boolean shouldPause() { return false; }
}
