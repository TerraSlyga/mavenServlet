package sumdu.edu.ua;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;
import sumdu.edu.ua.core.exception.CommentTooOldException;
import sumdu.edu.ua.core.exception.InvalidCommentDeleteException;
import sumdu.edu.ua.core.service.CommentService;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = AppInit.class)
@AutoConfigureMockMvc
public class CommentDeleteExceptionIT {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CommentService commentService;

    @Test
    @DisplayName("POST /comments/delete кидає CommentTooOldException -> GlobalApiExceptionHandler повертає 400 Bad Request з JSON помилкою")
    void testCommentTooOldExceptionHandling() throws Exception {
        doThrow(new CommentTooOldException("Коментар створено більше ніж 24 години тому і не може бути видалений"))
                .when(commentService).delete(eq(1L), eq(2L), any(Instant.class));

        mockMvc.perform(post("/comments/delete")
                        .param("bookId", "1")
                        .param("commentId", "2")
                        .param("createdAt", "2024-01-01T00:00:00Z"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("Коментар створено більше ніж 24 години тому і не може бути видалений"));
    }

    @Test
    @DisplayName("POST /comments/delete кидає InvalidCommentDeleteException -> повертає 400 Bad Request з JSON описом")
    void testInvalidCommentDeleteExceptionHandling() throws Exception {
        doThrow(new InvalidCommentDeleteException("Ідентифікатор книги повинен бути більше 0"))
                .when(commentService).delete(eq(0L), eq(2L), any());

        mockMvc.perform(post("/comments/delete")
                        .param("bookId", "0")
                        .param("commentId", "2")
                        .param("createdAt", "2024-01-01T00:00:00Z"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("Ідентифікатор книги повинен бути більше 0"));
    }

    @Test
    @DisplayName("POST /comments/delete при успішному виконанні сервісу повертає 200 OK")
    void testSuccessfulCommentDelete() throws Exception {
        doNothing().when(commentService).delete(eq(1L), eq(2L), any(Instant.class));

        mockMvc.perform(post("/comments/delete")
                        .param("bookId", "1")
                        .param("commentId", "2")
                        .param("createdAt", "2026-11-17T12:00:00Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Comment deleted successfully"));
    }
}
