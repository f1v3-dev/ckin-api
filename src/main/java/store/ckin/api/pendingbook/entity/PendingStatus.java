package store.ckin.api.pendingbook.entity;

import lombok.Getter;

/**
 * 승인 대기 중인 책의 상태를 나타내는 Enum입니다.
 *
 * @author Seungjo, Jeong
 */
@Getter
public enum PendingStatus {
    PENDING("승인 대기"),
    APPROVED("승인됨"),
    REJECTED("거절됨");

    private final String description;

    PendingStatus(String description) {
        this.description = description;
    }
}
