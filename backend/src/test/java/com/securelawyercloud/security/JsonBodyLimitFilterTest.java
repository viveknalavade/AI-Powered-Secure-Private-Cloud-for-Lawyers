package com.securelawyercloud.security;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;
import static org.assertj.core.api.Assertions.*;

class JsonBodyLimitFilterTest {
    private MockHttpServletRequest request(byte[] body) {
        var request = new MockHttpServletRequest("POST", "/api/auth/login");
        request.setServletPath("/api/auth/login");
        request.setContentType("application/json; charset=UTF-8");
        request.setContent(body);
        return request;
    }
    @Test void preservesUtf8BodyAtExactLimit() throws Exception {
        byte[] body = ("é".repeat(JsonBodyLimitFilter.MAX_BYTES / 2)).getBytes(StandardCharsets.UTF_8);
        var called = new AtomicBoolean();
        new JsonBodyLimitFilter().doFilter(request(body), new MockHttpServletResponse(), (req, res) -> {
            assertThat(req.getInputStream().readAllBytes()).isEqualTo(body);
            called.set(true);
        });
        assertThat(called).isTrue();
    }
    @Test void rejectsDeclaredOversizeBeforeController() throws Exception {
        var response = new MockHttpServletResponse();
        new JsonBodyLimitFilter().doFilter(request(new byte[JsonBodyLimitFilter.MAX_BYTES + 1]), response,
                (req, res) -> fail("Oversized request reached controller"));
        assertThat(response.getStatus()).isEqualTo(413);
        assertThat(response.getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(response.getContentAsString()).contains("64 KiB").doesNotContain("Exception");
    }
    @Test void rejectsUnknownLengthOversizeIncludingVendorJson() throws Exception {
        var request = new MockHttpServletRequest("POST", "/api/auth/login") {
            @Override public long getContentLengthLong() { return -1; }
            @Override public int getContentLength() { return -1; }
        };
        request.setServletPath("/api/auth/login");
        request.setContentType("application/problem+json");
        request.setContent(new byte[JsonBodyLimitFilter.MAX_BYTES + 1]);
        var response = new MockHttpServletResponse();
        new JsonBodyLimitFilter().doFilter(request, response, (req, res) -> fail("Chunked request bypassed limit"));
        assertThat(response.getStatus()).isEqualTo(413);
    }
    @Test void multipartKeepsItsIndependentUploadLimits() throws Exception {
        var request = request(new byte[JsonBodyLimitFilter.MAX_BYTES + 1]);
        request.setContentType("multipart/form-data; boundary=test");
        var chain = new MockFilterChain();
        new JsonBodyLimitFilter().doFilter(request, new MockHttpServletResponse(), chain);
        assertThat(chain.getRequest()).isSameAs(request);
    }
    @Test void supportsReaderWithoutChangingJson() throws Exception {
        var request = request("{\"name\":\"client\"}".getBytes(StandardCharsets.UTF_8));
        new JsonBodyLimitFilter().doFilter(request, new MockHttpServletResponse(), (req, res) ->
            assertThat(((HttpServletRequest) req).getReader().readLine()).isEqualTo("{\"name\":\"client\"}"));
    }
}
