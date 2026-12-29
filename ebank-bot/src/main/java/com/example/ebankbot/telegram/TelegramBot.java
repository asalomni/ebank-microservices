package com.example.ebankbot.telegram;

import com.example.ebankbot.credit.CreditMcpClient;
import org.telegram.telegrambots.meta.api.objects.Message;
import com.example.ebankbot.agents.EbankAIAgent;
import jakarta.annotation.PostConstruct;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.content.Media;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Component;
import org.springframework.util.MimeTypeUtils;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.api.methods.ActionType;
import org.telegram.telegrambots.meta.api.methods.GetFile;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.PhotoSize;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

import java.net.URL;
import java.util.List;

@Component
@ConditionalOnProperty(name = "telegram.enabled", havingValue = "true")
public class TelegramBot extends TelegramLongPollingBot {
    @Value("${telegram.token}")
    private String telegramBotToken;
    @Value("${telegram.username}")
    private String telegramBotUsername;
    private EbankAIAgent aiAgent;

    @Value("${telegram.allowed-chat-ids:}")
    private List<String> allowedChatIds;
    private final CreditConversation credits;

    public TelegramBot(EbankAIAgent aiAgent, CreditMcpClient creditTools) {
        this.aiAgent = aiAgent;
        this.credits = new CreditConversation(creditTools::call);
    }

    @PostConstruct
    public void registerTelegramBot(){
        try {
            TelegramBotsApi api = new TelegramBotsApi(DefaultBotSession.class);
            api.registerBot(this);
        } catch (TelegramApiException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (!update.hasMessage() || !update.getMessage().getChat().isUserChat()) return;
        Message message = update.getMessage();
        long chatId = message.getChatId();
        try {
            String reply = message.hasPhoto() ? describePhoto(chatId, message)
                    : message.hasText() ? answer(chatId, message.getText().trim())
                    : "Envoyez un texte ou une photo.";
            sendTextMessage(chatId, reply.substring(0, Math.min(reply.length(), 4096)));
        } catch (Exception e) {
            e.printStackTrace();
            trySend(chatId, "Service indisponible. Vérifiez /status avant de recommencer.");
        }
    }

    private String answer(long chatId, String text) throws TelegramApiException {
        var reply = credits.handle(chatId, text);
        if (reply.isPresent()) return reply.get();
        if (!isAllowed(chatId)) return CreditConversation.HELP;
        sendTypingQuestion(chatId);
        return aiAgent.chat("telegram-" + chatId, new Prompt(text));
    }

    private String describePhoto(long chatId, Message message) throws Exception {
        if (!isAllowed(chatId)) return "Non autorisé. Envoyez /id pour connaître votre identifiant.";
        // Telegram sends the same photo in several sizes: the last one is the largest
        PhotoSize photo = message.getPhoto().get(message.getPhoto().size() - 1);
        GetFile getFile = new GetFile();
        getFile.setFileId(photo.getFileId());
        String path = execute(getFile).getFilePath();
        Media media = Media.builder()
                .id(photo.getFileId())
                .mimeType(MimeTypeUtils.IMAGE_JPEG)
                .data(new UrlResource(new URL("https://api.telegram.org/file/bot" + getBotToken() + "/" + path)))
                .build();
        String caption = message.getCaption() == null ? "Que vois-tu sur cette image ?" : message.getCaption();
        sendTypingQuestion(chatId);
        return aiAgent.chat("telegram-" + chatId,
                new Prompt(UserMessage.builder().text(caption).media(List.of(media)).build()));
    }

    private boolean isAllowed(long chatId) {
        return allowedChatIds.contains(String.valueOf(chatId));
    }

    private void trySend(long chatId, String text) {
        try {
            sendTextMessage(chatId, text);
        } catch (TelegramApiException e) {
            e.printStackTrace();
        }
    }

    @Override
    public String getBotUsername() {
        return telegramBotUsername;
    }

    @Override
    public String getBotToken() {
        return telegramBotToken;
    }

    private void sendTextMessage(long chatId, String text) throws TelegramApiException {
        SendMessage sendMessage = new SendMessage(String.valueOf(chatId), text);
        execute(sendMessage);
    }
    private void sendTypingQuestion(long chatId) throws TelegramApiException {
        SendChatAction sendChatAction = new SendChatAction();
        sendChatAction.setChatId(String.valueOf(chatId));
        sendChatAction.setAction(ActionType.TYPING);
        execute(sendChatAction);
    }
}