package com.securelawyercloud.exception;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.*;
import org.springframework.dao.DataIntegrityViolationException;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.*;

class ApiExceptionHandlerTest {
    @RestController static class FailureController {
        @GetMapping("/multipart") void multipart() { throw new MultipartException("private parser details"); }
        @GetMapping("/large") void large() { throw new MaxUploadSizeExceededException(5); }
        @GetMapping("/conflict") void conflict() { throw new DataIntegrityViolationException("private SQL details"); }
        @GetMapping("/unexpected") void unexpected() { throw new IllegalStateException("private internal details"); }
    }
    private void check(String path, int expected) throws Exception {
        MockMvcBuilders.standaloneSetup(new FailureController()).setControllerAdvice(new ApiExceptionHandler()).build()
            .perform(get(path)).andExpect(status().is(expected)).andExpect(jsonPath("success").value(false))
            .andExpect(header().string("Cache-Control", "no-store"))
            .andExpect(content().string(not(containsString("private"))))
            .andExpect(content().string(not(containsString("Exception"))));
    }
    @Test void malformedMultipartIsBadRequest() throws Exception { check("/multipart",400); }
    @Test void uploadLimitRetainsSpecificStatus() throws Exception { check("/large",413); }
    @Test void databaseConflictDoesNotLeakSql() throws Exception { check("/conflict",409); }
    @Test void unexpectedFailureDoesNotLeakInternals() throws Exception { check("/unexpected",500); }
}
