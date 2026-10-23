package com.smartfood.application.time;

import java.time.LocalDateTime;

import com.smartfood.domain.time.ClockService;

public class SystemClockService implements ClockService {
    @Override
    public LocalDateTime now() {
        return LocalDateTime.now();
    }
}
