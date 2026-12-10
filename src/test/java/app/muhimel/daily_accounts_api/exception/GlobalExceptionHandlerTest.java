package app.muhimel.daily_accounts_api.exception;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.converter.HttpMessageConversionException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GlobalExceptionHandlerTest.TestController.class)
@Import(GlobalExceptionHandlerTest.TestController.class)
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void test_DataIntegrityViolationMapsToConflict() throws Exception {
        mockMvc.perform(get("/test/db-integrity"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("duplicate key"))
                .andExpect(jsonPath("$.path").value("/test/db-integrity"));
    }

    @Test
    void test_DuplicateKeyMapsToConflict() throws Exception {
        mockMvc.perform(get("/test/duplicate-key"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("duplicate key value violates unique constraint"));
    }

    @Test
    void test_HttpMessageConversionMapsToBadRequest() throws Exception {
        mockMvc.perform(get("/test/conversion"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("bad conversion"))
                .andExpect(jsonPath("$.path").value("/test/conversion"));
    }

    @RestController
    static class TestController {

        @GetMapping("/test/db-integrity")
        void throwDataIntegrityViolation() {
            throw new DataIntegrityViolationException("duplicate key");
        }

        @GetMapping("/test/duplicate-key")
        void throwDuplicateKey() {
            throw new DuplicateKeyException("duplicate key value violates unique constraint");
        }

        @GetMapping("/test/conversion")
        void throwHttpMessageConversion() {
            throw new HttpMessageConversionException("bad conversion");
        }
    }
}
