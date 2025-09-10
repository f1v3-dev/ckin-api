# 시스템 구성

- 3가지 사용자 역할: 관리자(Admin) / 판매자(Seller) / 고객(Customer)

- 2단계 상품 관리: 검수 테이블(pending_book) -> 서비스 테이블(book)

## 상품 등록 및 관리 플로우

1. 판매자 상품 등록
    - 판매자 전용 페이지에서 상품 정보 입력
    - 검수 테이블(pending_book) 테이블에 임시 저장 (status: PENDING)

2. 관리자 검수 프로세스
    - 관리자가 등록된 상품들을 검토
    - 상태 변경: PENDING -> APPROVED or REJECTED

3. 배치 처리를 통한 실제 서비스에 반영
    - 승인된 상품들을 특정 시간대에 BULK INSERT를 활용하여 서비스 테이블(book)로 적재
    - 고객들은 해당 과정이 진행된 후 상품들을 검색/구매 가능

# 테스트 사항

## 1. 배치 성능 테스트

- 검수 테이블(`pending_book`) -> 서비스 테이블(`book`)로 대량의 데이터를 배치 처리하는 성능 테스트
- MySQL `BULK INSERT`를 활용하여 대량의 데이터를 효율적으로 삽입하는 방법 검증
- 테스트 데이터: 100만 건 이상의 상품 데이터

### 테스트 시나리오

1. 검수 테이블에서 서비스 테이블로 옮겨야할 데이터가 10만, 50만, 100만 건 일 때의 각각 배치 처리 시나리오를 수행
2. 각 시나리오 별로 배치 처리에 소요되는 시간 측정

성능을 올리기 위해 고려해야하는 사항

- JPA INSERT를 사용하지 말아야 하는 이유
- JDBC Batch Update를 사용하는 방법 (`rewriteBatchedStatements` 옵션)
- 성능을 더 올리기 위한 MySQL 옵션 (`PreparedStatement - useServerPrepStmts` 등..)
  - 반복되는 쿼리에 대해 파라미터 바인딩의 값만 변경하여 실행할 수 있도록 함으로써 성능 향상

> 참고: https://tech.kakaopay.com/post/how-preparedstatement-works-in-our-apps/


## 2. 검색 기능 테스트

대량의 데이터가 적재된 상황에서 책을 검색하기 위해 LIKE 연산을 사용하고 있던 상황. 하지만, LIKE 연산은 `Full table scan`이 발생하기 때문에 사용하지 않는 방향이 베스트!

&rarr; 해결하기 위해 MySQL에서 제공하는 `FULLTEXT INDEX`를 활용한 검색 기능을 도입


### 테스트 시나리오

1. 100만 건의 데이터가 적재된 상황에서 특정 키워드로 검색을 수행
2. LIKE 연산과 FULLTEXT INDEX를 각각 사용하여 검색 성능 비교
3. 단순 FULLTEXT INDEX에서 더 나아가 n-gram 파서 방식을 적용한 FULLTEXT INDEX를 사용하여 검색 성능 비교
4. 또한, 검색 정확도(TF-IDF 점수 등) 튜닝하는 방법에 대해 깊게 학습

# 테스트 결과

## 1. 배치 성능 테스트 결과

테스트 시나리오를 잘못 말했나 내가?
대량 INSERT 테스트
1-1. rewriteBatchedStatement = true/false 비교 (이건 그냥 테스트 데이터 넣는걸로 테스트 해도 됨, JPA도 내부적으로 PreparedStatement를 사용, But 테스트해봐야하는건 JPA + rewriteBatchedStatement=true 인 상황에도 Mutli value insert가 안되는가 테스트해봐야 함.)
1-2. 10만개 50만개 100만개의 데이터를 삽입할 때 여러가지 MySQL 옵션이 미치는 영향 테스트 (rewriteBatchedStatement, useServerPrepStmts, cachePrepStmts 옵션) , 단순 profile 설정만으로 테스트할 수 있도록 구성


## 2. 검색 기능 테스트 결과 

