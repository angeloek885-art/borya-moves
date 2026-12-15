package com.boryamoves;

import com.boryamoves.mixin.BoryaPunchyMixin;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;

import java.util.Locale;

public class BoryaMoves implements ModInitializer {
    @Override
    public void onInitialize() {
        // Реагируем на сообщения, которые ты отправляешь в чат
        ClientSendMessageEvents.CHAT.register(message -> checkDanceRequest(message));

        // И на входящие сообщения в чате (например, от других игроков)
        ClientReceiveMessageEvents.CHAT.register((message, signedMessage, sender, params, timestamp) -> {
            checkDanceRequest(message.getString());
        });
    }

    private static void checkDanceRequest(String rawText) {
        if (rawText == null) return;
        String text = rawText.toLowerCase(Locale.ROOT);

        if (text.contains("станцуй") || text.contains("танцуй") || text.contains("потанцуй")
                || text.contains("dance") || text.contains("гамбургер") || text.contains("hamburger")) {
            // Запускаем танец примерно на 15 секунд (в кадрах рендера это ~600-900 тиков вызова setupAnim)
            BoryaPunchyMixin.boryaDanceTicks = 900;
        } else if (text.contains("хватит танцевать") || text.contains("стоп танец") || text.contains("stop dance")) {
            BoryaPunchyMixin.boryaDanceTicks = 0;
        }
    }
}
