package sumdu.edu.ua.core.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import sumdu.edu.ua.core.exception.CommentTooOldException;
import sumdu.edu.ua.core.exception.InvalidCommentDeleteException;
import sumdu.edu.ua.core.exception.InvalidCommentTextException;
import sumdu.edu.ua.core.port.CommentRepositoryPort;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class CommentServiceTest {

    private CommentRepositoryPort repo;
    private CommentService commentService;

    @BeforeEach
    void setUp() {
        repo = mock(CommentRepositoryPort.class);
        commentService = new CommentService(repo);
    }

    @Test
    @DisplayName("При невалідному bookId (<= 0) кидається InvalidCommentDeleteException і репозиторій не викликається")
    void shouldThrowInvalidCommentDeleteExceptionWhenBookIdIsInvalid() {
        Instant createdAt = Instant.now().minus(Duration.ofHours(1));

        assertThrows(InvalidCommentDeleteException.class, () ->
                commentService.delete(0L, 1L, createdAt)
        );

        assertThrows(InvalidCommentDeleteException.class, () ->
                commentService.delete(-5L, 1L, createdAt)
        );

        verifyNoInteractions(repo);
    }

    @Test
    @DisplayName("При невалідному commentId (<= 0) кидається InvalidCommentDeleteException і репозиторій не викликається")
    void shouldThrowInvalidCommentDeleteExceptionWhenCommentIdIsInvalid() {
        Instant createdAt = Instant.now().minus(Duration.ofHours(1));

        assertThrows(InvalidCommentDeleteException.class, () ->
                commentService.delete(1L, 0L, createdAt)
        );

        assertThrows(InvalidCommentDeleteException.class, () ->
                commentService.delete(1L, -10L, createdAt)
        );

        verifyNoInteractions(repo);
    }

    @Test
    @DisplayName("При createdAt == null кидається InvalidCommentDeleteException і репозиторій не викликається")
    void shouldThrowInvalidCommentDeleteExceptionWhenCreatedAtIsNull() {
        assertThrows(InvalidCommentDeleteException.class, () ->
                commentService.delete(1L, 1L, null)
        );

        verifyNoInteractions(repo);
    }

    @Test
    @DisplayName("При createdAt старшому за 24 години кидається CommentTooOldException і репозиторій не викликається")
    void shouldThrowCommentTooOldExceptionWhenCommentIsOlderThan24Hours() {
        Instant createdAt = Instant.now().minus(Duration.ofHours(25));

        CommentTooOldException ex = assertThrows(CommentTooOldException.class, () ->
                commentService.delete(1L, 1L, createdAt)
        );

        assertEquals("Коментар створено більше ніж 24 години тому і не може бути видалений", ex.getMessage());
        verifyNoInteractions(repo);
    }

    @Test
    @DisplayName("При валідних даних викликається repo.delete(bookId, commentId)")
    void shouldCallRepoDeleteWhenDataIsValid() {
        long bookId = 10L;
        long commentId = 25L;
        Instant createdAt = Instant.now().minus(Duration.ofHours(2));

        assertDoesNotThrow(() ->
                commentService.delete(bookId, commentId, createdAt)
        );

        verify(repo).delete(bookId, commentId);
    }

    @Test
    @DisplayName("Валідація тексту коментаря: порожній рядок кидає InvalidCommentTextException")
    void shouldThrowInvalidCommentTextExceptionWhenTextIsBlank() {
        assertThrows(InvalidCommentTextException.class, () ->
                commentService.validateCommentText("   ")
        );
        assertThrows(InvalidCommentTextException.class, () ->
                commentService.validateCommentText(null)
        );
    }

    @Test
    @DisplayName("Валідація тексту коментаря: довжина понад 500 символів кидає InvalidCommentTextException")
    void shouldThrowInvalidCommentTextExceptionWhenTextExceedsLimit() {
        String longText = "A".repeat(501);
        assertThrows(InvalidCommentTextException.class, () ->
                commentService.validateCommentText(longText)
        );
    }

    @Test
    @DisplayName("Валідація тексту коментаря: спам-фрази кидають InvalidCommentTextException")
    void shouldThrowInvalidCommentTextExceptionWhenSpamPresent() {
        assertThrows(InvalidCommentTextException.class, () ->
                commentService.validateCommentText("This is spam advertisement")
        );
        assertThrows(InvalidCommentTextException.class, () ->
                commentService.validateCommentText("Click here and BUY NOW!")
        );
    }

    @Test
    @DisplayName("Валідація тексту коментаря: валідний текст успішно проходить перевірку")
    void shouldAcceptValidCommentText() {
        assertDoesNotThrow(() ->
                commentService.validateCommentText("Цілком гарний та інформативний відгук про книгу.")
        );
    }
}
