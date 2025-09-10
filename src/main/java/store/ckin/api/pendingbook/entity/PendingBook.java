package store.ckin.api.pendingbook.entity;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import store.ckin.api.book.entity.Book;

import javax.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 판매자가 책 등록 요청을 했을 때, 승인 대기 중인 책 정보를 담는 Entity 입니다.
 *
 * @author Seungjo, Jeong
 */
@Getter
@Entity
@Table(name = "PendingBook")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PendingBook {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String isbn;

    private String title;

    private String description;

    private String publisher;

    @Column(name = "published_date")
    private LocalDate publishedDate;

    @Enumerated(EnumType.STRING)
    private PendingStatus status;

    private Integer stock;

    @Column(name = "regular_price")
    private Integer regularPrice;

    @Column(name = "discount_rate")
    private Integer discountRate;

    @Column(name = "sale_price")
    private Integer salePrice;

    @Column(name = "seller_id")
    private Long sellerId;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    public void prePersist() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        if (this.status == null) {
            this.status = PendingStatus.PENDING;
        }
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public PendingBook(String isbn, String title, String description, String publisher,
                       LocalDate publishedDate, Long sellerId, Integer stock, Integer regularPrice,
                       Integer discountRate, Integer salePrice) {
        this.isbn = isbn;
        this.title = title;
        this.description = description;
        this.publisher = publisher;
        this.publishedDate = publishedDate;
        this.sellerId = sellerId;
        this.stock = stock;
        this.regularPrice = regularPrice;
        this.discountRate = discountRate;
        this.salePrice = salePrice;
        this.status = PendingStatus.PENDING;
    }

    public void approve() {
        this.status = PendingStatus.APPROVED;
    }

    public void reject() {
        this.status = PendingStatus.REJECTED;
    }

    public boolean isApproved() {
        return this.status == PendingStatus.APPROVED;
    }

    /**
     * PendingBook을 Book 엔티티로 변환
     */
    public Book toBook() {
        return Book.builder()
                .bookIsbn(this.isbn)
                .bookTitle(this.title)
                .bookDescription(this.description)
                .bookPublisher(this.publisher)
                .bookPublicationDate(this.publishedDate)
                .bookPackaging(false) // 기본값
                .bookState("ON_SALE") // 기본값
                .bookStock(0) // 기본 재고
                .bookRegularPrice(10000) // 기본 정가
                .bookDiscountRate(0) // 기본 할인율
                .bookSalePrice(10000) // 기본 판매가
                .bookReviewRate("0") // 기본 리뷰 점수
                .build();
    }
}
