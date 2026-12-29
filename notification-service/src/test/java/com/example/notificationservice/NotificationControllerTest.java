package com.example.notificationservice;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class NotificationControllerTest {
    private static final String EVENT =
            "{\"eventId\":\"e1\",\"type\":\"ACCEPTED\",\"reference\":\"CR-1\",\"clientId\":\"client-a\"}";

    @Test
    void theSameEventReceivedTwiceGivesOneNotification() {
        var repository = mock(NotificationRepository.class);
        when(repository.existsById("e1")).thenReturn(false, true);
        var controller = new NotificationController(repository, JsonMapper.builder().build());
        controller.consume(EVENT);
        controller.consume(EVENT);
        verify(repository, times(1)).save(any());
    }
}
