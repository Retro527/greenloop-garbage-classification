package com.greenloop.service;

import com.greenloop.common.BizException;
import com.greenloop.domain.PointsAccount;
import com.greenloop.domain.PointsLog;
import com.greenloop.repository.PointsAccountRepository;
import com.greenloop.repository.PointsLogRepository;
import com.greenloop.web.Dtos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PointsService {
    private final PointsAccountRepository accountRepository;
    private final PointsLogRepository logRepository;

    public PointsService(PointsAccountRepository accountRepository, PointsLogRepository logRepository) {
        this.accountRepository = accountRepository;
        this.logRepository = logRepository;
    }

    @Transactional
    public PointsAccount ensureAccount(Long userId) {
        return accountRepository.findById(userId).orElseGet(() -> {
            PointsAccount account = new PointsAccount();
            account.setUserId(userId);
            return accountRepository.save(account);
        });
    }

    public Dtos.PointsAccountView accountView(Long userId) {
        PointsAccount account = ensureAccount(userId);
        return new Dtos.PointsAccountView(account.getBalance(), account.getTotalEarned(), account.getTotalSpent());
    }

    public List<Dtos.PointsLogView> logs(Long userId) {
        return logRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(l -> new Dtos.PointsLogView(l.getId(), l.getChangeAmount(), l.getType(),
                        l.getBalanceAfter(), l.getRemark(), l.getCreatedAt()))
                .toList();
    }

    @Transactional
    public void award(Long userId, int points, String eventKey, Long bizId, String remark) {
        if (points <= 0 || logRepository.existsByUserIdAndEventKey(userId, eventKey)) {
            return;
        }
        PointsAccount account = ensureAccount(userId);
        account.setBalance(account.getBalance() + points);
        account.setTotalEarned(account.getTotalEarned() + points);
        accountRepository.save(account);

        PointsLog log = new PointsLog();
        log.setUserId(userId);
        log.setChangeAmount(points);
        log.setType("ORDER_REWARD");
        log.setEventKey(eventKey);
        log.setBalanceAfter(account.getBalance());
        log.setBizId(bizId);
        log.setRemark(remark);
        logRepository.save(log);
    }

    @Transactional
    public void deduct(Long userId, int points, String eventKey, Long bizId, String remark) {
        PointsAccount account = ensureAccount(userId);
        if (account.getBalance() < points) {
            throw BizException.conflict(40902, "积分不足");
        }
        int updated = accountRepository.deduct(userId, points);
        if (updated == 0) {
            throw BizException.conflict(40902, "积分不足");
        }
        PointsAccount latest = accountRepository.findById(userId).orElseThrow();
        PointsLog log = new PointsLog();
        log.setUserId(userId);
        log.setChangeAmount(-points);
        log.setType("REDEEM");
        log.setEventKey(eventKey);
        log.setBalanceAfter(latest.getBalance());
        log.setBizId(bizId);
        log.setRemark(remark);
        logRepository.save(log);
    }

    public int totalPoints() {
        return accountRepository.findAll().stream().mapToInt(PointsAccount::getBalance).sum();
    }
}
