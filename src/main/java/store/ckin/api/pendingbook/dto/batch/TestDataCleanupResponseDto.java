package store.ckin.api.pendingbook.dto.batch;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 테스트 데이터 정리 응답 DTO
 *
 * @author Seungjo, Jeong
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class TestDataCleanupResponseDto {
    private int deletedCount;
    private String message;
}
