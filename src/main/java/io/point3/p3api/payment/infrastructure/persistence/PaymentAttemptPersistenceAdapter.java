package io.point3.p3api.payment.infrastructure.persistence;

import io.point3.p3api.payment.application.port.PaymentAttemptPersistencePort;
import io.point3.p3api.payment.domain.entity.PaymentAttempt;
import io.point3.p3api.payment.domain.type.PaymentAttemptStatus;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional
@RequiredArgsConstructor
public class PaymentAttemptPersistenceAdapter implements PaymentAttemptPersistencePort {
  private final PaymentAttemptJpaRepository paymentAttemptJpaRepository;
  private final EntityManager entityManager;

  @Override
  public PaymentAttempt save(PaymentAttempt paymentAttempt) {
    return paymentAttemptJpaRepository.save(paymentAttempt);
  }

  @Override
  public Optional<PaymentAttempt> findById(UUID paymentAttemptId) {
    return paymentAttemptJpaRepository.findById(paymentAttemptId);
  }

  @Override
  public Optional<PaymentAttempt> findByIdForUpdate(UUID paymentAttemptId) {
    // 잠금 조회는 이미 영속성 컨텍스트에 있는 인스턴스를 그대로 돌려준다.
    // 잠금을 얻은 뒤 다시 읽어야 다른 트랜잭션이 커밋한 최신 상태로 판단할 수 있다.
    return paymentAttemptJpaRepository.findByIdForUpdate(paymentAttemptId).map(paymentAttempt -> {
      entityManager.refresh(paymentAttempt, LockModeType.PESSIMISTIC_WRITE);
      return paymentAttempt;
    });
  }

  @Override
  public Optional<PaymentAttempt> findByPoint3SessionId(String point3SessionId) {
    return paymentAttemptJpaRepository.findByPoint3SessionId(point3SessionId);
  }

  @Override
  public List<PaymentAttempt> findAllById(List<UUID> paymentAttemptIds) {
    return paymentAttemptJpaRepository.findAllById(paymentAttemptIds);
  }

  @Override
  public List<PaymentAttempt> findAllByConfirmationId(UUID confirmationId) {
    return paymentAttemptJpaRepository.findAllByConfirmationIdOrderByCreatedAtDesc(confirmationId);
  }

  @Override
  public List<UUID> findRecoverableIdsBefore(Instant cutoff, int limit) {
    return paymentAttemptJpaRepository
        .findRecoverableBefore(
            List.of(PaymentAttemptStatus.IN_PROGRESS, PaymentAttemptStatus.NEEDS_CONFIRMATION),
            cutoff,
            PageRequest.of(0, limit))
        .stream()
        .map(PaymentAttempt::getId)
        .toList();
  }
}
