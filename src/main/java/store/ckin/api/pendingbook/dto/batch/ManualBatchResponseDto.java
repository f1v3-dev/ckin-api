package store.ckin.api.pendingbook.dto.batch;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 수동 배치 처리 실행 응답 DTO
 *
 * @author Seungjo, Jeong
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class ManualBatchResponseDto {
    private int processedCount;
    private long processingTimeMs;
    private String beforeStats;
    private String afterStats;
}
