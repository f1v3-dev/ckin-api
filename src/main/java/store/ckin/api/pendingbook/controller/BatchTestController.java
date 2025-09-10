package store.ckin.api.pendingbook.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import store.ckin.api.pendingbook.service.BatchTestDataService;

import java.util.HashMap;
import java.util.Map;

/**
 * 배치 성능 테스트를 위한 더미 데이터 생성 API 컨트롤러
 *
 * @author Seungjo, Jeong
 */
@Slf4j
@RestController
@RequestMapping("/api/batch-test")
@RequiredArgsConstructor
public class BatchTestController {

    private final BatchTestDataService batchTestDataService;

    /**
     * 원하는 개수만큼 더미 PendingBook 데이터 생성
     *
     * @param count 생성할 데이터 개수
     * @return 생성된 데이터 개수와 소요 시간
     */
    @PostMapping("/generate/{count}")
    public ResponseEntity<Map<String, Object>> generateTestData(@PathVariable int count) {
        log.info("더미 데이터 생성 요청: {}개", count);

        long startTime = System.currentTimeMillis();
        int createdCount = batchTestDataService.generateTestPendingBooks(count);
        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("requestedCount", count);
        response.put("createdCount", createdCount);
        response.put("durationMs", duration);
        response.put("message", String.format("%d개의 더미 데이터가 생성되었습니다. (소요시간: %dms)", createdCount, duration));

        log.info("더미 데이터 생성 완료: {}개 생성, 소요시간: {}ms", createdCount, duration);
        return ResponseEntity.ok(response);
    }

    /**
     * PENDING 상태의 모든 책을 APPROVED로 일괄 승인
     *
     * @return 승인된 데이터 개수와 소요 시간
     */
    @PostMapping("/approve-all")
    public ResponseEntity<Map<String, Object>> approveAllPendingBooks() {
        log.info("모든 PENDING 상태 책 승인 요청");

        long startTime = System.currentTimeMillis();
        int approvedCount = batchTestDataService.approveAllPendingBooks();
        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("approvedCount", approvedCount);
        response.put("durationMs", duration);
        response.put("message", String.format("%d개의 책이 승인되었습니다. (소요시간: %dms)", approvedCount, duration));

        log.info("일괄 승인 완료: {}개 승인, 소요시간: {}ms", approvedCount, duration);
        return ResponseEntity.ok(response);
    }

    /**
     * 성능 벤치마크 실행 (데이터 생성 + 승인 프로세스)
     *
     * @param count 테스트할 데이터 개수
     * @return 벤치마크 결과
     */
    @PostMapping("/benchmark/{count}")
    public ResponseEntity<Map<String, Object>> runBenchmark(@PathVariable int count) {
        log.info("성능 벤치마크 실행 요청: {}개", count);

        if (count <= 0 || count > 1000000) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "데이터 개수는 1개 이상 1,000,000개 이하여야 합니다.");
            return ResponseEntity.badRequest().body(errorResponse);
        }

        long totalStartTime = System.currentTimeMillis();

        try {
            batchTestDataService.runPerformanceBenchmark(count);

            long totalEndTime = System.currentTimeMillis();
            long totalDuration = totalEndTime - totalStartTime;

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("testDataCount", count);
            response.put("totalDurationMs", totalDuration);
            response.put("message", String.format("벤치마크 완료: %d개 데이터 처리, 총 소요시간: %dms", count, totalDuration));

            log.info("성능 벤치마크 완료: {}개 처리, 총 소요시간: {}ms", count, totalDuration);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("벤치마크 실행 중 오류 발생", e);

            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "벤치마크 실행 중 오류가 발생했습니다: " + e.getMessage());
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    /**
     * 모든 테스트 데이터 정리 (삭제)
     *
     * @return 삭제된 데이터 개수
     */
    @DeleteMapping("/cleanup")
    public ResponseEntity<Map<String, Object>> cleanupTestData() {
        log.info("테스트 데이터 정리 요청");

        long startTime = System.currentTimeMillis();
        int deletedCount = batchTestDataService.cleanupTestData();
        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("deletedCount", deletedCount);
        response.put("durationMs", duration);
        response.put("message", String.format("%d개의 테스트 데이터가 삭제되었습니다. (소요시간: %dms)", deletedCount, duration));

        log.info("테스트 데이터 정리 완료: {}개 삭제, 소요시간: {}ms", deletedCount, duration);
        return ResponseEntity.ok(response);
    }

    /**
     * 현재 PendingBook 상태 조회
     *
     * @return 각 상태별 데이터 개수
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getTestDataStatus() {
        log.info("테스트 데이터 상태 조회 요청");

        Map<String, Long> statusCount = batchTestDataService.getPendingBookStatusCount();

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("statusCount", statusCount);
        response.put("message", "현재 PendingBook 상태별 개수 조회 완료");

        log.info("테스트 데이터 상태 조회 완료: {}", statusCount);
        return ResponseEntity.ok(response);
    }
}
