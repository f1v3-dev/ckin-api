package store.ckin.api.pendingbook.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import store.ckin.api.pendingbook.dto.BookRegistrationRequestDto;
import store.ckin.api.pendingbook.entity.PendingBook;
import store.ckin.api.pendingbook.entity.PendingStatus;
import store.ckin.api.pendingbook.repository.PendingBookRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 배치 성능 테스트를 위한 테스트 데이터 생성 서비스
 *
 * @author Seungjo, Jeong
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BatchTestDataService {

    private final PendingBookService pendingBookService;
    private final PendingBookRepository pendingBookRepository;
    private final DataSource dataSource;
    private final Random random = new Random();

    /**
     * 대량의 테스트 PendingBook 데이터 생성 (JDBC Batch 방식)
     */
    @Transactional
    public int generateTestPendingBooks(int count) {
        log.info("{}개의 테스트 PendingBook 데이터 생성 시작 (JDBC Batch 방식)", count);

        // 배치 크기 설정 (1000건씩 처리)
        int batchSize = 1000;
        int totalCreated = 0;

        for (int i = 0; i < count; i += batchSize) {
            int currentBatchSize = Math.min(batchSize, count - i);
            List<PendingBookData> batchData = generateBatchData(i + 1, currentBatchSize);

            int created = insertBatchData(batchData);
            totalCreated += created;

            if (i % 10000 == 0) {
                log.info("진행률: {}/{} ({}%)", totalCreated, count,
                        String.format("%.1f", (double) totalCreated / count * 100));
            }
        }

        log.info("{}개의 테스트 PendingBook 데이터 생성 완료 (JDBC Batch 방식)", totalCreated);
        return totalCreated;
    }

    /**
     * 배치 데이터 생성
     */
    private List<PendingBookData> generateBatchData(int startIndex, int batchSize) {
        List<PendingBookData> batchData = new ArrayList<>();

        for (int i = 0; i < batchSize; i++) {
            int index = startIndex + i;

            PendingBookData data = new PendingBookData();
            data.isbn = "978-" + String.format("%010d", random.nextInt(1000000000));
            data.title = "테스트 책 제목 " + index;
            data.description = "테스트 책 설명입니다. 이 책은 성능 테스트를 위해 생성된 " + index + "번째 책입니다. " +
                    "더 긴 설명을 위해 추가 텍스트를 넣었습니다. 실제 운영 환경에서는 더 긴 설명이 들어갈 수 있습니다.";
            data.publisher = "테스트 출판사 " + (index % 10 + 1);
            data.bookPublishedDate = LocalDate.now().minusDays(random.nextInt(365));
            data.sellerId = (long) (index % 100 + 1);

            // 랜덤한 가격 정보 설정
            int basePrice = 5000 + random.nextInt(45000);
            int discountRate = random.nextInt(31);
            int salePrice = basePrice * (100 - discountRate) / 100;
            int stock = 1 + random.nextInt(100);

            data.stock = stock;
            data.regularPrice = basePrice;
            data.discountRate = discountRate;
            data.salePrice = salePrice;
            data.status = "PENDING";
            data.createdAt = LocalDateTime.now();
            data.updatedAt = LocalDateTime.now();

            batchData.add(data);
        }

        return batchData;
    }

    /**
     * JDBC Batch Insert로 데이터 삽입
     */
    private int insertBatchData(List<PendingBookData> batchData) {
        String sql = "INSERT INTO PendingBook (" +
                "isbn, title, description, publisher, published_date, " +
                "status, stock, regular_price, discount_rate, sale_price, " +
                "seller_id, created_at, updated_at" +
                ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection connection = dataSource.getConnection();
             PreparedStatement pstmt = connection.prepareStatement(sql)) {

            connection.setAutoCommit(false);

            for (PendingBookData data : batchData) {
                pstmt.setString(1, data.isbn);
                pstmt.setString(2, data.title);
                pstmt.setString(3, data.description);
                pstmt.setString(4, data.publisher);
                pstmt.setDate(5, Date.valueOf(data.bookPublishedDate));
                pstmt.setString(6, data.status);
                pstmt.setInt(7, data.stock);
                pstmt.setInt(8, data.regularPrice);
                pstmt.setInt(9, data.discountRate);
                pstmt.setInt(10, data.salePrice);
                pstmt.setLong(11, data.sellerId);
                pstmt.setObject(12, data.createdAt);
                pstmt.setObject(13, data.updatedAt);

                pstmt.addBatch();
            }

            int[] results = pstmt.executeBatch();
            connection.commit();

            return results.length;

        } catch (SQLException e) {
            log.error("JDBC Batch Insert 중 오류 발생", e);
            throw new RuntimeException("Batch Insert 실패", e);
        }
    }

    /**
     * JPA 방식 더미 데이터 생성 (비교용)
     */
    @Transactional
    public int generateTestPendingBooksUsingJPA(int count) {

        if (true) {
            return 0;
        }

        log.info("{}개의 테스트 PendingBook 데이터 생성 시작 (JPA 방식)", count);

        int createdCount = 0;
        for (int i = 1; i <= count; i++) {
            try {
                BookRegistrationRequestDto request = new BookRegistrationRequestDto();
                request.setIsbn("978-" + String.format("%010d", random.nextInt(1000000000)));
                request.setTitle("테스트 책 제목 " + i);
                request.setDescription("테스트 책 설명입니다. 이 책은 성능 테스트를 위해 생성된 " + i + "번째 책입니다. " +
                        "더 긴 설명을 위해 추가 텍스트를 넣었습니다. 실제 운영 환경에서는 더 긴 설명이 들어갈 수 있습니다.");
                request.setPublisher("테스트 출판사 " + (i % 10 + 1));
                request.setBookPublishedDate(LocalDate.now().minusDays(random.nextInt(365)));
                request.setSellerId((long) (i % 100 + 1));

                // 랜덤한 가격 정보 설정
                int basePrice = 5000 + random.nextInt(45000);
                int discountRate = random.nextInt(31);
                int salePrice = basePrice * (100 - discountRate) / 100;
                int stock = 1 + random.nextInt(100);

                request.setStock(stock);
                request.setRegularPrice(basePrice);
                request.setDiscountRate(discountRate);
                request.setSalePrice(salePrice);

                // PendingBookService를 통해 등록 (실제 비즈니스 로직 사용)
                pendingBookService.requestBookRegistration(request);
                createdCount++;
            } catch (Exception e) {
                log.error("PendingBook 생성 실패: {}", e.getMessage());
            }
        }

        log.info("{}개의 테스트 PendingBook 데이터 생성 완료 (JPA 방식)", createdCount);
        return createdCount;
    }

    /**
     * 모든 PENDING 상태의 책들을 APPROVED로 일괄 승인
     */
    @Transactional
    public int approveAllPendingBooks() {
        List<PendingBook> pendingBooks = pendingBookRepository.findByStatus(PendingStatus.PENDING);

        if (pendingBooks.isEmpty()) {
            log.info("승인할 PENDING 상태의 책이 없습니다.");
            return 0;
        }

        log.info("{}개의 PENDING 상태 책들을 승인 처리합니다.", pendingBooks.size());

        for (PendingBook book : pendingBooks) {
            book.approve();
        }

        pendingBookRepository.saveAll(pendingBooks);

        log.info("{}개의 책 승인 처리 완료", pendingBooks.size());
        return pendingBooks.size();
    }

    /**
     * 성능 측정을 위한 벤치마크 실행
     */
    @Transactional
    public void runPerformanceBenchmark(int testDataCount) {
        log.info("=== 성능 벤치마크 시작 ===");
        log.info("테스트 데이터 개수: {}", testDataCount);

        // 1. 테스트 데이터 생성
        long startTime = System.currentTimeMillis();
        int createdCount = generateTestPendingBooks(testDataCount);
        long createTime = System.currentTimeMillis() - startTime;

        log.info("데이터 생성 완료: {}개 생성, 소요시간: {}ms", createdCount, createTime);

        // 2. 모든 데이터 승인 처리
        startTime = System.currentTimeMillis();
        int approvedCount = approveAllPendingBooks();
        long approveTime = System.currentTimeMillis() - startTime;

        log.info("승인 처리 완료: {}개 승인, 소요시간: {}ms", approvedCount, approveTime);

        log.info("=== 성능 벤치마크 완료 ===");
        log.info("총 소요시간: {}ms", createTime + approveTime);
        log.info("평균 처리 시간(생성): {}ms/건", createdCount > 0 ? (double) createTime / createdCount : 0);
        log.info("평균 처리 시간(승인): {}ms/건", approvedCount > 0 ? (double) approveTime / approvedCount : 0);
    }

    /**
     * 테스트 데이터 정리 (모든 PendingBook 삭제)
     */
    @Transactional
    public int cleanupTestData() {
//        List<PendingBook> allPendingBooks = pendingBookRepository.findAll();
//        int count = allPendingBooks.size();

        pendingBookRepository.deleteAllPendingBooks();

//        log.info("{}개의 PendingBook 테스트 데이터 정리 완료", count);
        return 0;
    }

    /**
     * 현재 PendingBook 상태별 개수 조회
     */
    public Map<String, Long> getPendingBookStatusCount() {
        Map<String, Long> statusCount = new HashMap<>();

        statusCount.put("PENDING", pendingBookRepository.countByStatus(PendingStatus.PENDING));
        statusCount.put("APPROVED", pendingBookRepository.countByStatus(PendingStatus.APPROVED));
        statusCount.put("REJECTED", pendingBookRepository.countByStatus(PendingStatus.REJECTED));
        statusCount.put("TOTAL", pendingBookRepository.count());

        return statusCount;
    }

    /**
     * 내부 데이터 클래스
     */
    private static class PendingBookData {
        String isbn;
        String title;
        String description;
        String publisher;
        LocalDate bookPublishedDate;
        String status;
        Integer stock;
        Integer regularPrice;
        Integer discountRate;
        Integer salePrice;
        Long sellerId;
        LocalDateTime createdAt;
        LocalDateTime updatedAt;
    }
}
