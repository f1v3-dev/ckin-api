package store.ckin.api.pendingbook.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import store.ckin.api.pendingbook.service.BatchTestDataService;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * MySQL 옵션별 대량 INSERT 성능 테스트 컨트롤러
 * rewriteBatchedStatements, useServerPrepStmts, cachePrepStmts 옵션 비교
 *
 * @author Seungjo, Jeong
 */
@Slf4j
@RestController
@RequestMapping("/api/mysql-performance")
@RequiredArgsConstructor
public class MySQLPerformanceController {

    private final BatchTestDataService batchTestDataService;

    @Value("${ckin.profile:unknown}")
    private String currentProfile;

    /**
     * 1. JPA INSERT 성능 테스트 (rewriteBatchedStatements 영향 확인)
     *
     * @param count 테스트할 데이터 개수
     * @return JPA INSERT 성능 결과
     */
    @PostMapping("/test-jpa-insert/{count}")
    public ResponseEntity<Map<String, Object>> testJpaInsert(@PathVariable int count) {
        log.info("JPA INSERT 성능 테스트 시작: {}건, Profile: {}", count, currentProfile);

        if (count <= 0 || count > 1000000) {
            return ResponseEntity.badRequest().body(createErrorResponse("데이터 개수는 1개 이상 1,000,000개 이하여야 합니다."));
        }

        // 기존 데이터 정리
        batchTestDataService.cleanupTestData();

        // JPA 방식으로 INSERT 성능 측정
        long startTime = System.currentTimeMillis();
        int createdCount = batchTestDataService.generateTestPendingBooksUsingJPA(count);
        long jpaInsertTime = System.currentTimeMillis() - startTime;

        Map<String, Object> response = createSuccessResponse();
        response.put("testType", "JPA INSERT");
        response.put("currentProfile", currentProfile);
        response.put("requestedCount", count);
        response.put("createdCount", createdCount);
        response.put("insertTimeMs", jpaInsertTime);
        response.put("avgTimePerRecord", createdCount > 0 ? (double)jpaInsertTime / createdCount : 0);
        response.put("throughputPerSecond", jpaInsertTime > 0 ? (int)(createdCount * 1000.0 / jpaInsertTime) : 0);
        response.put("message", String.format("JPA INSERT 완료: %d건, 소요시간: %dms", createdCount, jpaInsertTime));

        log.info("JPA INSERT 테스트 완료: {}건, {}ms (처리량: {}건/초)",
            createdCount, jpaInsertTime,
            jpaInsertTime > 0 ? (int)(createdCount * 1000.0 / jpaInsertTime) : 0);

        return ResponseEntity.ok(response);
    }

    /**
     * 2. JDBC Batch INSERT 성능 테스트
     *
     * @param count 테스트할 데이터 개수
     * @return JDBC Batch INSERT 성능 결과
     */
    @PostMapping("/test-jdbc-insert/{count}")
    public ResponseEntity<Map<String, Object>> testJdbcInsert(@PathVariable int count) {
        log.info("JDBC Batch INSERT 성능 테스트 시작: {}건, Profile: {}", count, currentProfile);

        if (count <= 0 || count > 1000000) {
            return ResponseEntity.badRequest().body(createErrorResponse("데이터 개수는 1개 이상 1,000,000개 이하여야 합니다."));
        }

        // 기존 데이터 정리
        batchTestDataService.cleanupTestData();

        // JDBC Batch 방식으로 INSERT 성능 측정
        long startTime = System.currentTimeMillis();
        int createdCount = batchTestDataService.generateTestPendingBooks(count);
        long jdbcInsertTime = System.currentTimeMillis() - startTime;

        Map<String, Object> response = createSuccessResponse();
        response.put("testType", "JDBC Batch INSERT");
        response.put("currentProfile", currentProfile);
        response.put("requestedCount", count);
        response.put("createdCount", createdCount);
        response.put("insertTimeMs", jdbcInsertTime);
        response.put("avgTimePerRecord", createdCount > 0 ? (double)jdbcInsertTime / createdCount : 0);
        response.put("throughputPerSecond", jdbcInsertTime > 0 ? (int)(createdCount * 1000.0 / jdbcInsertTime) : 0);
        response.put("message", String.format("JDBC Batch INSERT 완료: %d건, 소요시간: %dms", createdCount, jdbcInsertTime));

        log.info("JDBC Batch INSERT 테스트 완료: {}건, {}ms (처리량: {}건/초)",
            createdCount, jdbcInsertTime,
            jdbcInsertTime > 0 ? (int)(createdCount * 1000.0 / jdbcInsertTime) : 0);

        return ResponseEntity.ok(response);
    }

