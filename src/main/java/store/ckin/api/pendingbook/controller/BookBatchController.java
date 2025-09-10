package store.ckin.api.pendingbook.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import store.ckin.api.pendingbook.dto.batch.*;
import store.ckin.api.pendingbook.service.BatchTestDataService;
import store.ckin.api.pendingbook.service.BookBatchService;

/**
 * 배치 처리 관리자 Controller
 *
 * @author Seungjo, Jeong
 */
@RestController
@RequestMapping("/api/admin/batch")
@RequiredArgsConstructor
public class BookBatchController {

    private final BookBatchService bookBatchService;
    private final BatchTestDataService batchTestDataService;

    /**
     * 수동 배치 처리 실행 (관리자용) - PreparedStatement 사용
     */
    @PostMapping("/execute/{method}")
    public ResponseEntity<ManualBatchResponseDto> executeBatchManually(@PathVariable String method) {
        long startTime = System.currentTimeMillis();

        String beforeStats = bookBatchService.getBatchStatistics();

        int processedCount;
        if (method.equals("jpa")) {
            processedCount = bookBatchService.processBatchBookRegistrationUsingJPA();
        } else if (method.equals("prepared")) {
            processedCount = bookBatchService.processBatchBookRegistrationUsingPreparedStatement();
        } else {
            processedCount = bookBatchService.processBatchBookRegistrationUsingStatement();
        }

        String afterStats = bookBatchService.getBatchStatistics();

        long endTime = System.currentTimeMillis();
        long processingTime = endTime - startTime;

        ManualBatchResponseDto response = new ManualBatchResponseDto(
                processedCount,
                processingTime,
                beforeStats,
                afterStats
        );

        return ResponseEntity.ok(response);
    }

    /**
     * 수동 배치 처리 실행 (관리자용) - Statement 사용
     */
    @PostMapping("/execute-statement")
    public ResponseEntity<ManualBatchResponseDto> executeBatchUsingStatement() {
        long startTime = System.currentTimeMillis();

        String beforeStats = bookBatchService.getBatchStatistics();
        int processedCount = bookBatchService.processBatchBookRegistrationUsingStatement();
        String afterStats = bookBatchService.getBatchStatistics();

        long endTime = System.currentTimeMillis();
        long processingTime = endTime - startTime;

        ManualBatchResponseDto response = new ManualBatchResponseDto(
                processedCount,
                processingTime,
                beforeStats,
                afterStats
        );

        return ResponseEntity.ok(response);
    }

    /**
     * 배치 처리 통계 조회
     */
    @GetMapping("/statistics")
    public ResponseEntity<BatchStatisticsResponseDto> getBatchStatistics() {
        String stats = bookBatchService.getBatchStatistics();
        BatchStatisticsResponseDto response = new BatchStatisticsResponseDto(stats);
        return ResponseEntity.ok(response);
    }

    /**
     * 테스트 데이터 생성 (성능 테스트용)
     */
    @PostMapping("/test-data/{count}")
    public ResponseEntity<TestDataGenerationResponseDto> generateTestData(@PathVariable int count) {
        long startTime = System.currentTimeMillis();
        int createdCount = batchTestDataService.generateTestPendingBooks(count);
        long endTime = System.currentTimeMillis();

        TestDataGenerationResponseDto response = new TestDataGenerationResponseDto(
                count,
                createdCount,
                endTime - startTime
        );

        return ResponseEntity.ok(response);
    }

    /**
     * 모든 PENDING 상태 책들을 승인 처리
     */
    @PostMapping("/approve-all")
    public ResponseEntity<BulkApprovalResponseDto> approveAllPendingBooks() {
        long startTime = System.currentTimeMillis();
        int approvedCount = batchTestDataService.approveAllPendingBooks();
        long endTime = System.currentTimeMillis();

        BulkApprovalResponseDto response = new BulkApprovalResponseDto(
                approvedCount,
                endTime - startTime
        );

        return ResponseEntity.ok(response);
    }

    /**
     * 테스트 데이터 정리
     */
    @DeleteMapping("/test-data")
    public ResponseEntity<TestDataCleanupResponseDto> cleanupTestData() {
        int deletedCount = batchTestDataService.cleanupTestData();
        TestDataCleanupResponseDto response = new TestDataCleanupResponseDto(
                deletedCount,
                "테스트 데이터 정리 완료"
        );
        return ResponseEntity.ok(response);
    }

    /**
     * 성능 벤치마크 실행
     */
    @PostMapping("/benchmark/{testDataCount}")
    public ResponseEntity<BenchmarkResponseDto> runBenchmark(@PathVariable int testDataCount) {
        batchTestDataService.runPerformanceBenchmark(testDataCount);
        BenchmarkResponseDto response = new BenchmarkResponseDto(
                "벤치마크 실행 완료",
                testDataCount
        );
        return ResponseEntity.ok(response);
    }
}
