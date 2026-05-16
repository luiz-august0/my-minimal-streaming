package com.example.app.core.domain.usecase.ping;

import com.example.app.core.dto.record.PingRecord;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;

import java.time.Instant;

@ApplicationScoped
@RequiredArgsConstructor
public class PingUC {

    public PingRecord execute() {
        return new PingRecord("pong", Instant.now());
    }

}