    /**
     * 3. JPA vs JDBC INSERT 직접 비교
     *
     * @param count 테스트할 데이터 개수
     * @return 두 방식의 성능 비교 결과
     */
    @PostMapping("/compare-insert-methods/{count}")
    public ResponseEntity<Map<String, Object>> compareInsertMethods(@PathVariable int count) {
        log.info("JPA vs JDBC INSERT 비교 테스트 시작: {}건, Profile: {}", count, currentProfile);

        if (count <= 0 || count > 1000000) {
            return ResponseEntity.badRequest().body(createErrorResponse("데이터 개수는 1개 이상 1,000,000개 이하여야 합니다."));
        }

        Map<String, Object> response = createSuccessResponse();
        Map<String, Object> results = new LinkedHashMap<>();

        try {
            // 1. JPA INSERT 테스트
            log.info("1단계: JPA INSERT 성능 측정");
            batchTestDataService.cleanupTestData();

            long startTime = System.currentTimeMillis();
            int jpaCreated = batchTestDataService.generateTestPendingBooksUsingJPA(count);
            long jpaTime = System.currentTimeMillis() - startTime;

            Map<String, Object> jpaResult = new LinkedHashMap<>();
            jpaResult.put("method", "JPA INSERT");
            jpaResult.put("createdCount", jpaCreated);
            jpaResult.put("insertTimeMs", jpaTime);
            jpaResult.put("avgTimePerRecord", jpaCreated > 0 ? (double)jpaTime / jpaCreated : 0);
            jpaResult.put("throughputPerSecond", jpaTime > 0 ? (int)(jpaCreated * 1000.0 / jpaTime) : 0);
            results.put("jpaResult", jpaResult);

            // 2. JDBC Batch INSERT 테스트
            log.info("2단계: JDBC Batch INSERT 성능 측정");
            batchTestDataService.cleanupTestData();

            startTime = System.currentTimeMillis();
            int jdbcCreated = batchTestDataService.generateTestPendingBooks(count);
            long jdbcTime = System.currentTimeMillis() - startTime;

            Map<String, Object> jdbcResult = new LinkedHashMap<>();
            jdbcResult.put("method", "JDBC Batch INSERT");
            jdbcResult.put("createdCount", jdbcCreated);
            jdbcResult.put("insertTimeMs", jdbcTime);
            jdbcResult.put("avgTimePerRecord", jdbcCreated > 0 ? (double)jdbcTime / jdbcCreated : 0);
            jdbcResult.put("throughputPerSecond", jdbcTime > 0 ? (int)(jdbcCreated * 1000.0 / jdbcTime) : 0);
            results.put("jdbcResult", jdbcResult);

            // 3. 성능 비교 분석
            Map<String, Object> comparison = new LinkedHashMap<>();
            comparison.put("currentProfile", currentProfile);
            comparison.put("jpaTimeMs", jpaTime);
            comparison.put("jdbcTimeMs", jdbcTime);
            comparison.put("fasterMethod", jdbcTime < jpaTime ? "JDBC Batch" : "JPA");

            if (jpaTime > 0 && jdbcTime > 0) {
                comparison.put("speedUpRatio", String.format("%.2fx", (double)jpaTime / jdbcTime));
                comparison.put("improvementPercent", String.format("%.1f%%", ((double)(jpaTime - jdbcTime) / jpaTime) * 100));
            }

            comparison.put("jpaThroughput", jpaTime > 0 ? (int)(jpaCreated * 1000.0 / jpaTime) : 0);
            comparison.put("jdbcThroughput", jdbcTime > 0 ? (int)(jdbcCreated * 1000.0 / jdbcTime) : 0);

            results.put("comparison", comparison);

            response.put("testType", "JPA vs JDBC INSERT 비교");
            response.put("testDataCount", count);
            response.put("results", results);
            response.put("message", String.format("INSERT 방식 비교 완료 (Profile: %s)", currentProfile));

            log.info("JPA vs JDBC INSERT 비교 테스트 완료");
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("INSERT 비교 테스트 중 오류 발생", e);
            Map<String, Object> errorResponse = createErrorResponse("테스트 중 오류 발생: " + e.getMessage());
            errorResponse.put("partialResults", results);
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    /**
     * 4. 현재 MySQL 연결 설정 정보 조회
     *
     * @return 현재 프로파일과 MySQL 옵션 정보
     */
    @GetMapping("/connection-info")
    public ResponseEntity<Map<String, Object>> getConnectionInfo() {
        Map<String, Object> response = createSuccessResponse();
        response.put("currentProfile", currentProfile);

        // 프로파일별 MySQL 옵션 설명
        Map<String, String> profileDescriptions = new LinkedHashMap<>();
        profileDescriptions.put("batch-test-1", "rewriteBatchedStatements=false, useServerPrepStmts=false, cachePrepStmts=false");
        profileDescriptions.put("batch-test-2", "rewriteBatchedStatements=true, useServerPrepStmts=false, cachePrepStmts=false");
        profileDescriptions.put("batch-test-3", "rewriteBatchedStatements=true, useServerPrepStmts=true, cachePrepStmts=false");
        profileDescriptions.put("batch-test-4", "rewriteBatchedStatements=true, useServerPrepStmts=true, cachePrepStmts=true (모든 최적화)");

        response.put("profileDescriptions", profileDescriptions);
        response.put("currentProfileDescription", profileDescriptions.getOrDefault(currentProfile, "Unknown profile"));
        response.put("message", "현재 연결 정보 조회 완료");

        return ResponseEntity.ok(response);
    }

    /**
     * 5. 현재 데이터 상태 조회
     *
     * @return 데이터베이스 상태
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getStatus() {
        Map<String, Long> statusCount = batchTestDataService.getPendingBookStatusCount();

        Map<String, Object> response = createSuccessResponse();
        response.put("currentProfile", currentProfile);
        response.put("pendingBookStatus", statusCount);
        response.put("message", "데이터 상태 조회 완료");

        return ResponseEntity.ok(response);
    }

    /**
     * 6. 테스트 데이터 정리
     *
     * @return 정리 결과
     */
    @DeleteMapping("/cleanup")
    public ResponseEntity<Map<String, Object>> cleanup() {
        log.info("테스트 데이터 정리 (Profile: {})", currentProfile);

        long startTime = System.currentTimeMillis();
        int deletedCount = batchTestDataService.cleanupTestData();
        long duration = System.currentTimeMillis() - startTime;

        Map<String, Object> response = createSuccessResponse();
        response.put("currentProfile", currentProfile);
        response.put("deletedCount", deletedCount);
        response.put("durationMs", duration);
        response.put("message", String.format("%d건의 테스트 데이터 정리 완료", deletedCount));

        return ResponseEntity.ok(response);
    }

    // ======== 헬퍼 메서드들 ========

    private Map<String, Object> createSuccessResponse() {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("success", true);
        response.put("timestamp", System.currentTimeMillis());
        return response;
    }

    private Map<String, Object> createErrorResponse(String message) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("success", false);
        response.put("message", message);
        response.put("timestamp", System.currentTimeMillis());
        return response;
    }
}
