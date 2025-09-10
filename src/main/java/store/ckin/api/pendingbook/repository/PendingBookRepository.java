package store.ckin.api.pendingbook.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import store.ckin.api.pendingbook.entity.PendingBook;
import store.ckin.api.pendingbook.entity.PendingStatus;

import java.util.List;

/**
 * PendingBook Repository
 *
 * @author Seungjo, Jeong
 */
public interface PendingBookRepository extends JpaRepository<PendingBook, Long>, PendingBookRepositoryCustom {

    @Modifying
    @Query("DELETE FROM PendingBook p")
    void deleteAllPendingBooks();

    /**
     * 상태별로 PendingBook 조회
     */
    List<PendingBook> findByStatus(PendingStatus status);

    /**
     * 승인된 PendingBook들을 생성 순서대로 조회 (배치 처리용)
     */
    @Query("SELECT p FROM PendingBook p WHERE p.status = 'APPROVED' ORDER BY p.createdAt ASC")
    List<PendingBook> findApprovedBooksForBatch();

    /**
     * 판매자별 PendingBook 조회
     */
    List<PendingBook> findBySellerId(Long sellerId);

    /**
     * 상태별 PendingBook 개수 조회
     */
    long countByStatus(PendingStatus status);
}
