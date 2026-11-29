package com.ares.shop.service.bot;

import java.util.Map;

public interface ChannelAdapter {
    String platform();
    boolean isConfigured();
    boolean isRunning();
    boolean sendReply(String chatId, BotHubTypes.BotReply reply);
    Map<String, Object> runtimeStatus();
    Map<String, Object> testSend(String chatId, BotHubTypes.BotReply reply);
}
