package sumdu.edu.ua.core.exception;

public class BookNotFoundException extends RuntimeException {
    public BookNotFoundException() {
        super("Книга не знайдена");
    }

    public BookNotFoundException(String message) {
        super(message);
    }
}
