package com.example.ebankbot.telegram;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;

/**
 * Credit request dialogue: amount, duration, summary, then an explicit YES.
 * The draft stays in memory here. The MCP tool that creates the request is only called after the YES.
 */
class CreditConversation {
    static final String HELP = "Commandes : /link CODE, /credit, /status, /cancel, /id";

    private static class Draft {
        BigDecimal amount;
        Integer months;
    }

    private final Map<Long, Draft> drafts = new ConcurrentHashMap<>();
    private final BiFunction<String, Map<String, Object>, String> mcpTool;

    CreditConversation(BiFunction<String, Map<String, Object>, String> mcpTool) {
        this.mcpTool = mcpTool;
    }

    /** Empty when the message is not about a credit: it can then go to the AI agent. */
    Optional<String> handle(long chatId, String text) {
        if (text.startsWith("/link "))
            return Optional.of(mcpTool.apply("linkTelegram", Map.of("chatId", chatId, "code", text.substring(6).trim())));
        switch (text) {
            case "/status": return Optional.of(mcpTool.apply("myCreditRequests", Map.of("chatId", chatId)));
            case "/credit": drafts.put(chatId, new Draft()); return Optional.of("Quel montant (en MAD) ?");
            case "/cancel": drafts.remove(chatId); return Optional.of("Annulé. Aucune demande n'a été créée.");
            case "/id": return Optional.of("Votre identifiant de chat : " + chatId);
            default:
        }
        if (text.startsWith("/")) return Optional.of(HELP);

        Draft draft = drafts.get(chatId);
        if (draft == null) return Optional.empty();
        if (draft.amount == null) {
            BigDecimal amount = number(text);
            if (amount == null || amount.signum() <= 0) return Optional.of("Envoyez un montant valide, par exemple 50000.");
            draft.amount = amount;
            return Optional.of("Sur combien de mois ?");
        }
        if (draft.months == null) {
            BigDecimal months = number(text);
            if (months == null || months.signum() <= 0 || months.stripTrailingZeros().scale() > 0
                    || months.compareTo(BigDecimal.valueOf(600)) > 0)
                return Optional.of("Envoyez un nombre de mois valide, par exemple 24.");
            draft.months = months.intValueExact();
            return Optional.of("Récapitulatif : " + draft.amount.toPlainString() + " MAD sur " + draft.months
                    + " mois.\nRépondez OUI pour confirmer ou /cancel pour annuler.");
        }
        if (!text.equalsIgnoreCase("OUI")) return Optional.of("Répondez OUI pour confirmer ou /cancel pour annuler.");
        drafts.remove(chatId);
        return Optional.of(mcpTool.apply("submitCredit",
                Map.of("chatId", chatId, "amount", draft.amount, "months", draft.months)));
    }

    private static BigDecimal number(String text) {
        try {
            return new BigDecimal(text.replace(" ", "").replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
