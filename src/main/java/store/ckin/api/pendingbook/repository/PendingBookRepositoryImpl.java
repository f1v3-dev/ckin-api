package store.ckin.api.pendingbook.repository;

import org.springframework.data.jpa.repository.support.QuerydslRepositorySupport;
import store.ckin.api.common.domain.PageInfo;
import store.ckin.api.common.dto.PagedResponse;
import store.ckin.api.pendingbook.entity.PendingBook;
import store.ckin.api.pendingbook.entity.PendingStatus;
import store.ckin.api.pendingbook.entity.QPendingBook;

import javax.persistence.EntityManager;
import java.util.List;
import java.util.Optional;

/**
 * PendingBook Repository 구현체
 *
 * @author Seungjo, Jeong
 */
public class PendingBookRepositoryImpl extends QuerydslRepositorySupport implements PendingBookRepositoryCustom {


    public PendingBookRepositoryImpl(EntityManager entityManager) {
        super(PendingBook.class);
    }

    @Override
    public PagedResponse<List<PendingBook>> findByStatus(PendingStatus status, int page, int size) {
        QPendingBook pendingBook = QPendingBook.pendingBook;

        // 페이징을 위한 offset 계산
        long offset = (long) page * size;

        // 데이터 조회
        List<PendingBook> pendingBooks = from(pendingBook)
                .where(pendingBook.status.eq(status))
                .orderBy(pendingBook.createdAt.desc())
                .offset(offset)
                .limit(size)
                .fetch();

        // 전체 개수 조회
        Long total = Optional.ofNullable(
                from(pendingBook)
                .where(pendingBook.status.eq(status))
                .select(pendingBook.count())
                .fetchOne())
                .orElse(0L);

        int totalValue = total.intValue();
        PageInfo pageInfo = new PageInfo(page, size, totalValue, totalValue == 0 ? 0 : (totalValue - 1) / size + 1);

        return new PagedResponse<>(pendingBooks, pageInfo);
    }
}
