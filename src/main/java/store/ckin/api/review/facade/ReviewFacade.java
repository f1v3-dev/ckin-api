package store.ckin.api.review.facade;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import store.ckin.api.member.service.MemberService;
import store.ckin.api.pointhistory.dto.request.PointHistoryCreateRequestDto;
import store.ckin.api.pointhistory.service.PointHistoryService;
import store.ckin.api.pointpolicy.dto.response.PointPolicyResponseDto;
import store.ckin.api.pointpolicy.service.PointPolicyService;
import store.ckin.api.review.dto.request.ReviewCreateRequestDto;
import store.ckin.api.review.dto.request.ReviewUpdateRequestDto;
import store.ckin.api.review.dto.response.MyPageReviewResponseDto;
import store.ckin.api.review.dto.response.ReviewResponseDto;
import store.ckin.api.review.service.ReviewService;

import java.time.LocalDate;

/**
 * 리뷰 퍼사드 클래스입니다.
 *
 * @author 정승조
 * @version 2024. 03. 15.
 */
@Service
@RequiredArgsConstructor
public class ReviewFacade {

    private final ReviewService reviewService;
    private final PointPolicyService pointPolicyService;
    private final PointHistoryService pointHistoryService;
    private final MemberService memberService;

    private static final Long REVIEW_POINT_POLICY_ID = 200L;
    private static final Long REVIEW_WITH_PHOTO_POINT_POLICY_ID = 201L;

    @Transactional
    public void postReview(ReviewCreateRequestDto createRequestDto) {

        reviewService.postReview(createRequestDto);

        PointPolicyResponseDto pointPolicy = pointPolicyService.getPointPolicy(REVIEW_POINT_POLICY_ID);

        PointHistoryCreateRequestDto pointHistory = PointHistoryCreateRequestDto.builder()
                .memberId(createRequestDto.getMemberId())
                .pointHistoryPoint(pointPolicy.getPointPolicyReserve())
                .pointHistoryReason(pointPolicy.getPointPolicyName())
                .pointHistoryTime(LocalDate.now())
                .build();

        pointHistoryService.createPointHistory(pointHistory);
        memberService.updatePoint(createRequestDto.getMemberId(), pointPolicy.getPointPolicyReserve());
    }

    @Transactional(readOnly = true)
    public Page<ReviewResponseDto> getReviewPageList(Pageable pageable, Long bookId) {
        return reviewService.getReviewPageList(pageable, bookId);
    }

    public Page<MyPageReviewResponseDto> findReviewsByMemberWithPagination(Long memberId, Pageable pageable) {
        return reviewService.findReviewsByMemberWithPagination(memberId, pageable);
    }

    public void updateReview(ReviewUpdateRequestDto updateRequestDto, Long memberId) {
        reviewService.updateReview(updateRequestDto, memberId);
    }
}
