package com.agenticsystem.app.internal;

import com.agenticsystem.app.internal.input.DriftEventRequest;
import com.agenticsystem.app.internal.input.DriftEventResponse;
import com.agenticsystem.app.internal.input.HeartbeatRequest;
import com.agenticsystem.app.internal.input.HeartbeatResponse;
import com.agenticsystem.app.internal.input.PreserveCallbackRequest;
import com.agenticsystem.app.service.DriftProtectionService;
import com.agenticsystem.app.service.ForensicsService;
import com.agenticsystem.app.service.SecurityEventPublisher;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/internal/v1")
@Validated
public class InternalRunnerController {
    private static final Logger log = LoggerFactory.getLogger(InternalRunnerController.class);

    private final DriftProtectionService driftProtectionService;
    private final ForensicsService forensicsService;
    private final SecurityEventPublisher securityEventPublisher;

    public InternalRunnerController(
            DriftProtectionService driftProtectionService,
            ForensicsService forensicsService,
            SecurityEventPublisher securityEventPublisher
    ) {
        this.driftProtectionService = driftProtectionService;
        this.forensicsService = forensicsService;
        this.securityEventPublisher = securityEventPublisher;
    }

    @PostMapping("/drift-events")
    public ResponseEntity<DriftEventResponse> driftEvents(@Valid @RequestBody DriftEventRequest request) {
        driftProtectionService.validateAndTrack(request.runnerId(), request.dedupKey());
        log.warn("security_event type={} runner={} at={} dedupKey={}", request.eventType(), request.runnerId(), Instant.now(), request.dedupKey());
        securityEventPublisher.publish(request.eventType(), request.runnerId(), request.payload());
        return ResponseEntity.accepted().body(new DriftEventResponse("accepted"));
    }

    @PostMapping("/health/heartbeat")
    public ResponseEntity<HeartbeatResponse> heartbeat(@Valid @RequestBody HeartbeatRequest request) {
        return ResponseEntity.ok(new HeartbeatResponse(
                "ok",
                request.runnerId(),
                request.schemaVersion(),
                Instant.now().toString()
        ));
    }

    @PostMapping("/forensics/preserve-callback")
    public ResponseEntity<DriftEventResponse> preserveCallback(@Valid @RequestBody PreserveCallbackRequest request) {
        forensicsService.markPreserved(request.executionId(), request.checksum(), request.wormPath(), request.runnerId());
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(new DriftEventResponse("preserved"));
    }
}
