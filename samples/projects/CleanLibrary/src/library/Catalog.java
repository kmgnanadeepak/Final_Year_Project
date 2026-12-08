package library;

import java.util.List;

public record Catalog(List<Book> books) {
    public Catalog {
        books = List.copyOf(books);
    }
}
