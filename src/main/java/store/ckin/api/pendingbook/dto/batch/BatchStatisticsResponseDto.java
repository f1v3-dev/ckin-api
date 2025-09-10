package store.ckin.api.pendingbook.dto.batch;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 배치 처리 통계 응답 DTO
 *
 * @author Seungjo, Jeong
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class BatchStatisticsResponseDto {
    private String statistics;
}
