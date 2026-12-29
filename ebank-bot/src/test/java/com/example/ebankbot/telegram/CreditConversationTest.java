package com.example.ebankbot.telegram;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CreditConversationTest {
    private final List<String> calls = new ArrayList<>();
    private Map<String, Object> lastArguments;
    private final CreditConversation conversation = new CreditConversation((tool, arguments) -> {
        calls.add(tool);
        lastArguments = arguments;
        return "ok";
    });

    @Test
    void createsTheRequestOnlyAfterTheConfirmation() {
        conversation.handle(7, "/credit");
        conversation.handle(7, "50 000");
        conversation.handle(7, "24");
        conversation.handle(7, "peut-être");
        assertTrue(calls.isEmpty());

        conversation.handle(7, "oui");
        assertEquals(List.of("submitCredit"), calls);
        assertEquals(new BigDecimal("50000"), lastArguments.get("amount"));
        assertEquals(24, lastArguments.get("months"));
    }

    @Test
    void anInterruptedDialogueCreatesNothing() {
        conversation.handle(7, "/credit");
        conversation.handle(7, "50000");
        conversation.handle(7, "24");
        conversation.handle(7, "/cancel");
        assertTrue(conversation.handle(7, "OUI").isEmpty());
        assertTrue(calls.isEmpty());
    }

    @Test
    void refusesInvalidValues() {
        conversation.handle(7, "/credit");
        conversation.handle(7, "-5");
        conversation.handle(7, "abc");
        conversation.handle(7, "1000");
        conversation.handle(7, "2.5");
        assertTrue(conversation.handle(7, "12").orElseThrow().contains("1000 MAD sur 12 mois"));
    }

    @Test
    void confirmingTwiceCreatesOneRequest() {
        for (String text : List.of("/credit", "1000", "12", "OUI", "OUI")) conversation.handle(7, text);
        assertEquals(List.of("submitCredit"), calls);
    }
}
