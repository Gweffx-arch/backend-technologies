package com.example.catalog.batch;

import com.example.catalog.entity.Author;
import com.example.catalog.entity.Book;
import com.example.catalog.entity.Category;
import com.example.catalog.exception.InvalidCatalogRowException;
import com.example.catalog.repository.AuthorRepository;
import com.example.catalog.repository.BookRepository;
import com.example.catalog.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class CatalogRowProcessor implements ItemProcessor<CatalogCsvRow, Book> {

    private final BookRepository bookRepository;
    private final AuthorRepository authorRepository;
    private final CategoryRepository categoryRepository;

    @Override
    public Book process(CatalogCsvRow row) {
        validate(row);

        String sku = row.getSku().trim();
        String title = row.getTitle().trim();
        BigDecimal price = parsePrice(row.getPrice());
        int stock = parseStock(row.getStock());

        Author author = resolveAuthor(row.getAuthorName());
        Category category = resolveCategory(row.getCategoryCode());

        Optional<Book> existingOpt = bookRepository.findBySku(sku);
        if (existingOpt.isEmpty()) {
            return Book.builder()
                    .sku(sku)
                    .title(title)
                    .price(price)
                    .stock(stock)
                    .author(author)
                    .category(category)
                    .build();
        }

        Book existing = existingOpt.get();
        boolean changed = !Objects.equals(existing.getTitle(), title)
                || existing.getPrice().compareTo(price) != 0
                || !Objects.equals(existing.getStock(), stock)
                || !Objects.equals(existing.getAuthor() != null ? existing.getAuthor().getId() : null,
                author != null ? author.getId() : null)
                || !Objects.equals(existing.getCategory() != null ? existing.getCategory().getId() : null,
                category != null ? category.getId() : null);

        if (!changed) {
            return null; // езмінений запис фільтрується (filterCount)
        }

        existing.setTitle(title);
        existing.setPrice(price);
        existing.setStock(stock);
        existing.setAuthor(author);
        existing.setCategory(category);
        return existing;
    }

    private void validate(CatalogCsvRow row) {
        if (row.getSku() == null || row.getSku().isBlank()) {
            throw new InvalidCatalogRowException("SKU must not be blank");
        }
        if (row.getTitle() == null || row.getTitle().isBlank()) {
            throw new InvalidCatalogRowException("Title must not be blank for SKU=" + row.getSku());
        }
    }

    private BigDecimal parsePrice(String rawPrice) {
        try {
            BigDecimal val = new BigDecimal(rawPrice.trim());
            if (val.compareTo(BigDecimal.ZERO) <= 0) {
                throw new InvalidCatalogRowException("Price must be positive: " + rawPrice);
            }
            return val;
        } catch (Exception e) {
            throw new InvalidCatalogRowException("Invalid price value: '" + rawPrice + "'");
        }
    }

    private int parseStock(String rawStock) {
        try {
            int val = Integer.parseInt(rawStock.trim());
            if (val < 0) {
                throw new InvalidCatalogRowException("Stock cannot be negative: " + rawStock);
            }
            return val;
        } catch (Exception e) {
            throw new InvalidCatalogRowException("Invalid stock value: '" + rawStock + "'");
        }
    }

    private Author resolveAuthor(String authorName) {
        if (authorName == null || authorName.isBlank()) {
            return null;
        }
        String clean = authorName.trim();
        return authorRepository.findByFullNameIgnoreCase(clean)
                .orElseGet(() -> authorRepository.save(Author.builder().fullName(clean).build()));
    }

    private Category resolveCategory(String categoryCode) {
        if (categoryCode == null || categoryCode.isBlank()) {
            return null;
        }
        String clean = categoryCode.trim().toUpperCase();
        return categoryRepository.findByCodeIgnoreCase(clean)
                .orElseGet(() -> categoryRepository.save(Category.builder().code(clean).title(clean).build()));
    }
}