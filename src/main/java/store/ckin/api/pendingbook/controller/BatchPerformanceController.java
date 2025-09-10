package store.ckin.api.pendingbook.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import store.ckin.api.pendingbook.service.BatchTestDataService;
import store.ckin.api.pendingbook.service.BookBatchService;

import java.util.HashMap;
import java.util.Map;

/**
 * 배치 성능 테스트를 위한 전용 API 컨트롤러
 * JPA vs PreparedStatement vs Statement 성능 비교 테스트
 *
 * @author Seungjo, Jeong
 */
@Slf4j
@RestController
@RequestMapping("/api/batch-performance")
@RequiredArgsConstructor
public class BatchPerformanceController {

    private final BatchTestDataService batchTestDataService;
    private final BookBatchService bookBatchService;

    /**
     * 1. 더미 데이터 생성
     *
     * @param count 생성할 데이터 개수
     * @return 생성 결과
     */
    @PostMapping("/data/generate/{count}")
    public ResponseEntity<Map<String, Object>> generateTestData(@PathVariable int count) {
        log.info("배치 테스트용 더미 데이터 생성 요청: {}건", count);

        if (count <= 0 || count > 1000000) {
            return ResponseEntity.badRequest().body(createErrorResponse("데이터 개수는 1개 이상 1,000,000개 이하여야 합니다."));
        }

        long startTime = System.currentTimeMillis();
        int createdCount = batchTestDataService.generateTestPendingBooks(count);
        long duration = System.currentTimeMillis() - startTime;

        Map<String, Object> response = createSuccessResponse();
        response.put("method", "JDBC Batch");
        response.put("requestedCount", count);
        response.put("createdCount", createdCount);
        response.put("durationMs", duration);
        response.put("avgTimePerRecord", createdCount > 0 ? (double)duration / createdCount : 0);
        response.put("message", String.format("%d건의 더미 데이터 생성 완료 (JDBC Batch, 소요시간: %dms)", createdCount, duration));

        return ResponseEntity.ok(response);
    }

    /**
     * 1-1. JPA 방식 더미 데이터 생성 (비교용)
     *
     * @param count 생성할 데이터 개수
     * @return 생성 결과
     */
    @PostMapping("/data/generate-jpa/{count}")
    public ResponseEntity<Map<String, Object>> generateTestDataUsingJPA(@PathVariable int count) {
        log.info("JPA 방식 더미 데이터 생성 요청: {}건", count);

        if (count <= 0 || count > 100000) { // JPA는 10만건으로 제한
            return ResponseEntity.badRequest().body(createErrorResponse("JPA 방식은 100,000개 이하로 제한됩니다."));
        }

        long startTime = System.currentTimeMillis();
        int createdCount = batchTestDataService.generateTestPendingBooksUsingJPA(count);
        long duration = System.currentTimeMillis() - startTime;

        Map<String, Object> response = createSuccessResponse();
        response.put("method", "JPA");
        response.put("requestedCount", count);
        response.put("createdCount", createdCount);
        response.put("durationMs", duration);
        response.put("avgTimePerRecord", createdCount > 0 ? (double)duration / createdCount : 0);
        response.put("message", String.format("%d건의 더미 데이터 생성 완료 (JPA, 소요시간: %dms)", createdCount, duration));

        return ResponseEntity.ok(response);
    }

