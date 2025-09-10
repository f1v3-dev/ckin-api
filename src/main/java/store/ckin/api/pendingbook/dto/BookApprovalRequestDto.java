package store.ckin.api.pendingbook.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import store.ckin.api.pendingbook.entity.PendingStatus;

import javax.validation.constraints.NotNull;

/**
 * 관리자의 책 등록 승인/거절 요청 DTO
 *
 * @author Seungjo, Jeong
 */
@Getter
@Setter
@NoArgsConstructor
public class BookApprovalRequestDto {

    @NotNull(message = "PendingBook ID는 필수입니다")
    private Long pendingBookId;

    @NotNull(message = "승인 상태는 필수입니다")
    private PendingStatus status;

    private String rejectionReason;
}
