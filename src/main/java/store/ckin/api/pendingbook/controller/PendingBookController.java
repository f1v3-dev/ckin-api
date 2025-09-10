package store.ckin.api.pendingbook.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import store.ckin.api.pendingbook.dto.BookApprovalRequestDto;
import store.ckin.api.pendingbook.dto.BookRegistrationRequestDto;
import store.ckin.api.pendingbook.dto.PendingBookResponseDto;
import store.ckin.api.pendingbook.service.PendingBookService;

import javax.validation.Valid;
import java.util.List;

/**
 * PendingBook Controller
 *
 * @author Seungjo, Jeong
 */
@RestController
@RequestMapping("/api/pending-books")
@RequiredArgsConstructor
public class PendingBookController {

    private final PendingBookService pendingBookService;

    /**
     * 판매자의 책 등록 요청
     */
    @PostMapping
    public ResponseEntity<PendingBookResponseDto> requestBookRegistration(
            @Valid @RequestBody BookRegistrationRequestDto requestDto) {
        PendingBookResponseDto response = pendingBookService.requestBookRegistration(requestDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * 관리자의 책 등록 승인/거절
     */
    @PutMapping("/approval")
    public ResponseEntity<PendingBookResponseDto> approveOrRejectBook(
            @Valid @RequestBody BookApprovalRequestDto requestDto) {
        PendingBookResponseDto response = pendingBookService.approveOrRejectBook(requestDto);
        return ResponseEntity.ok(response);
    }

    /**
     * 승인 대기 중인 책 목록 조회 (관리자용)
     */
    @GetMapping("/pending")
    public ResponseEntity<List<PendingBookResponseDto>> getPendingBooks() {
        List<PendingBookResponseDto> response = pendingBookService.getPendingBooks();
        return ResponseEntity.ok(response);
    }

    /**
     * 판매자별 등록 요청 목록 조회
     */
    @GetMapping("/seller/{sellerId}")
    public ResponseEntity<List<PendingBookResponseDto>> getBooksBySeller(@PathVariable Long sellerId) {
        List<PendingBookResponseDto> response = pendingBookService.getBooksBySeller(sellerId);
        return ResponseEntity.ok(response);
    }
}
