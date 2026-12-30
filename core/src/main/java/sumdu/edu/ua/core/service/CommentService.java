package sumdu.edu.ua.core.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.domain.PageRequest;
import sumdu.edu.ua.core.exception.CommentTooOldException;
import sumdu.edu.ua.core.exception.InvalidCommentDeleteException;
import sumdu.edu.ua.core.exception.InvalidCommentTextException;
import sumdu.edu.ua.core.port.CommentRepositoryPort;
import sumdu.edu.ua.persistence.entity.BookEntity;
import sumdu.edu.ua.persistence.entity.CommentEntity;
import sumdu.edu.ua.persistence.entity.UserEntity;
import sumdu.edu.ua.persistence.repository.BookRepository;
import sumdu.edu.ua.persistence.repository.CommentRepository;
import sumdu.edu.ua.persistence.repository.UserRepository;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Transactional(readOnly = true)
public class CommentService {

    private final CommentRepositoryPort repo;
    private CommentRepository commentRepository;
    private BookRepository bookRepository;
    private UserRepository userRepository;

    public CommentService(CommentRepositoryPort repo) {
        this.repo = repo;
    }

    public CommentService(CommentRepositoryPort repo,
                          CommentRepository commentRepository,
                          BookRepository bookRepository,
                          UserRepository userRepository) {
        this.repo = repo;
        this.commentRepository = commentRepository;
        this.bookRepository = bookRepository;
        this.userRepository = userRepository;
    }

    public CommentService(CommentRepository commentRepository,
                          BookRepository bookRepository,
                          UserRepository userRepository) {
        this.repo = new CommentRepositoryPort() {
            @Override
            public void add(long bookId, String author, String text) {
            }

            @Override
            public Page<Comment> list(long bookId, String author, Instant since, PageRequest request) {
                return new Page<>(List.of(), request, 0);
            }

            @Override
            public void delete(long bookId, long commentId) {
                if (commentRepository != null) {
                    CommentEntity comment = commentRepository.findById(commentId).orElse(null);
                    if (comment != null && comment.getBook() != null && comment.getBook().getId().equals(bookId)) {
                        commentRepository.delete(comment);
                    }
                }
            }
        };
        this.commentRepository = commentRepository;
        this.bookRepository = bookRepository;
        this.userRepository = userRepository;
    }

    @Autowired(required = false)
    public void setRepositories(CommentRepository commentRepository,
                                BookRepository bookRepository,
                                UserRepository userRepository) {
        this.commentRepository = commentRepository;
        this.bookRepository = bookRepository;
        this.userRepository = userRepository;
    }

