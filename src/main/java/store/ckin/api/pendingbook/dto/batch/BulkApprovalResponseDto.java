package store.ckin.api.pendingbook.dto.batch;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 일괄 승인 처리 응답 DTO
 *
 * @author Seungjo, Jeong
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class BulkApprovalResponseDto {
    private int approvedCount;
    private long processingTimeMs;
}
