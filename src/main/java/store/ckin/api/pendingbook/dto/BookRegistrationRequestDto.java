package store.ckin.api.pendingbook.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.time.LocalDate;

/**
 * 판매자의 책 등록 요청 DTO
 *
 * @author Seungjo, Jeong
 */
@Getter
@Setter
@NoArgsConstructor
public class BookRegistrationRequestDto {

    @NotBlank(message = "ISBN은 필수입니다")
    private String isbn;

    @NotBlank(message = "제목은 필수입니다")
    private String title;

    @NotBlank(message = "설명은 필수입니다")
    private String description;

    @NotBlank(message = "출판사는 필수입니다")
    private String publisher;

    @NotNull(message = "출판일은 필수입니다")
    private LocalDate bookPublishedDate;

    @NotNull(message = "판매자 ID는 필수입니다")
    private Long sellerId;

    @NotNull(message = "재고는 필수입니다")
    private Integer stock;

    @NotNull(message = "정가는 필수입니다")
    private Integer regularPrice;

    @NotNull(message = "할인율은 필수입니다")
    private Integer discountRate;

    @NotNull(message = "판매가는 필수입니다")
    private Integer salePrice;
}
