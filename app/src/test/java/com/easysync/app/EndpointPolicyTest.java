package com.easysync.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class EndpointPolicyTest {

    @Test
    public void acceptsHttps() {
        EndpointPolicy.Validation validation =
                EndpointPolicy.validate("https://example.com/easysync/webhook");
        assertTrue(validation.ok);
        assertEquals("https://example.com/easysync/webhook", validation.endpoint);
    }

    @Test
    public void acceptsDiscordWebhookOverHttps() {
        assertTrue(EndpointPolicy.validate(
                "https://discord.com/api/webhooks/123/abc").ok);
    }

    @Test
    public void acceptsLoopbackHttpForMockApi() {
        assertTrue(EndpointPolicy.validate("http://127.0.0.1:3000/easysync/webhook").ok);
        assertTrue(EndpointPolicy.validate("http://localhost:3000/easysync/webhook").ok);
    }

    @Test
    public void rejectsPlainHttpOnRemoteHost() {
        EndpointPolicy.Validation validation = EndpointPolicy.validate("http://example.com/webhook");
        assertFalse(validation.ok);
        assertTrue(validation.error.contains("https"));
    }

    @Test
    public void rejectsLookalikeLoopbackHost() {
        assertFalse(EndpointPolicy.validate("http://127.0.0.1.example.com/hook").ok);
    }

    @Test
    public void acceptsEmptyToClearEndpoint() {
        EndpointPolicy.Validation validation = EndpointPolicy.validate("   ");
        assertTrue(validation.ok);
        assertEquals("", validation.endpoint);
    }

    @Test
    public void rejectsUnsupportedScheme() {
        assertFalse(EndpointPolicy.validate("ftp://example.com/hook").ok);
    }

    @Test
    public void rejectsMissingHost() {
        assertFalse(EndpointPolicy.validate("https://").ok);
    }

    @Test
    public void rejectsMalformedUrl() {
        assertFalse(EndpointPolicy.validate("not a url").ok);
    }

    @Test
    public void loopbackCheckIsExact() {
        assertTrue(EndpointPolicy.isLoopbackHost("127.0.0.1"));
        assertTrue(EndpointPolicy.isLoopbackHost("LOCALHOST"));
        assertFalse(EndpointPolicy.isLoopbackHost("localhost.example.com"));
        assertFalse(EndpointPolicy.isLoopbackHost("10.0.0.1"));
    }
}
