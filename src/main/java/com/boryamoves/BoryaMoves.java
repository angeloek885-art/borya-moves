package com.boryamoves;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;

import java.util.Locale;

public class BoryaMoves implements ModInitializer {

    public static int danceTicks = 0;

    @Override
    public void onInitialize() {
        ClientSendMessageEvents.CHAT.register(BoryaMoves::checkDanceRequest);

        ClientReceiveMessageEvents.CHAT.register((message, signedMessage, sender, params, timestamp) -> {
            checkDanceRequest(message.getString());
        });
    }

    private static void checkDanceRequest(String rawText) {
        if (rawText == null) return;
        String text = rawText.toLowerCase(Locale.ROOT);

        if (text.contains("станцуй") || text.contains("танцуй") || text.contains("потанцуй")
                || text.contains("dance") || text.contains("гамбургер") || text.contains("hamburger")) {
            danceTicks = 900;
        } else if (text.contains("хватит танцевать") || text.contains("стоп танец") || text.contains("stop dance")) {
            danceTicks = 0;
        }
    }
}
