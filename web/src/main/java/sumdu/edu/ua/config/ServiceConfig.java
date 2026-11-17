package sumdu.edu.ua.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.domain.PageRequest;
import sumdu.edu.ua.core.port.CommentRepositoryPort;
import sumdu.edu.ua.core.service.CommentService;
import sumdu.edu.ua.persistence.entity.BookEntity;
import sumdu.edu.ua.persistence.entity.CommentEntity;
import sumdu.edu.ua.persistence.repository.BookRepository;
import sumdu.edu.ua.persistence.repository.CommentRepository;

import java.time.Instant;

@Configuration
public class ServiceConfig {

    @Bean
    public CommentRepositoryPort commentRepositoryPort(CommentRepository commentRepository,
                                                       BookRepository bookRepository) {
        return new CommentRepositoryPort() {
            @Override
            public void add(long bookId, String author, String text) {
                BookEntity book = bookRepository.findById(bookId).orElse(null);
                CommentEntity comment = new CommentEntity(book, null, author, text);
                commentRepository.save(comment);
            }

            @Override
            public Page<Comment> list(long bookId, String author, Instant since, PageRequest request) {
                var springPageable = org.springframework.data.domain.PageRequest.of(
                        request.getPage(), request.getSize(), org.springframework.data.domain.Sort.by("id").descending());
                var entityPage = commentRepository.findByBookId(bookId, springPageable);

                var domainComments = entityPage.getContent().stream()
                        .filter(c -> author == null || author.isBlank() || (c.getAuthor() != null && c.getAuthor().equalsIgnoreCase(author.trim())))
                        .filter(c -> since == null || (c.getCreatedAtInstant() != null && c.getCreatedAtInstant().isAfter(since)))
                        .map(c -> new Comment(
                                c.getId(),
                                c.getBook() != null ? c.getBook().getId() : null,
                                c.getAuthor(),
                                c.getText(),
                                c.getCreatedAtInstant()
                        ))
                        .toList();

                return new Page<>(domainComments, request, entityPage.getTotalElements());
            }

            @Override
            public void delete(long bookId, long commentId) {
                CommentEntity comment = commentRepository.findById(commentId).orElse(null);
                if (comment != null && comment.getBook() != null && comment.getBook().getId().equals(bookId)) {
                    commentRepository.delete(comment);
                }
            }
        };
    }

    @Bean
    public CommentService commentService(CommentRepositoryPort commentRepositoryPort) {
        return new CommentService(commentRepositoryPort);
    }
}
