package com.qianyi.sportstrainingassistant.service;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;
import static org.junit.jupiter.api.Assertions.*;

class ChatGptLocalServiceTest {
    @Test void disabledByDefault() {
        var service = new ChatGptLocalService(JsonMapper.builder().build(), false, "127.0.0.1");
        assertFalse(service.status(1L).available());
        assertThrows(ResponseStatusException.class, () -> service.connect(1L));
    }

    @Test void refusesNonLoopbackServer() {
        var service = new ChatGptLocalService(JsonMapper.builder().build(), true, "0.0.0.0");
        assertFalse(service.status(1L).available());
        assertThrows(ResponseStatusException.class, () -> service.infer(1L, "model", "instructions", "input"));
    }
}
