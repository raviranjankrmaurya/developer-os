package com.raviranjan.os.payment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.raviranjan.os.exception.BadRequestException;

import java.util.LinkedHashMap;
import java.util.Map;

/** Reads the sandbox webhook payload. A real provider maps its own event shape here instead. */
final class JsonWebhook {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private JsonWebhook() {
    }

    static PaymentProvider.PaymentEvent parse(String payload) {
        try {
            JsonNode root = MAPPER.readTree(payload);
            String eventId = text(root, "eventId");
            String providerRef = text(root, "providerRef");
            String type = text(root, "type");
            String status = text(root, "status");
            if (eventId == null || providerRef == null || type == null) {
                throw new BadRequestException("Webhook payload needs eventId, providerRef and type");
            }
            Map<String, String> metadata = new LinkedHashMap<>();
            JsonNode meta = root.get("metadata");
            if (meta != null && meta.isObject()) {
                meta.fields().forEachRemaining(entry -> metadata.put(entry.getKey(), entry.getValue().asText()));
            }
            return new PaymentProvider.PaymentEvent(eventId, providerRef, type, status, metadata);
        } catch (BadRequestException e) {
            throw e;
        } catch (Exception e) {
            throw new BadRequestException("Malformed webhook payload");
        }
    }

    private static String text(JsonNode root, String field) {
        JsonNode node = root.get(field);
        return node == null || node.isNull() ? null : node.asText();
    }
}
