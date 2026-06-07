package com.menko.building.infrastructure.webhook;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.menko.building.domain.model.Webhook;
import com.menko.building.domain.model.WebhookDelivery;
import com.menko.building.domain.port.out.WebhookRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class WebhookDispatcher {

    private static final String HMAC_ALGO = "HmacSHA256";

    private final WebhookRepositoryPort webhookRepository;
    private final RestTemplate          restTemplate;
    private final ObjectMapper          objectMapper;

    @Async("webhookExecutor")
    public void dispatch(String eventType, Object payload) {
        List<Webhook> webhooks = webhookRepository.findAllActiveByEvent(eventType);
        if (webhooks.isEmpty()) {
            return;
        }

        String payloadJson;
        try {
            payloadJson = objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            log.error("Impossible de sérialiser le payload webhook pour l'événement {}", eventType, e);
            return;
        }

        for (Webhook webhook : webhooks) {
            sendWithRecord(webhook, eventType, payloadJson);
        }
    }

    private void sendWithRecord(Webhook webhook, String eventType, String payloadJson) {
        int    responseStatus = 0;
        String responseBody   = null;
        boolean success       = false;

        try {
            String signature = computeHmac(webhook.getSecret(), payloadJson);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("X-Menko-Event",     eventType);
            headers.set("X-Menko-Signature", "sha256=" + signature);
            headers.set("User-Agent",         "Menko-Building-Webhook/1.0");

            ResponseEntity<String> response = restTemplate.exchange(
                    webhook.getUrl(), HttpMethod.POST,
                    new HttpEntity<>(payloadJson, headers),
                    String.class);

            responseStatus = response.getStatusCode().value();
            responseBody   = response.getBody();
            success        = response.getStatusCode().is2xxSuccessful();

        } catch (Exception e) {
            log.warn("Webhook delivery failed — webhook={}, event={}: {}",
                    webhook.getId(), eventType, e.getMessage());
            responseBody = e.getMessage();
        } finally {
            recordDelivery(webhook.getId(), eventType, payloadJson,
                    responseStatus == 0 ? null : responseStatus, responseBody, success);
        }
    }

    private void recordDelivery(Long webhookId, String eventType, String payload,
                                Integer responseStatus, String responseBody, boolean success) {
        try {
            webhookRepository.saveDelivery(WebhookDelivery.builder()
                    .webhookId(webhookId)
                    .eventType(eventType)
                    .payload(payload)
                    .responseStatus(responseStatus)
                    .responseBody(responseBody)
                    .success(success)
                    .attemptCount(1)
                    .deliveredAt(Instant.now())
                    .build());
        } catch (Exception e) {
            log.error("Échec enregistrement webhook delivery — webhook={}", webhookId, e);
        }
    }

    private String computeHmac(String secret, String payload)
            throws NoSuchAlgorithmException, InvalidKeyException {
        Mac mac = Mac.getInstance(HMAC_ALGO);
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_ALGO));
        byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(digest);
    }
}
