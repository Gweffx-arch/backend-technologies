package com.example.catalog.audit;

import com.example.catalog.entity.Book;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.RevisionType;
import org.hibernate.envers.query.AuditEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BookHistoryService {

    private final EntityManager entityManager;

    @Transactional(readOnly = true)
    @SuppressWarnings("unchecked")
    public List<BookRevisionDto> getBookHistory(Long bookId) {
        AuditReader reader = AuditReaderFactory.get(entityManager);
        List<Object[]> results = reader.createQuery()
                .forRevisionsOfEntity(Book.class, false, true)
                .add(AuditEntity.id().eq(bookId))
                .addOrder(AuditEntity.revisionNumber().asc())
                .getResultList();

        return results.stream().map(row -> {
            Book snapshot = (Book) row[0];
            AuditRevision rev = (AuditRevision) row[1];
            RevisionType revType = (RevisionType) row[2];
            return new BookRevisionDto(
                    rev.getId(),
                    revType.name(),
                    Instant.ofEpochMilli(rev.getTimestamp()),
                    rev.getChangedBy(),
                    snapshot.getId(),
                    snapshot.getSku(),
                    snapshot.getTitle(),
                    snapshot.getPrice()
            );
        }).toList();
    }
}