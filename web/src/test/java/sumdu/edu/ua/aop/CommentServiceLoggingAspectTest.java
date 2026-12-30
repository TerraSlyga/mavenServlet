package sumdu.edu.ua.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import sumdu.edu.ua.core.exception.CommentTooOldException;
import sumdu.edu.ua.web.aop.CommentServiceLoggingAspect;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class CommentServiceLoggingAspectTest {

    @Test
    @DisplayName("Аспект успішно перехоплює виклик CommentService.delete і повертає результат")
    void testLoggingAspectOnSuccess() throws Throwable {
        CommentServiceLoggingAspect aspect = new CommentServiceLoggingAspect();
        ProceedingJoinPoint pjp = mock(ProceedingJoinPoint.class);

        when(pjp.getArgs()).thenReturn(new Object[]{10L, 20L, Instant.now()});
        when(pjp.proceed()).thenReturn("done");

        Object result = aspect.logDeleteCall(pjp);

        assertEquals("done", result);
        verify(pjp).proceed();
    }

    @Test
    @DisplayName("Аспект логує помилку та не ковтає виняток")
    void testLoggingAspectOnException() throws Throwable {
        CommentServiceLoggingAspect aspect = new CommentServiceLoggingAspect();
        ProceedingJoinPoint pjp = mock(ProceedingJoinPoint.class);

        when(pjp.getArgs()).thenReturn(new Object[]{10L, 20L, Instant.now()});
        when(pjp.proceed()).thenThrow(new CommentTooOldException("Comment too old"));

        assertThrows(CommentTooOldException.class, () -> aspect.logDeleteCall(pjp));
        verify(pjp).proceed();
    }
}
