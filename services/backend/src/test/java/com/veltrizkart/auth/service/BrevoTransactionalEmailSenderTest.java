package com.veltrizkart.auth.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.test.web.client.MockRestServiceServer;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import org.springframework.web.client.RestClient;

class BrevoTransactionalEmailSenderTest {

    private MockRestServiceServer server;
    private BrevoTransactionalEmailSender sender;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        sender = new BrevoTransactionalEmailSender(builder.build(), "test-api-key", "VeltrizKart");
    }

    @Test
    void sendsActivationEmailThroughBrevoHttpsApi() {
        server.expect(requestTo("https://api.brevo.com/v3/smtp/email"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("api-key", "test-api-key"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("""
                        {
                          "sender": {"name": "VeltrizKart", "email": "verified@example.com"},
                          "to": [{"email": "customer@example.com", "name": "Customer"}],
                          "subject": "Activate your VeltrizKart account",
                          "textContent": "Use this activation link"
                        }
                        """))
                .andRespond(withSuccess());

        sender.send("verified@example.com", "customer@example.com", "Customer",
                "Activate your VeltrizKart account", "Use this activation link");

        server.verify();
    }

    @Test
    void rejectsSendWhenBrevoApiKeyIsMissing() {
        BrevoTransactionalEmailSender unconfiguredSender =
                new BrevoTransactionalEmailSender(RestClient.create(), "", "VeltrizKart");

        assertThrows(MailSendException.class, () -> unconfiguredSender.send(
                "verified@example.com", "customer@example.com", "Customer", "Subject", "Body"));
    }
}