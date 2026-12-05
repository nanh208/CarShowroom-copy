package com.ares.shop.service.bot;

import java.util.List;

public final class BotHubTypes {
    private BotHubTypes() {}

    public static class PlatformConfig {
        public boolean enabled;
        public String mode = "";
        public String token = "";
        public String adminChatIds = "";
        public String webhookSecret = "";
        public String botName = "";
    }

    public static class BotHubConfig {
        public PlatformConfig telegram = new PlatformConfig();
        public PlatformConfig discord = new PlatformConfig();
        public PlatformConfig zalo = new PlatformConfig();
        public boolean customerLookupEnabled = true;
        public boolean customerAiEnabled = true;
        public boolean adminApprovalEnabled = true;
        public boolean notifyAdminNewOrder = true;
        public boolean notifyAdminPaid = true;
        public boolean notifyAdminLowStock = true;
        public boolean notifyCustomerProgress = true;
        public boolean notifyAdminReturn = true;
        public boolean notifyAdminTicket = true;
        public boolean notifyCustomerAuction = true;
        public boolean notifyCustomerAlerts = true;
        public boolean dailyDigestEnabled = true;
        public int dailyDigestHour = 21;
        public boolean alertZaloSessionDrop = true;
    }

    public record ActionButton(String label, String actionCode, String style) {}

    public record IncomingBotMessage(
            String platform,
            String chatId,
            String externalUserId,
            String senderName,
            String text,
            String callbackData,
            boolean forceAdmin
    ) {}

    public record BotReply(
            String text,
            List<ActionButton> buttons,
            boolean adminResponse,
            String actionTaken,
            String imageUrl
    ) {
        public BotReply(String text, List<ActionButton> buttons, boolean adminResponse, String actionTaken) {
            this(text, buttons, adminResponse, actionTaken, null);
        }

        public static BotReply textOnly(String text, boolean adminResponse, String actionTaken) {
            return new BotReply(text, List.of(), adminResponse, actionTaken, null);
        }

        public static BotReply withImage(String text, String imageUrl, List<ActionButton> buttons, boolean adminResponse, String actionTaken) {
            return new BotReply(text, buttons == null ? List.of() : buttons, adminResponse, actionTaken, imageUrl);
        }
    }
}
