package store.ckin.api.pendingbook.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import store.ckin.api.pendingbook.dto.BookApprovalRequestDto;
import store.ckin.api.pendingbook.dto.BookRegistrationRequestDto;
import store.ckin.api.pendingbook.dto.PendingBookResponseDto;
import store.ckin.api.pendingbook.entity.PendingBook;
import store.ckin.api.pendingbook.entity.PendingStatus;
import store.ckin.api.pendingbook.repository.PendingBookRepository;

import java.util.List;
import java.util.stream.Collectors;

/**
 * PendingBook Service
 *
 * @author Seungjo, Jeong
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PendingBookService {

    private final PendingBookRepository pendingBookRepository;

    /**
     * 판매자의 책 등록 요청
     */
    @Transactional
    public PendingBookResponseDto requestBookRegistration(BookRegistrationRequestDto requestDto) {
        PendingBook pendingBook = new PendingBook(
                requestDto.getIsbn(),
                requestDto.getTitle(),
                requestDto.getDescription(),
                requestDto.getPublisher(),
                requestDto.getBookPublishedDate(),
                requestDto.getSellerId(),
                requestDto.getStock(),
                requestDto.getRegularPrice(),
                requestDto.getDiscountRate(),
                requestDto.getSalePrice()
        );

        PendingBook savedBook = pendingBookRepository.save(pendingBook);
        return new PendingBookResponseDto(savedBook);
    }

    /**
     * 관리자의 책 등록 승인/거절
     */
    @Transactional
    public PendingBookResponseDto approveOrRejectBook(BookApprovalRequestDto requestDto) {
        PendingBook pendingBook = pendingBookRepository.findById(requestDto.getPendingBookId())
                .orElseThrow(() -> new IllegalArgumentException("해당 PendingBook을 찾을 수 없습니다."));

        if (requestDto.getStatus() == PendingStatus.APPROVED) {
            pendingBook.approve();
        } else if (requestDto.getStatus() == PendingStatus.REJECTED) {
            pendingBook.reject();
        }

        return new PendingBookResponseDto(pendingBook);
    }

    /**
     * 승인 대기 중인 책 목록 조회
     */
    public List<PendingBookResponseDto> getPendingBooks() {
        return pendingBookRepository.findByStatus(PendingStatus.PENDING)
                .stream()
                .map(PendingBookResponseDto::new)
                .collect(Collectors.toList());
    }

    /**
     * 승인된 책 목록 조회 (배치 처리용)
     */
    public List<PendingBook> getApprovedBooksForBatch() {
        return pendingBookRepository.findApprovedBooksForBatch();
    }

    /**
     * 판매자별 등록 요청 목록 조회
     */
    public List<PendingBookResponseDto> getBooksBySeller(Long sellerId) {
        return pendingBookRepository.findBySellerId(sellerId)
                .stream()
                .map(PendingBookResponseDto::new)
                .collect(Collectors.toList());
    }
}
