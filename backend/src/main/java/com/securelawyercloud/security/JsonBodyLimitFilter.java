package com.securelawyercloud.security;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** Bounds JSON before deserialization, including requests without Content-Length. */
public final class JsonBodyLimitFilter extends OncePerRequestFilter {
    public static final int MAX_BYTES = 64 * 1024;

    @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {
        String type = request.getContentType();
        String media = type == null ? "" : type.split(";", 2)[0].trim().toLowerCase(Locale.ROOT);
        if (!request.getServletPath().startsWith("/api/")
                || !(media.equals("application/json") || media.endsWith("+json"))) {
            chain.doFilter(request, response);
            return;
        }
        if (request.getContentLengthLong() > MAX_BYTES) {
            reject(response);
            return;
        }
        byte[] body = request.getInputStream().readNBytes(MAX_BYTES + 1);
        if (body.length > MAX_BYTES) {
            reject(response);
            return;
        }
        try {
            chain.doFilter(new HttpServletRequestWrapper(request) {
                @Override public ServletInputStream getInputStream() {
                    var input = new ByteArrayInputStream(body);
                    return new ServletInputStream() {
                        @Override public int read() { return input.read(); }
                        @Override public int read(byte[] bytes, int offset, int length) { return input.read(bytes, offset, length); }
                        @Override public boolean isFinished() { return input.available() == 0; }
                        @Override public boolean isReady() { return true; }
                        @Override public void setReadListener(ReadListener listener) {
                            throw new IllegalStateException("Nonblocking JSON reads are not supported.");
                        }
                    };
                }
                @Override public BufferedReader getReader() throws IOException {
                    String encoding = getCharacterEncoding();
                    return new BufferedReader(new InputStreamReader(getInputStream(),
                            encoding == null ? StandardCharsets.UTF_8.name() : encoding));
                }
            }, response);
        } finally {
            java.util.Arrays.fill(body, (byte) 0);
        }
    }

    private static void reject(HttpServletResponse response) throws IOException {
        response.setStatus(413);
        response.setContentType("application/json");
        response.setHeader("Cache-Control", "no-store");
        response.getWriter().write("{\"success\":false,\"message\":\"The submitted request is too large. Keep JSON requests within 64 KiB.\"}");
    }
}
