package store.ckin.api.pendingbook.dto.batch;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 성능 벤치마크 응답 DTO
 *
 * @author Seungjo, Jeong
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class BenchmarkResponseDto {
    private String message;
    private int testDataCount;
}