    public List<CommentEntity> getCommentsByUser(Long userId) {
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("User ID must be greater than 0: " + userId);
        }
        if (commentRepository == null) {
            return List.of();
        }
        return commentRepository.findByUserId(userId);
    }

    public List<CommentEntity> findByBookId(Long bookId) {
        if (bookId == null || bookId <= 0) {
            throw new IllegalArgumentException("Book ID must be greater than 0: " + bookId);
        }
        if (commentRepository == null) {
            return List.of();
        }
        return commentRepository.findByBookId(bookId);
    }

    public CommentEntity findById(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Comment ID must be greater than 0: " + id);
        }
        if (commentRepository == null) {
            return null;
        }
        return commentRepository.findById(id).orElse(null);
    }

    public List<CommentEntity> findAll() {
        if (commentRepository == null) {
            return List.of();
        }
        return commentRepository.findAll();
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @Transactional
    public CommentEntity save(CommentEntity comment) {
        if (comment == null) {
            throw new IllegalArgumentException("Comment cannot be null");
        }
        if (commentRepository == null) {
            return comment;
        }
        return commentRepository.save(comment);
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @Transactional
    public CommentEntity addComment(long bookId, String author, String text) {
        validateComment(bookId, author, text);

        if (bookRepository == null || commentRepository == null) {
            if (repo != null) {
                repo.add(bookId, author.trim(), text.trim());
            }
            return null;
        }

        BookEntity book = bookRepository.findById(bookId)
                .orElseThrow(() -> new IllegalArgumentException("Book with id " + bookId + " does not exist"));

        UserEntity user = null;
        if (author != null && !author.isBlank() && userRepository != null) {
            user = userRepository.findByUsername(author.trim()).orElse(null);
        }

        CommentEntity comment = new CommentEntity(book, user, author.trim(), text.trim());
        return commentRepository.save(comment);
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @Transactional
    public CommentEntity addComment(Long bookId, Long userId, String text) {
        if (bookId == null || bookId <= 0) {
            throw new IllegalArgumentException("Book ID must be greater than 0: " + bookId);
        }
        validateCommentText(text);

        if (bookRepository == null || commentRepository == null) {
            return null;
        }

        BookEntity book = bookRepository.findById(bookId)
                .orElseThrow(() -> new IllegalArgumentException("Book with id " + bookId + " does not exist"));

        UserEntity user = null;
        if (userId != null && userId > 0 && userRepository != null) {
            user = userRepository.findById(userId).orElse(null);
        }

        String author = (user != null) ? user.getUsername() : "Anonymous";
        CommentEntity comment = new CommentEntity(book, user, author, text.trim());
        return commentRepository.save(comment);
    }

    public Page<Comment> listComments(long bookId, String author, Instant since, PageRequest request) {
        if (bookId <= 0) {
            throw new IllegalArgumentException("Book ID must be greater than 0: " + bookId);
        }
        if (request == null) {
            throw new IllegalArgumentException("PageRequest cannot be null");
        }
        if (request.getPage() < 0) {
            throw new IllegalArgumentException("Parameter 'page' cannot be negative");
        }
        if (request.getSize() <= 0) {
            throw new IllegalArgumentException("Parameter 'size' must be greater than 0");
        }

        if (commentRepository != null) {
            var springPageable = org.springframework.data.domain.PageRequest.of(request.getPage(), request.getSize(), Sort.by("id").descending());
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

        if (repo != null) {
            return repo.list(bookId, author, since, request);
        }

        return new Page<>(List.of(), request, 0);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void delete(long bookId, long commentId) {
        if (bookId <= 0) {
            throw new InvalidCommentDeleteException("Book ID must be greater than 0: " + bookId);
        }
        if (commentId <= 0) {
            throw new InvalidCommentDeleteException("Comment ID must be greater than 0: " + commentId);
        }
        if (repo != null) {
            repo.delete(bookId, commentId);
        } else if (commentRepository != null) {
            CommentEntity comment = commentRepository.findById(commentId).orElse(null);
            if (comment != null && comment.getBook() != null && comment.getBook().getId().equals(bookId)) {
                commentRepository.delete(comment);
            }
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void delete(Long id) {
        if (id == null || id <= 0) {
            throw new InvalidCommentDeleteException("Comment ID must be greater than 0: " + id);
        }
        if (commentRepository != null) {
            commentRepository.deleteById(id);
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void delete(long bookId, long commentId, Instant createdAt) {
        if (bookId <= 0) {
            throw new InvalidCommentDeleteException("Book ID must be greater than 0: " + bookId);
        }
        if (commentId <= 0) {
            throw new InvalidCommentDeleteException("Comment ID must be greater than 0: " + commentId);
        }
        if (createdAt == null) {
            throw new InvalidCommentDeleteException("CreatedAt is required");
        }
        if (Duration.between(createdAt, Instant.now()).toHours() >= 24 || createdAt.isBefore(Instant.now().minus(Duration.ofHours(24)))) {
            throw new CommentTooOldException("Коментар створено більше ніж 24 години тому і не може бути видалений");
        }
        if (repo != null) {
            repo.delete(bookId, commentId);
        } else if (commentRepository != null) {
            delete(bookId, commentId);
        }
    }

    public void validateCommentText(String text) {
        if (text == null || text.isBlank()) {
            throw new InvalidCommentTextException("Field 'text' is required and cannot be blank");
        }
        if (text.length() > 500) {
            throw new InvalidCommentTextException("Текст коментаря перевищує ліміт у 500 символів (довжина: " + text.length() + ")");
        }
        if (text.toLowerCase().contains("spam") || text.toLowerCase().contains("buy now")) {
            throw new InvalidCommentTextException("Коментар містить заборонені спам-фрази");
        }
    }

    private void validateComment(long bookId, String author, String text) {
        if (bookId <= 0) {
            throw new IllegalArgumentException("Book ID must be greater than 0: " + bookId);
        }
        if (author == null || author.isBlank()) {
            throw new IllegalArgumentException("Field 'author' is required and cannot be blank");
        }
        validateCommentText(text);
    }
}
