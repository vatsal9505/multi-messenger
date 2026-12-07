package com.project.multimessenger.service;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.project.multimessenger.dto.MessageRequest;
import com.project.multimessenger.model.Platform;
import com.project.multimessenger.model.UserPlatformAccount;
import com.project.multimessenger.repository.PlatformRepository;
import com.project.multimessenger.repository.UserPlatformAccountRepository;

@Service
public class MessageService {

    @Autowired
    private TelegramService telegramService;

    @Autowired
    private DiscordService discordService;

    @Autowired
    private PlatformRepository platformRepository;

    @Autowired
    private UserPlatformAccountRepository userPlatformAccountRepository;

    public String processMessage(MessageRequest request) {

        String message = request.getMessage();
        String platform = request.getPlatform();

        if (message == null || message.trim().isEmpty()) {
            return "Message is required";
        }

        if (platform == null || platform.trim().isEmpty()) {
            return "Platform is required";
        }

        // MULTIPLE USERS SUPPORT
        List<Long> selectedUserIds = request.getUserIds();

        if (selectedUserIds != null && !selectedUserIds.isEmpty()) {
            int successCount = 0;

            for (Long userId : selectedUserIds) {
                String result = processSingleUser(userId, message, platform);

                if (result.toLowerCase().contains("sent")) {
                    successCount++;
                }
            }

            if (successCount == 0) {
                return "No messages were sent";
            }

            return "Message sent successfully to " + successCount + " user(s)";
        }

        // SINGLE USER SUPPORT
        if (request.getUserId() == null) {
            return "User ID is required";
        }

        return processSingleUser(request.getUserId(), message, platform);
    }

    private String processSingleUser(Long userId, String message, String platform) {

        // SEND TO ALL CONNECTED PLATFORMS OF ONE USER
        if (platform.equalsIgnoreCase("ALL")) {

            List<UserPlatformAccount> accounts =
                    userPlatformAccountRepository.findByUserId(userId);

            if (accounts.isEmpty()) {
                return "No connected platforms found for this user";
            }

            int sentCount = 0;

            for (UserPlatformAccount account : accounts) {
                Long platformId = account.getPlatformId();
                String receiverId = account.getPlatformUserId();

                Optional<Platform> platformOpt = platformRepository.findById(platformId);

                if (platformOpt.isEmpty()) {
                    continue;
                }

                String platformName = platformOpt.get().getPlatformName();

                if (platformName.equalsIgnoreCase("Telegram")) {
                    telegramService.sendMessage(receiverId, message);
                    sentCount++;
                } else if (platformName.equalsIgnoreCase("Discord")) {
                    boolean sent = discordService.sendMessage(receiverId, message);
                    if (sent) {
                        sentCount++;
                    }
                }
            }

            if (sentCount == 0) {
                return "No messages were sent";
            }

            return "Message sent to all connected platforms";
        }

        // SINGLE PLATFORM SEND
        Optional<Platform> selectedPlatformOpt =
                platformRepository.findByPlatformNameIgnoreCase(platform);

        if (selectedPlatformOpt.isEmpty()) {
            return "Platform not found";
        }

        Platform selectedPlatform = selectedPlatformOpt.get();

        Optional<UserPlatformAccount> accountOpt =
                userPlatformAccountRepository.findByUserIdAndPlatformId(
                        userId,
                        selectedPlatform.getId()
                );

        if (accountOpt.isEmpty()) {
            return "No platform account found";
        }

        UserPlatformAccount account = accountOpt.get();
        String receiverId = account.getPlatformUserId();

        if (platform.equalsIgnoreCase("Telegram")) {
            telegramService.sendMessage(receiverId, message);
            return "Telegram message sent";
        }

        if (platform.equalsIgnoreCase("Discord")) {
            boolean sent = discordService.sendMessage(receiverId, message);
            return sent ? "Discord message sent" : "Discord send failed";
        }

        return "Unsupported platform";
    }
}