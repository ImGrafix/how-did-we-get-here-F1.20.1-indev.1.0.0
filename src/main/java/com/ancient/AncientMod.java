package com.ancient;
import com.ancient.mixin.MerchantEntityAccessor;
import com.ancient.mixin.MerchantHandlerAccessor;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.entity.attribute.*;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.MerchantScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import java.util.*;

public class AncientMod implements ModInitializer {
    public static final Identifier OPEN = id("open"), CHOOSE = id("choose"), EVADE = id("evade"),
            STAMINA = id("stamina"), CYCLE = id("cycle");
    private static final UUID HEALTH_ID = UUID.fromString("6f1c2d8a-1111-4a5b-9c3d-000000000001");
    private static final UUID SPEED_ID = UUID.fromString("6f1c2d8a-1111-4a5b-9c3d-000000000002");
    private static final float EVADE_COST = 6f;
    private static final Map<UUID, Float> stamina = new HashMap<>();
    private static final Map<UUID, Integer> delay = new HashMap<>(), iframes = new HashMap<>();

    public static Identifier id(String path) { return new Identifier("ancient", path); }

    @Override
    public void onInitialize() {
        ModContent.register();

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity p = handler.player;
            if (PlayerData.hasChosen(p)) apply(p);
            else ServerPlayNetworking.send(p, OPEN, PacketByteBufs.create());
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((oldP, p, alive) -> {
            apply(p);
            if (!alive) { p.setHealth(p.getMaxHealth()); stamina.remove(p.getUuid()); }
        });

        ServerPlayNetworking.registerGlobalReceiver(CHOOSE, (server, p, handler, buf, sender) -> {
            int i = buf.readVarInt();
            server.execute(() -> {
                if (PlayerData.hasChosen(p) || i < 0 || i >= Difficulty.values().length) return;
                PlayerData.choose(p, i);
                apply(p);
                p.setHealth(p.getMaxHealth());
                p.getInventory().offerOrDrop(guideBook());
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(EVADE, (server, p, handler, buf, sender) -> {
            double x = buf.readDouble(), z = buf.readDouble();
            server.execute(() -> evade(p, x, z));
        });

        ServerPlayNetworking.registerGlobalReceiver(CYCLE, (server, p, handler, buf, sender) ->
                server.execute(() -> cycle(p)));

        // No damage while picking a difficulty, or during an evade
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
                !(entity instanceof ServerPlayerEntity p)
                        || (PlayerData.hasChosen(p) && iframes.getOrDefault(p.getUuid(), 0) <= 0));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                UUID u = p.getUuid();
                float max = PlayerData.difficulty(p).maxStamina;
                float s = Math.min(stamina.getOrDefault(u, max), max);
                int d = delay.getOrDefault(u, 0);
                if (d > 0) delay.put(u, d - 1);
                else s = Math.min(max, s + 0.2f);
                stamina.put(u, s);
                iframes.computeIfPresent(u, (k, v) -> v > 0 ? v - 1 : 0);
                if (server.getTicks() % 2 == 0) {
                    PacketByteBuf out = PacketByteBufs.create();
                    out.writeFloat(s);
                    ServerPlayNetworking.send(p, STAMINA, out);
                }
            }
        });
    }

    private static void evade(ServerPlayerEntity p, double x, double z) {
        float s = stamina.getOrDefault(p.getUuid(), 0f);
        Vec3d dir = new Vec3d(x, 0, z);
        if (s < EVADE_COST || !p.isOnGround() || p.isSpectator() || !(dir.lengthSquared() > 0.001)) return;
        dir = dir.normalize().multiply(1.1);
        p.setVelocity(dir.x, 0.25, dir.z);
        p.velocityModified = true;
        stamina.put(p.getUuid(), s - EVADE_COST);
        delay.put(p.getUuid(), 20);
        iframes.put(p.getUuid(), 10);
    }

    private static void apply(ServerPlayerEntity p) {
        Difficulty d = PlayerData.difficulty(p);
        modifier(p, EntityAttributes.GENERIC_MAX_HEALTH, HEALTH_ID, d.health);
        modifier(p, EntityAttributes.GENERIC_MOVEMENT_SPEED, SPEED_ID, d.speed);
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    private static void modifier(ServerPlayerEntity p, EntityAttribute attribute, UUID uuid, double value) {
        EntityAttributeInstance inst = p.getAttributeInstance(attribute);
        if (inst == null) return;
        inst.removeModifier(uuid);
        if (value != 0) inst.addPersistentModifier(new EntityAttributeModifier(uuid, "ancient", value,
                EntityAttributeModifier.Operation.MULTIPLY_TOTAL));
    }

    // Only villagers you have never traded with can be re-rolled, as in vanilla
    private static void cycle(ServerPlayerEntity p) {
        if (!(p.currentScreenHandler instanceof MerchantScreenHandler h)) return;
        if (!(((MerchantHandlerAccessor) h).ancient$getMerchant() instanceof VillagerEntity v)) return;
        if (v.getExperience() > 0 || v.getVillagerData().getLevel() > 1) return;
        ((MerchantEntityAccessor) v).ancient$setOffers(null);
        p.sendTradeOffers(h.syncId, v.getOffers(), v.getVillagerData().getLevel(), v.getExperience(),
                v.isLeveledMerchant(), v.canRefreshTrades());
    }

    private static ItemStack guideBook() {
        String[] pages = {
            "ANCIENT TRIALS\n\n1. Dig gravel for flint.\n2. Craft flint tools (wooden ones are gone).\n3. Move on to stone and iron.",
            "DIAMONDS\n\nRaw diamonds can't make gear.\n\nSmithing table:\niron ingot (template) + diamond + slime ball = Diamond Ingot",
            "EVADING\n\nPress V (rebindable) while on the ground. Costs stamina and makes you briefly invulnerable.",
            "TOTEM HEAD\n\nCarved pumpkin in the middle, 4 gold ingots on its sides (plus shape).",
            "THE ANCIENT GOLEM\n\nBuild an iron golem shape from cobblestone. Place a Totem Head on top LAST.",
            "DING!\n\nYellow flash: swipe. Back off or evade.\n\nRed flash: ground slam. Get far, jump or evade."
        };
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        NbtList list = new NbtList();
        for (String page : pages) list.add(NbtString.of(Text.Serializer.toJson(Text.literal(page))));
        book.getOrCreateNbt().putString("title", "Trial Guide");
        book.getOrCreateNbt().putString("author", "The Ancients");
        book.getOrCreateNbt().put("pages", list);
        return book;
    }
}
