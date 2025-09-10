package store.ckin.api.pendingbook.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import store.ckin.api.pendingbook.entity.PendingBook;
import store.ckin.api.pendingbook.entity.PendingStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * PendingBook 응답 DTO
 *
 * @author Seungjo, Jeong
 */
@Getter
@NoArgsConstructor
public class PendingBookResponseDto {

    private Long id;
    private String isbn;
    private String title;
    private String description;
    private String publisher;
    private LocalDate bookPublishedDate;
    private PendingStatus status;
    private Long sellerId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public PendingBookResponseDto(PendingBook pendingBook) {
        this.id = pendingBook.getId();
        this.isbn = pendingBook.getIsbn();
        this.title = pendingBook.getTitle();
        this.description = pendingBook.getDescription();
        this.publisher = pendingBook.getPublisher();
        this.bookPublishedDate = pendingBook.getPublishedDate();
        this.status = pendingBook.getStatus();
        this.sellerId = pendingBook.getSellerId();
        this.createdAt = pendingBook.getCreatedAt();
        this.updatedAt = pendingBook.getUpdatedAt();
    }
}