    /**
     * 1-2. 데이터 생성 방식 비교 테스트 (JDBC Batch vs JPA)
     *
     * @param count 테스트할 데이터 개수 (최대 50,000건)
     * @return 두 방식의 성능 비교 결과
     */
    @PostMapping("/data/compare-generation/{count}")
    public ResponseEntity<Map<String, Object>> compareDataGenerationMethods(@PathVariable int count) {
        log.info("데이터 생성 방식 비교 테스트 시작: {}건", count);

        if (count <= 0 || count > 50000) {
            return ResponseEntity.badRequest().body(createErrorResponse("비교 테스트는 50,000개 이하로 제한됩니다."));
        }

        Map<String, Object> response = createSuccessResponse();
        Map<String, Object> results = new HashMap<>();

        try {
            // 1. JDBC Batch 방식 테스트
            log.info("JDBC Batch 방식으로 {}건 생성", count);
            long startTime = System.currentTimeMillis();
            int jdbcCreated = batchTestDataService.generateTestPendingBooks(count);
            long jdbcTime = System.currentTimeMillis() - startTime;

            Map<String, Object> jdbcResult = new HashMap<>();
            jdbcResult.put("method", "JDBC Batch");
            jdbcResult.put("createdCount", jdbcCreated);
            jdbcResult.put("durationMs", jdbcTime);
            jdbcResult.put("avgTimePerRecord", jdbcCreated > 0 ? (double)jdbcTime / jdbcCreated : 0);
            results.put("jdbcBatchResult", jdbcResult);

            // 테스트 데이터 정리
            batchTestDataService.cleanupTestData();

            // 2. JPA 방식 테스트
            log.info("JPA 방식으로 {}건 생성", count);
            startTime = System.currentTimeMillis();
            int jpaCreated = batchTestDataService.generateTestPendingBooksUsingJPA(count);
            long jpaTime = System.currentTimeMillis() - startTime;

            Map<String, Object> jpaResult = new HashMap<>();
            jpaResult.put("method", "JPA");
            jpaResult.put("createdCount", jpaCreated);
            jpaResult.put("durationMs", jpaTime);
            jpaResult.put("avgTimePerRecord", jpaCreated > 0 ? (double)jpaTime / jpaCreated : 0);
            results.put("jpaResult", jpaResult);

            // 3. 성능 비교 분석
            Map<String, Object> comparison = new HashMap<>();
            comparison.put("jdbcBatchTime", jdbcTime);
            comparison.put("jpaTime", jpaTime);
            comparison.put("speedUpRatio", jpaTime > 0 ? String.format("%.2fx", (double)jpaTime / jdbcTime) : "N/A");
            comparison.put("improvementPercent", jpaTime > 0 ? String.format("%.1f%%", ((double)(jpaTime - jdbcTime) / jpaTime) * 100) : "N/A");
            comparison.put("fasterMethod", jdbcTime < jpaTime ? "JDBC Batch" : "JPA");
            results.put("comparison", comparison);

            response.put("testDataCount", count);
            response.put("results", results);
            response.put("message", String.format("데이터 생성 방식 비교 완료: JDBC Batch가 JPA보다 %s 빠름",
                comparison.get("speedUpRatio")));

            log.info("데이터 생성 방식 비교 테스트 완료");
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("데이터 생성 방식 비교 테스트 중 오류 발생", e);
            Map<String, Object> errorResponse = createErrorResponse("테스트 중 오류 발생: " + e.getMessage());
            errorResponse.put("partialResults", results);
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    /**
     * 2. PENDING 상태 데이터를 APPROVED로 일괄 승인
     *
     * @return 승인 처리 결과
     */
    @PostMapping("/data/approve-all")
    public ResponseEntity<Map<String, Object>> approveAllPendingBooks() {
        log.info("모든 PENDING 상태 데이터 승인 처리 요청");

        long startTime = System.currentTimeMillis();
        int approvedCount = batchTestDataService.approveAllPendingBooks();
        long duration = System.currentTimeMillis() - startTime;

        Map<String, Object> response = createSuccessResponse();
        response.put("approvedCount", approvedCount);
        response.put("durationMs", duration);
        response.put("message", String.format("%d건의 데이터 승인 완료 (소요시간: %dms)", approvedCount, duration));

        return ResponseEntity.ok(response);
    }

    /**
     * 3. JPA 방식 배치 처리 테스트
     *
     * @return JPA 방식 처리 결과
     */
    @PostMapping("/test/jpa")
    public ResponseEntity<Map<String, Object>> testJpaBatch() {
        log.info("JPA 방식 배치 처리 테스트 시작");

        String beforeStats = bookBatchService.getBatchStatistics();
        long startTime = System.currentTimeMillis();
        int processedCount = bookBatchService.processBatchBookRegistrationUsingJPA();
        long duration = System.currentTimeMillis() - startTime;
        String afterStats = bookBatchService.getBatchStatistics();

        Map<String, Object> response = createBatchTestResponse("JPA", processedCount, duration, beforeStats, afterStats);
        return ResponseEntity.ok(response);
    }

    /**
     * 4. PreparedStatement 방식 배치 처리 테스트
     *
     * @return PreparedStatement 방식 처리 결과
     */
    @PostMapping("/test/prepared-statement")
    public ResponseEntity<Map<String, Object>> testPreparedStatementBatch() {
        log.info("PreparedStatement 방식 배치 처리 테스트 시작");

        String beforeStats = bookBatchService.getBatchStatistics();
        long startTime = System.currentTimeMillis();
        int processedCount = bookBatchService.processBatchBookRegistrationUsingPreparedStatement();
        long duration = System.currentTimeMillis() - startTime;
        String afterStats = bookBatchService.getBatchStatistics();

        Map<String, Object> response = createBatchTestResponse("PreparedStatement", processedCount, duration, beforeStats, afterStats);
        return ResponseEntity.ok(response);
    }

    /**
     * 5. Statement 방식 배치 처리 테스트
     *
     * @return Statement 방식 처리 결과
     */
    @PostMapping("/test/statement")
    public ResponseEntity<Map<String, Object>> testStatementBatch() {
        log.info("Statement 방식 배치 처리 테스트 시작");

        String beforeStats = bookBatchService.getBatchStatistics();
        long startTime = System.currentTimeMillis();
        int processedCount = bookBatchService.processBatchBookRegistrationUsingStatement();
        long duration = System.currentTimeMillis() - startTime;
        String afterStats = bookBatchService.getBatchStatistics();

        Map<String, Object> response = createBatchTestResponse("Statement", processedCount, duration, beforeStats, afterStats);
        return ResponseEntity.ok(response);
    }

    /**
     * 6. 전체 시나리오 성능 비교 테스트
     * 데이터 생성 → 승인 → JPA/PreparedStatement/Statement 방식으로 각각 배치 처리하여 성능 비교
     *
     * @param testDataCount 테스트할 데이터 개수
     * @return 모든 방식의 성능 비교 결과
     */
    @PostMapping("/test/full-comparison/{testDataCount}")
    public ResponseEntity<Map<String, Object>> runFullPerformanceComparison(@PathVariable int testDataCount) {
        log.info("전체 배치 성능 비교 테스트 시작: {}건", testDataCount);

        if (testDataCount <= 0 || testDataCount > 1000000) {
            return ResponseEntity.badRequest().body(createErrorResponse("테스트 데이터 개수는 1개 이상 1,000,000개 이하여야 합니다."));
        }

        Map<String, Object> response = createSuccessResponse();
        Map<String, Object> results = new HashMap<>();

        try {
            // 1단계: 테스트 데이터 생성
            log.info("1단계: 테스트 데이터 생성 ({}건)", testDataCount);
            long startTime = System.currentTimeMillis();
            int createdCount = batchTestDataService.generateTestPendingBooks(testDataCount);
            long dataGenTime = System.currentTimeMillis() - startTime;
            results.put("dataGeneration", Map.of(
                "count", createdCount,
                "durationMs", dataGenTime
            ));

            // 2단계: 데이터 승인
            log.info("2단계: 데이터 승인");
            startTime = System.currentTimeMillis();
            int approvedCount = batchTestDataService.approveAllPendingBooks();
            long approvalTime = System.currentTimeMillis() - startTime;
            results.put("dataApproval", Map.of(
                "count", approvedCount,
                "durationMs", approvalTime
            ));

            // 3단계: JPA 방식 테스트
            log.info("3단계: JPA 방식 배치 처리");
            Map<String, Object> jpaResult = runSingleBatchTest("JPA", () ->
                bookBatchService.processBatchBookRegistrationUsingJPA());
            results.put("jpaTest", jpaResult);

            // 테스트 데이터 정리 후 다음 테스트를 위한 준비
            cleanupAndPrepareNextTest(testDataCount);

            // 4단계: PreparedStatement 방식 테스트
            log.info("4단계: PreparedStatement 방식 배치 처리");
            Map<String, Object> preparedResult = runSingleBatchTest("PreparedStatement", () ->
                bookBatchService.processBatchBookRegistrationUsingPreparedStatement());
            results.put("preparedStatementTest", preparedResult);

            // 테스트 데이터 정리 후 다음 테스트를 위한 준비
            cleanupAndPrepareNextTest(testDataCount);

            // 5단계: Statement 방식 테스트
            log.info("5단계: Statement 방식 배치 처리");
            Map<String, Object> statementResult = runSingleBatchTest("Statement", () ->
                bookBatchService.processBatchBookRegistrationUsingStatement());
            results.put("statementTest", statementResult);

            // 6단계: 성능 비교 분석
            Map<String, Object> comparison = analyzePerformance(jpaResult, preparedResult, statementResult);
            results.put("performanceComparison", comparison);

            response.put("testDataCount", testDataCount);
            response.put("results", results);
            response.put("message", "전체 배치 성능 비교 테스트 완료");

            log.info("전체 배치 성능 비교 테스트 완료");
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("전체 성능 테스트 중 오류 발생", e);
            Map<String, Object> errorResponse = createErrorResponse("테스트 중 오류 발생: " + e.getMessage());
            errorResponse.put("partialResults", results);
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    /**
     * 9. 순수 배치 처리 성능 비교 테스트 (데이터 생성 시간 제외)
     * pending_book → book 테이블 배치 처리 성능만 측정
     *
     * @param testDataCount 테스트할 데이터 개수
     * @return 순수 배치 처리 성능 비교 결과
     */
    @PostMapping("/test/pure-batch-comparison/{testDataCount}")
    public ResponseEntity<Map<String, Object>> runPureBatchPerformanceComparison(@PathVariable int testDataCount) {
        log.info("순수 배치 처리 성능 비교 테스트 시작: {}건", testDataCount);

        if (testDataCount <= 0 || testDataCount > 1000000) {
            return ResponseEntity.badRequest().body(createErrorResponse("테스트 데이터 개수는 1개 이상 1,000,000개 이하여야 합니다."));
        }

        Map<String, Object> response = createSuccessResponse();
        Map<String, Object> results = new HashMap<>();

        try {
            // ========== 사전 준비 단계 (시간 측정 제외) ==========
            log.info("사전 준비: {}건 테스트 데이터 생성 및 승인 (성능 측정 제외)", testDataCount);

            // 기존 데이터 정리
            batchTestDataService.cleanupTestData();

            // 테스트 데이터 생성 (JDBC Batch 방식으로 빠르게)
            int createdCount = batchTestDataService.generateTestPendingBooks(testDataCount);

            // 모든 데이터 승인 처리
            int approvedCount = batchTestDataService.approveAllPendingBooks();

            log.info("사전 준비 완료: {}건 생성, {}건 승인", createdCount, approvedCount);

            results.put("dataPreparation", Map.of(
                "createdCount", createdCount,
                "approvedCount", approvedCount,
                "note", "데이터 생성 시간은 성능 측정에서 제외됨"
            ));

            // ========== 성능 측정 대상: 배치 처리만 ==========

            // 1. JPA 방식 배치 처리 성능 측정
            log.info("1단계: JPA 방식 배치 처리 성능 측정");
            Map<String, Object> jpaResult = measurePureBatchPerformance("JPA", () ->
                bookBatchService.processBatchBookRegistrationUsingJPA());
            results.put("jpaBatchPerformance", jpaResult);

            // 다음 테스트를 위한 준비 (Book 테이블 정리 후 PendingBook 재생성)
            prepareNextBatchTest(testDataCount);

            // 2. PreparedStatement 방식 배치 처리 성능 측정
            log.info("2단계: PreparedStatement 방식 배치 처리 성능 측정");
            Map<String, Object> preparedResult = measurePureBatchPerformance("PreparedStatement", () ->
                bookBatchService.processBatchBookRegistrationUsingPreparedStatement());
            results.put("preparedStatementBatchPerformance", preparedResult);

            // 다음 테스트를 위한 준비
            prepareNextBatchTest(testDataCount);

            // 3. Statement 방식 배치 처리 성능 측정
            log.info("3단계: Statement 방식 배치 처리 성능 측정");
            Map<String, Object> statementResult = measurePureBatchPerformance("Statement", () ->
                bookBatchService.processBatchBookRegistrationUsingStatement());
            results.put("statementBatchPerformance", statementResult);

            // 4. 순수 배치 처리 성능 비교 분석
            Map<String, Object> pureComparison = analyzePureBatchPerformance(jpaResult, preparedResult, statementResult);
            results.put("pureBatchComparison", pureComparison);

            response.put("testDataCount", testDataCount);
            response.put("results", results);
            response.put("testType", "순수 배치 처리 성능 비교 (데이터 생성 시간 제외)");
            response.put("message", "순수 배치 처리 성능 비교 테스트 완료");

            log.info("순수 배치 처리 성능 비교 테스트 완료");
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("순수 배치 처리 성능 테스트 중 오류 발생", e);
            Map<String, Object> errorResponse = createErrorResponse("테스트 중 오류 발생: " + e.getMessage());
            errorResponse.put("partialResults", results);
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    /**
     * 7. 현재 데이터 상태 조회
     *
     * @return 각 테이블별 데이터 개수
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getDataStatus() {
        Map<String, Long> statusCount = batchTestDataService.getPendingBookStatusCount();
        String batchStats = bookBatchService.getBatchStatistics();

        Map<String, Object> response = createSuccessResponse();
        response.put("pendingBookStatus", statusCount);
        response.put("batchStatistics", batchStats);
        response.put("message", "데이터 상태 조회 완료");

        return ResponseEntity.ok(response);
    }

    /**
     * 8. 테스트 데이터 정리
     *
     * @return 정리 결과
     */
    @DeleteMapping("/cleanup")
    public ResponseEntity<Map<String, Object>> cleanupTestData() {
        log.info("테스트 데이터 정리 요청");

        long startTime = System.currentTimeMillis();
        int deletedCount = batchTestDataService.cleanupTestData();
        long duration = System.currentTimeMillis() - startTime;

        Map<String, Object> response = createSuccessResponse();
        response.put("deletedCount", deletedCount);
        response.put("durationMs", duration);
        response.put("message", String.format("%d건의 테스트 데이터 정리 완료 (소요시간: %dms)", deletedCount, duration));

        return ResponseEntity.ok(response);
    }

    // ======== 헬퍼 메서드들 ========

    private void cleanupAndPrepareNextTest(int testDataCount) {
        batchTestDataService.cleanupTestData();
        batchTestDataService.generateTestPendingBooks(testDataCount);
        batchTestDataService.approveAllPendingBooks();
    }

    private Map<String, Object> runSingleBatchTest(String method, BatchTestSupplier supplier) {
        String beforeStats = bookBatchService.getBatchStatistics();
        long startTime = System.currentTimeMillis();
        int processedCount = supplier.get();
        long duration = System.currentTimeMillis() - startTime;
        String afterStats = bookBatchService.getBatchStatistics();

        return createBatchTestResponse(method, processedCount, duration, beforeStats, afterStats);
    }

    private Map<String, Object> analyzePerformance(Map<String, Object> jpaResult,
                                                 Map<String, Object> preparedResult,
                                                 Map<String, Object> statementResult) {
        long jpaTime = (Long) jpaResult.get("durationMs");
        long preparedTime = (Long) preparedResult.get("durationMs");
        long statementTime = (Long) statementResult.get("durationMs");

        Map<String, Object> comparison = new HashMap<>();
        comparison.put("jpaTime", jpaTime);
        comparison.put("preparedStatementTime", preparedTime);
        comparison.put("statementTime", statementTime);

        // 가장 빠른 방식 찾기
        String fastest = "JPA";
        long fastestTime = jpaTime;
        if (preparedTime < fastestTime) {
            fastest = "PreparedStatement";
            fastestTime = preparedTime;
        }
        if (statementTime < fastestTime) {
            fastest = "Statement";
            fastestTime = statementTime;
        }
        comparison.put("fastestMethod", fastest);

        // 성능 향상률 계산 (JPA 대비)
        if (jpaTime > 0) {
            comparison.put("preparedStatementImprovement",
                String.format("%.2f%%", ((double)(jpaTime - preparedTime) / jpaTime) * 100));
            comparison.put("statementImprovement",
                String.format("%.2f%%", ((double)(jpaTime - statementTime) / jpaTime) * 100));
        }

        return comparison;
    }

    /**
     * 순수 배치 처리 성능 측정 (pending_book → book만)
     */
    private Map<String, Object> measurePureBatchPerformance(String method, BatchTestSupplier supplier) {
        // 배치 처리 전 상태 확인
        String beforeStats = bookBatchService.getBatchStatistics();

        // 순수 배치 처리 시간만 측정
        long startTime = System.currentTimeMillis();
        int processedCount = supplier.get();
        long batchProcessingTime = System.currentTimeMillis() - startTime;

        // 배치 처리 후 상태 확인
        String afterStats = bookBatchService.getBatchStatistics();

        Map<String, Object> result = new HashMap<>();
        result.put("method", method);
        result.put("processedCount", processedCount);
        result.put("batchProcessingTimeMs", batchProcessingTime);
        result.put("avgTimePerRecord", processedCount > 0 ? (double)batchProcessingTime / processedCount : 0);
        result.put("throughputPerSecond", batchProcessingTime > 0 ? (int)(processedCount * 1000.0 / batchProcessingTime) : 0);
        result.put("beforeStats", beforeStats);
        result.put("afterStats", afterStats);

        log.info("{} 방식 순수 배치 처리: {}건, {}ms (처리량: {}건/초)",
            method, processedCount, batchProcessingTime,
            batchProcessingTime > 0 ? (int)(processedCount * 1000.0 / batchProcessingTime) : 0);

        return result;
    }

    /**
     * 다음 배치 테스트를 위한 준비 (Book 테이블만 정리하고 PendingBook은 재생성)
     */
    private void prepareNextBatchTest(int testDataCount) {
        // Book 테이블의 테스트 데이터만 정리 (실제로는 Book 테이블 정리 API가 필요함)
        // 여기서는 전체 정리 후 재생성으로 대체
        batchTestDataService.cleanupTestData();
        batchTestDataService.generateTestPendingBooks(testDataCount);
        batchTestDataService.approveAllPendingBooks();
    }

    /**
     * 순수 배치 처리 성능 분석
     */
    private Map<String, Object> analyzePureBatchPerformance(Map<String, Object> jpaResult,
                                                          Map<String, Object> preparedResult,
                                                          Map<String, Object> statementResult) {
        long jpaTime = (Long) jpaResult.get("batchProcessingTimeMs");
        long preparedTime = (Long) preparedResult.get("batchProcessingTimeMs");
        long statementTime = (Long) statementResult.get("batchProcessingTimeMs");

        Map<String, Object> comparison = new HashMap<>();
        comparison.put("jpaBatchTime", jpaTime);
        comparison.put("preparedStatementBatchTime", preparedTime);
        comparison.put("statementBatchTime", statementTime);

        // 가장 빠른 방식 찾기
        String fastest = "JPA";
        long fastestTime = jpaTime;
        if (preparedTime < fastestTime) {
            fastest = "PreparedStatement";
            fastestTime = preparedTime;
        }
        if (statementTime < fastestTime) {
            fastest = "Statement";
            fastestTime = statementTime;
        }
        comparison.put("fastestMethod", fastest);
        comparison.put("fastestTime", fastestTime);

        // 성능 향상률 계산 (JPA 대비)
        if (jpaTime > 0) {
            comparison.put("preparedStatementSpeedUp",
                String.format("%.2fx", (double)jpaTime / preparedTime));
            comparison.put("statementSpeedUp",
                String.format("%.2fx", (double)jpaTime / statementTime));
            comparison.put("preparedStatementImprovement",
                String.format("%.1f%%", ((double)(jpaTime - preparedTime) / jpaTime) * 100));
            comparison.put("statementImprovement",
                String.format("%.1f%%", ((double)(jpaTime - statementTime) / jpaTime) * 100));
        }

        // 처리량 비교 (건/초)
        int jpaThroughput = (Integer) jpaResult.get("throughputPerSecond");
        int preparedThroughput = (Integer) preparedResult.get("throughputPerSecond");
        int statementThroughput = (Integer) statementResult.get("throughputPerSecond");

        comparison.put("throughputComparison", Map.of(
            "jpa", jpaThroughput + "건/초",
            "preparedStatement", preparedThroughput + "건/초",
            "statement", statementThroughput + "건/초"
        ));

        return comparison;
    }

    private Map<String, Object> createSuccessResponse() {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("timestamp", System.currentTimeMillis());
        return response;
    }

    private Map<String, Object> createErrorResponse(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", message);
        response.put("timestamp", System.currentTimeMillis());
        return response;
    }

    private Map<String, Object> createBatchTestResponse(String method, int processedCount,
                                                      long duration, String beforeStats, String afterStats) {
        Map<String, Object> response = createSuccessResponse();
        response.put("method", method);
        response.put("processedCount", processedCount);
        response.put("durationMs", duration);
        response.put("avgTimePerRecord", processedCount > 0 ? (double)duration / processedCount : 0);
        response.put("beforeStats", beforeStats);
        response.put("afterStats", afterStats);
        response.put("message", String.format("%s 방식으로 %d건 처리 완료 (소요시간: %dms)",
            method, processedCount, duration));

        return response;
    }

    @FunctionalInterface
    private interface BatchTestSupplier {
        int get();
    }
}
