package kz.iitu.springlab.catalog;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import org.springframework.cache.annotation.*;

@Service
public class BookService {

    private final BookRepository repository;

    public BookService(BookRepository repository) {
        this.repository = repository;
    }

    public List<Book> findAll(String author) {
        if (author == null) {
            return repository.findAll();
        }

        return repository.findAll().stream()
                .filter(book -> book.author().contains(author))
                .toList();
    }

    @Cacheable(cacheNames = "books", key = "#id", unless = "#result == null")
    public Optional<Book> byId(long id) {
        return repository.findById(id);
    }

    @CacheEvict(cacheNames = "books", key = "#result.id()")
    public Book create(Book book) {
        return repository.save(book);
    }

    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN') or hasAuthority('SCOPE_books:write')")
    @CacheEvict(cacheNames = "books", key = "#id")
    public boolean delete(long id) {
        return repository.deleteById(id);
    }
}
