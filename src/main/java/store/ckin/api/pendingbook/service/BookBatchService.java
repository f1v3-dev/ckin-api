package store.ckin.api.pendingbook.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import store.ckin.api.book.entity.Book;
import store.ckin.api.book.repository.BookRepository;
import store.ckin.api.pendingbook.entity.PendingBook;
import store.ckin.api.pendingbook.repository.PendingBookRepository;
import store.ckin.api.pendingbook.repository.PendingBookBulkRepository;

import java.util.List;
import java.util.stream.Collectors;

/**
 * JDBC PreparedStatement를 사용한 배치 처리 서비스
 * rewriteBatchedStatement, useServerPrepStmts 성능 테스트용
 *
 * @author Seungjo, Jeong
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BookBatchService {

    private final PendingBookRepository pendingBookRepository;
    private final PendingBookBulkRepository pendingBookBulkRepository;
    private final BookRepository bookRepository;
    private final JdbcTemplate jdbcTemplate;

    @Transactional
    public int processBatchBookRegistrationUsingJPA() {
        List<PendingBook> approvedBooks = pendingBookRepository.findApprovedBooksForBatch();

        if (approvedBooks.isEmpty()) {
            log.info("처리할 승인된 책이 없습니다.");
            return 0;
        }

        log.info("JPA 배치 처리 시작: {} 건의 책을 등록합니다.", approvedBooks.size());
        long startTime = System.currentTimeMillis();

        // PendingBook을 Book으로 변환하여 저장
        List<Book> books = approvedBooks.stream()
                .map(this::convertToBook)
                .collect(Collectors.toList());

        bookRepository.saveAll(books);
        int processedCount = books.size();

        long endTime = System.currentTimeMillis();
        log.info("JPA 배치 처리 완료: {} 건 처리, 소요시간: {}ms", processedCount, (endTime - startTime));

        return processedCount;
    }

    /**
     * PendingBook을 Book으로 변환하는 헬퍼 메서드
     */
    private Book convertToBook(PendingBook pendingBook) {
        return Book.builder()
                .bookIsbn(pendingBook.getIsbn())
                .bookTitle(pendingBook.getTitle())
                .bookDescription(pendingBook.getDescription())
                .bookPublisher(pendingBook.getPublisher())
                .bookPublicationDate(pendingBook.getPublishedDate())
                .bookPackaging(false) // 기본값
                .bookState("ON_SALE") // 기본값
                .bookStock(pendingBook.getStock() != null ? pendingBook.getStock() : 0)
                .bookRegularPrice(pendingBook.getRegularPrice() != null ? pendingBook.getRegularPrice() : 10000)
                .bookDiscountRate(pendingBook.getDiscountRate() != null ? pendingBook.getDiscountRate() : 0)
                .bookSalePrice(pendingBook.getSalePrice() != null ? pendingBook.getSalePrice() : 10000)
                .bookReviewRate("0") // 기본값
                .build();
    }

    /**
     * 승인된 PendingBook들을 Book 테이블로 일괄 등록
     */
    @Transactional
    public int processBatchBookRegistrationUsingPreparedStatement() {
        List<PendingBook> approvedBooks = pendingBookRepository.findApprovedBooksForBatch();

        if (approvedBooks.isEmpty()) {
            log.info("처리할 승인된 책이 없습니다.");
            return 0;
        }

        log.info("배치 처리 시작: {} 건의 책을 등록합니다.", approvedBooks.size());
        long startTime = System.currentTimeMillis();

        // PendingBookBulkRepository를 사용하여 bulk insert 처리
        int processedCount = pendingBookBulkRepository.bulkInsertUsingPreparedStatement(approvedBooks);

        long endTime = System.currentTimeMillis();
        log.info("배치 처리 완료: {} 건 처리, 소요시간: {}ms", processedCount, (endTime - startTime));

        return processedCount;
    }

    /**
     * Statement를 사용한 배치 처리 (성능 비교용)
     */
    @Transactional
    public int processBatchBookRegistrationUsingStatement() {
        List<PendingBook> approvedBooks = pendingBookRepository.findApprovedBooksForBatch();

        if (approvedBooks.isEmpty()) {
            log.info("처리할 승인된 책이 없습니다.");
            return 0;
        }

        log.info("Statement 배치 처리 시작: {} 건의 책을 등록합니다.", approvedBooks.size());
        long startTime = System.currentTimeMillis();

        // Statement를 사용하여 bulk insert 처리
        int processedCount = pendingBookBulkRepository.bulkInsertUsingStatement(approvedBooks);

        long endTime = System.currentTimeMillis();
        log.info("Statement 배치 처리 완료: {} 건 처리, 소요시간: {}ms", processedCount, (endTime - startTime));

        return processedCount;
    }

    /**
     * 배치 처리 통계 조회
     */
    public String getBatchStatistics() {
        Integer approvedCount = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM PendingBook WHERE status = 'APPROVED'", Integer.class);
        Integer totalBooksCount = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM Book", Integer.class);

        return String.format("승인 대기 중: %d건, 총 등록된 책: %d건",
                           approvedCount != null ? approvedCount : 0,
                           totalBooksCount != null ? totalBooksCount : 0);
    }
}
