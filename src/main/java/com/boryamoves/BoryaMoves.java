package com.boryamoves;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.lopymine.patpat.client.manager.PatPatClientManager;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;

import java.util.Locale;

public class BoryaMoves implements ModInitializer {

    public static int danceTicks = 0;

    // Счётчик оставшихся поглаживаний (2 раза) и таймер между ними
    public static int remainingPats = 0;
    public static int patDelayTicks = 0;
    public static int patArmAnimTicks = 0;

    @Override
    public void onInitialize() {
        ClientSendMessageEvents.CHAT.register(BoryaMoves::checkChatRequest);

        ClientReceiveMessageEvents.CHAT.register((message, signedMessage, sender, params, timestamp) -> {
            checkChatRequest(message.getString());
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (patArmAnimTicks > 0) {
                patArmAnimTicks--;
            }

            if (remainingPats <= 0) return;

            if (patDelayTicks > 0) {
                patDelayTicks--;
                return;
            }

            LocalPlayer player = client.player;
            if (player == null || client.level == null) {
                remainingPats = 0;
                return;
            }

            // Ищем Борю рядом с игроком (в пределах 4.5 блоков)
            Entity boryaNearby = null;
            for (Entity e : client.level.entitiesForRendering()) {
                if (e.getClass().getName().equals("net.donila.friend.entity.WalkerEntity")
                        && e.distanceToSqr(player) <= 20.25) {
                    boryaNearby = e;
                    break;
                }
            }

            if (boryaNearby != null) {
                // Запускаем реальный эффект PatPat на игроке + взмах руки Бори
                PatPatClientManager.pat(player, null);
                patArmAnimTicks = 8;
                remainingPats--;
                patDelayTicks = 12; // Пауза ~0.6 сек перед вторым поглаживанием
            }
        });
    }

    private static void checkChatRequest(String rawText) {
        if (rawText == null) return;
        String text = rawText.toLowerCase(Locale.ROOT);

        if (text.contains("станцуй") || text.contains("танцуй") || text.contains("потанцуй")
                || text.contains("dance") || text.contains("гамбургер") || text.contains("хамбургер")
                || text.contains("hamburger") || text.contains("галстук")) {
            danceTicks = 900;
        } else if (text.contains("хватит танцевать") || text.contains("стоп танец") || text.contains("stop dance")) {
            danceTicks = 0;
        }

        if (text.contains("погладь") || text.contains("погладить") || text.contains("pat me")
                || text.contains("похлопай") || text.contains("погладь меня")) {
            remainingPats = 2; // Ровно 2 раза подряд
            patDelayTicks = 2;
        }
    }
}
