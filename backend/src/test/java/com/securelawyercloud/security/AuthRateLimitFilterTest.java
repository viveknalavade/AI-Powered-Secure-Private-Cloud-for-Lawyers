package com.securelawyercloud.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.*;
import static org.assertj.core.api.Assertions.*;

class AuthRateLimitFilterTest {
    @Test void limitsAuthenticationAttemptsButAllowsHealthChecks() throws Exception {
        var filter=new AuthRateLimitFilter(2);
        for(int i=0;i<3;i++) {
            var request=new MockHttpServletRequest("POST","/api/auth/login");
            request.setServletPath("/api/auth/login"); request.setRemoteAddr("127.0.0.1");
            var response=new MockHttpServletResponse();
            filter.doFilter(request,response,new MockFilterChain());
            assertThat(response.getStatus()).isEqualTo(i<2?200:429);
        }
        var request=new MockHttpServletRequest("GET","/api/health"); request.setServletPath("/api/health");
        var response=new MockHttpServletResponse(); filter.doFilter(request,response,new MockFilterChain());
        assertThat(response.getStatus()).isEqualTo(200);
    }
}
