package com.pe.inventoryms.jobs;

// jobs/ExpirationJob.java
import com.pe.inventoryms.config.ReservationProperties;
import com.pe.inventoryms.domain.ReservationStatus;
import com.pe.inventoryms.repo.ReservationRepository;
import com.pe.inventoryms.service.ReservationService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.Instant;

@Component
@RequiredArgsConstructor
public class ExpirationJob {

    private final ReservationRepository reservationRepo;
    private final ReservationService service;
    private final ReservationProperties props;

    // cada N segundos revisa PENDING vencidas
    @Scheduled(fixedDelayString = "#{${reservations.expire-scan-seconds} * 1000}")
    public void expireLoop() {
        reservationRepo.findByStatusAndExpiresAtBefore(ReservationStatus.PENDING, Instant.now())
                .flatMap(res -> service.cancel(res.getId(), ReservationStatus.EXPIRED).onErrorResume(e -> Mono.empty()))
                .then()
                .subscribe(); // fire-and-forget controlado (en prod, manejar backpressure/logs)
    }
}

