package store.ckin.api.pendingbook.repository;

import store.ckin.api.common.dto.PagedResponse;
import store.ckin.api.pendingbook.entity.PendingBook;
import store.ckin.api.pendingbook.entity.PendingStatus;

import java.util.List;

/**
 * PendingBook Custom Repository Interface
 *
 * @author Seungjo, Jeong
 */
public interface PendingBookRepositoryCustom {

    /**
     * 상태별로 PendingBook을 페이징하여 조회
     */
    PagedResponse<List<PendingBook>> findByStatus(PendingStatus status, int page, int size);
}
