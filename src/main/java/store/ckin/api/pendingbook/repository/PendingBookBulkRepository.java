package store.ckin.api.pendingbook.repository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import store.ckin.api.pendingbook.entity.PendingBook;

import javax.sql.DataSource;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.List;

/**
 * PendingBook 대량 처리를 위한 JDBC 기반 Repository
 * PreparedStatement와 Statement 성능 비교용
 *
 * @author Seungjo, Jeong
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class PendingBookBulkRepository {

    private final DataSource dataSource;

    /**
     * PreparedStatement를 사용한 배치 insert
     */
    public int bulkInsertUsingPreparedStatement(List<PendingBook> pendingBooks) {
        if (pendingBooks.isEmpty()) {
            return 0;
        }

        String sql = "INSERT INTO Book (" +
                "book_isbn, book_title, book_description, book_publisher, " +
                "book_publication_date, book_packaging, book_state, book_stock, " +
                "book_regular_price, book_discount_rate, book_sale_price, " +
                "book_review_rate, modification_time" +
                ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection connection = dataSource.getConnection();
             PreparedStatement pstmt = connection.prepareStatement(sql)) {

            connection.setAutoCommit(false);

            for (PendingBook pendingBook : pendingBooks) {
                pstmt.setString(1, pendingBook.getIsbn());
                pstmt.setString(2, pendingBook.getTitle());
                pstmt.setString(3, pendingBook.getDescription());
                pstmt.setString(4, pendingBook.getPublisher());
                pstmt.setDate(5, Date.valueOf(pendingBook.getPublishedDate()));
                pstmt.setBoolean(6, false); // packaging 기본값
                pstmt.setString(7, "ON_SALE"); // state 기본값
                pstmt.setInt(8, pendingBook.getStock());
                pstmt.setInt(9, pendingBook.getRegularPrice());
                pstmt.setInt(10, pendingBook.getDiscountRate());
                pstmt.setInt(11, pendingBook.getSalePrice());
                pstmt.setString(12, "0"); // 기본 리뷰 점수
                pstmt.setObject(13, LocalDateTime.now());

                pstmt.addBatch();
            }

            int[] results = pstmt.executeBatch();
            connection.commit();

            log.info("PreparedStatement로 {} 건 bulk insert 완료", results.length);
            return results.length;

        } catch (SQLException e) {
            log.error("PreparedStatement bulk insert 중 오류 발생", e);
            throw new RuntimeException("PreparedStatement bulk insert 실패", e);
        }
    }

    /**
     * Statement를 사용한 배치 insert (성능 비교용)
     */
    public int bulkInsertUsingStatement(List<PendingBook> pendingBooks) {
        if (pendingBooks.isEmpty()) {
            return 0;
        }

        try (Connection connection = dataSource.getConnection();
             Statement stmt = connection.createStatement()) {

            connection.setAutoCommit(false);

            for (PendingBook pendingBook : pendingBooks) {
                String sql = String.format(
                        "INSERT INTO Book (" +
                                "book_isbn, book_title, book_description, book_publisher, " +
                                "book_publication_date, book_packaging, book_state, book_stock, " +
                                "book_regular_price, book_discount_rate, book_sale_price, " +
                                "book_review_rate, modification_time" +
                                ") VALUES ('%s', '%s', '%s', '%s', '%s', %b, '%s', %d, %d, %d, %d, '%s', '%s')",
                        pendingBook.getIsbn().replace("'", "''"),
                        pendingBook.getTitle().replace("'", "''"),
                        pendingBook.getDescription().replace("'", "''"),
                        pendingBook.getPublisher().replace("'", "''"),
                        pendingBook.getPublishedDate(),
                        false,
                        "ON_SALE",
                        0,
                        10000,
                        0,
                        10000,
                        "0",
                        LocalDateTime.now()
                );

                stmt.addBatch(sql);
            }

            int[] results = stmt.executeBatch();
            connection.commit();

            log.info("Statement로 {} 건 bulk insert 완료", results.length);
            return results.length;

        } catch (SQLException e) {
            log.error("Statement bulk insert 중 오류 발생", e);
            throw new RuntimeException("Statement bulk insert 실패", e);
        }
    }

    /**
     * 처리 완료된 PendingBook들 삭제
     */
    public void bulkDeletePendingBooks(List<PendingBook> processedBooks) {
        if (processedBooks.isEmpty()) {
            return;
        }

        String sql = "DELETE FROM PendingBook WHERE id = ?";

        try (Connection connection = dataSource.getConnection();
             PreparedStatement pstmt = connection.prepareStatement(sql)) {

            connection.setAutoCommit(false);

            for (PendingBook book : processedBooks) {
                pstmt.setLong(1, book.getId());
                pstmt.addBatch();
            }

            pstmt.executeBatch();
            connection.commit();

            log.info("처리 완료된 {} 건의 PendingBook 삭제 완료", processedBooks.size());

        } catch (SQLException e) {
            log.error("PendingBook 삭제 중 오류 발생", e);
            throw new RuntimeException("PendingBook 삭제 실패", e);
        }
    }
}
