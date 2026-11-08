package com.veltrizkart.auth.service;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Component
public class BrevoTransactionalEmailSender {

    private static final String SEND_EMAIL_URL = "https://api.brevo.com/v3/smtp/email";

    private final RestClient restClient;
    private final String apiKey;
    private final String senderName;

    @Autowired
    public BrevoTransactionalEmailSender(
            @Value("${brevo.api-key:}") String apiKey,
            @Value("${app.mail.sender-name:VeltrizKart}") String senderName) {
        this(RestClient.create(), apiKey, senderName);
    }

    BrevoTransactionalEmailSender(RestClient restClient, String apiKey, String senderName) {
        this.restClient = restClient;
        this.apiKey = apiKey;
        this.senderName = senderName;
    }

    public void send(String from, String recipient, String recipientName, String subject, String text) {
        if (!StringUtils.hasText(apiKey)) {
            throw new MailSendException("BREVO_API_KEY is not configured");
        }

        Map<String, Object> payload = Map.of(
                "sender", Map.of("name", senderName, "email", from),
                "to", List.of(Map.of("email", recipient, "name", recipientName)),
                "subject", subject,
                "textContent", text);

        try {
            restClient.post()
                    .uri(SEND_EMAIL_URL)
                    .header("api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException exception) {
            throw new MailSendException(
                    "Brevo rejected the transactional email request with HTTP "
                            + exception.getStatusCode().value(),
                    exception);
        } catch (RestClientException exception) {
            throw new MailSendException("Could not connect to the Brevo transactional email API", exception);
        }
    }
}