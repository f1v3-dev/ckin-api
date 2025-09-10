package store.ckin.api.pendingbook.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import store.ckin.api.pendingbook.service.BookBatchService;

/**
 * 책 등록 배치 처리 스케줄러
 * 매일 새벽 2시에 승인된 책들을 일괄 등록
 *
 * @author Seungjo, Jeong
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BookBatchScheduler {

    private final BookBatchService bookBatchService;

    /**
     * 매일 새벽 2시에 배치 처리 실행
     */
    @Scheduled(cron = "0 0 2 * * *")
    public void executeBookRegistrationBatch() {
        log.debug("=== 책 등록 배치 처리 시작 ===");

        try {
            // 배치 처리 전 통계
            String beforeStats = bookBatchService.getBatchStatistics();
            log.info("배치 처리 전 통계: {}", beforeStats);

            // 배치 처리 실행
            int processedCount = bookBatchService.processBatchBookRegistrationUsingPreparedStatement();

            // 배치 처리 후 통계
            String afterStats = bookBatchService.getBatchStatistics();
            log.debug("배치 처리 후 통계: {}", afterStats);

            log.debug("=== 책 등록 배치 처리 완료: {} 건 처리 ===", processedCount);

        } catch (Exception e) {
            log.error("책 등록 배치 처리 중 오류 발생", e);
            // 여기서 알림 서비스 호출 등 추가 처리 가능
        }
    }
}
