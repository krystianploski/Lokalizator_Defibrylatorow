package com.example.defibrillatorlocator;

import com.example.defibrillatorlocator.data.api.NetworkErrorHandler;
import com.example.defibrillatorlocator.data.util.Resource;
import com.google.gson.JsonSyntaxException;

import org.junit.Test;

import java.net.SocketTimeoutException;
import java.util.Collections;
import java.util.List;
import javax.net.ssl.SSLHandshakeException;

import okhttp3.Headers;
import okhttp3.MediaType;
import okhttp3.ResponseBody;

import static org.junit.Assert.*;

public class ResourceAndNetworkTest {

    @Test
    public void testResourceSuccess() {
        List<String> data = Collections.singletonList("AED_1");
        Resource<List<String>> resource = Resource.success(data, "Pobrano dane");

        assertTrue(resource.isSuccess());
        assertFalse(resource.isError());
        assertFalse(resource.isLoading());
        assertEquals(Resource.Status.SUCCESS, resource.getStatus());
        assertEquals(data, resource.getData());
        assertEquals("Pobrano dane", resource.getMessage());
        assertEquals(Resource.ErrorType.NONE, resource.getErrorType());
        assertNull(resource.getCause());
    }

    @Test
    public void testResourceError() {
        Throwable cause = new SSLHandshakeException("Certificate failure");
        Resource<String> resource = Resource.error("Błąd SSL", "Dane_Offline", Resource.ErrorType.TLS_SSL_ERROR, cause);

        assertFalse(resource.isSuccess());
        assertTrue(resource.isError());
        assertFalse(resource.isLoading());
        assertEquals(Resource.Status.ERROR, resource.getStatus());
        assertEquals("Dane_Offline", resource.getData());
        assertEquals("Błąd SSL", resource.getMessage());
        assertEquals(Resource.ErrorType.TLS_SSL_ERROR, resource.getErrorType());
        assertEquals(cause, resource.getCause());
    }

    @Test
    public void testResourceLoading() {
        Resource<Integer> resource = Resource.loading(42);

        assertFalse(resource.isSuccess());
        assertFalse(resource.isError());
        assertTrue(resource.isLoading());
        assertEquals(Resource.Status.LOADING, resource.getStatus());
        assertEquals(Integer.valueOf(42), resource.getData());
    }

    @Test
    public void testAnalyzeHttpResponseWaf403() {
        Headers headers = new Headers.Builder().add("Server", "cloudflare").build();
        ResponseBody body = ResponseBody.create("<html><head><title>Just a moment...</title></head></html>", MediaType.parse("text/html"));

        NetworkErrorHandler.Details details = NetworkErrorHandler.analyzeHttpResponse(403, body, headers);

        assertEquals(Resource.ErrorType.WAF_BLOCKED, details.errorType);
        assertTrue(details.message.contains("403"));
        assertTrue(details.message.contains("WAF") || details.message.contains("zaporę"));
    }

    @Test
    public void testAnalyzeHttpResponseRateLimit429() {
        NetworkErrorHandler.Details details = NetworkErrorHandler.analyzeHttpResponse(429, null, null);

        assertEquals(Resource.ErrorType.WAF_BLOCKED, details.errorType);
        assertTrue(details.message.contains("429"));
    }

    @Test
    public void testAnalyzeThrowableTlsSsl() {
        SSLHandshakeException sslEx = new SSLHandshakeException("Handshake failed");
        NetworkErrorHandler.Details details = NetworkErrorHandler.analyzeThrowable(sslEx);

        assertEquals(Resource.ErrorType.TLS_SSL_ERROR, details.errorType);
        assertTrue(details.message.contains("TLS/SSL"));
    }

    @Test
    public void testAnalyzeThrowableTimeout() {
        SocketTimeoutException timeoutEx = new SocketTimeoutException("Read timed out");
        NetworkErrorHandler.Details details = NetworkErrorHandler.analyzeThrowable(timeoutEx);

        assertEquals(Resource.ErrorType.NETWORK_UNAVAILABLE, details.errorType);
        assertTrue(details.message.contains("Timeout"));
    }

    @Test
    public void testAnalyzeThrowableJsonParseWafHtml() {
        JsonSyntaxException jsonEx = new JsonSyntaxException("Expected BEGIN_ARRAY but was STRING");
        NetworkErrorHandler.Details details = NetworkErrorHandler.analyzeThrowable(jsonEx);

        assertEquals(Resource.ErrorType.PARSE_ERROR, details.errorType);
        assertTrue(details.message.contains("JSON") || details.message.contains("HTML"));
    }

    @Test
    public void testIsHtmlOrWafContent() {
        assertTrue(NetworkErrorHandler.isHtmlOrWafContent("<!DOCTYPE html><html><body>Access Denied</body></html>"));
        assertTrue(NetworkErrorHandler.isHtmlOrWafContent("<html><body>Just a moment...</body></html>"));
        assertFalse(NetworkErrorHandler.isHtmlOrWafContent("[{\"id\": 1}]"));
    }
}
