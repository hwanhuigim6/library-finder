package com.libraryfinder.api;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.function.Supplier;
import java.util.logging.Logger;

import com.libraryfinder.api.ApiException.Kind;
import com.libraryfinder.config.AppConfig;
import com.libraryfinder.config.MissingConfigException;
import com.libraryfinder.dao.ApiUsageDao;
import com.libraryfinder.util.Times;

/**
 * 하루 호출 상한 (api_usage 테이블, 한국 날짜 기준). 상한은 환경변수 D4L_DAILY_CAP (기본 500).
 *
 * 정보나루의 실제 일일 한도는 공개되어 있지 않다 (VERIFY.md) — 그래서 앱이 스스로 상한을 둔다.
 * DB 문제로 셀 수 없을 때는 막지 않는다 (그 경우 수집·저장도 어차피 실패하고, 상한은 보호 장치일 뿐이다).
 */
public class DailyCapBudget implements ApiBudget {

    private static final Logger LOG = Logger.getLogger(DailyCapBudget.class.getName());

    /** api_usage에 대한 접근 (테스트에서는 가짜로 바꾼다). */
    public interface Counter {
        /** 오늘 호출 수가 cap보다 작으면 1 늘리고 true, 아니면 false. */
        boolean tryUse(LocalDate day, int cap) throws SQLException;
    }

    private final Counter counter;
    private final Supplier<LocalDate> today;
    private final int cap;

    public DailyCapBudget() {
        this(new ApiUsageDao(), () -> Times.now().toLocalDate(), AppConfig.dailyCap());
    }

    DailyCapBudget(Counter counter, Supplier<LocalDate> today, int cap) {
        this.counter = counter;
        this.today = today;
        this.cap = cap;
    }

    @Override
    public void acquire() throws ApiException {
        boolean ok;
        try {
            ok = counter.tryUse(today.get(), cap);
        } catch (SQLException | MissingConfigException e) {
            LOG.warning("정보나루 호출 수를 세지 못해 상한 없이 진행합니다: " + e.getMessage());
            return;
        }
        if (!ok) {
            throw new ApiException(Kind.QUOTA, "오늘 이 서비스가 쓸 수 있는 정보나루 조회량(하루 " + cap
                    + "회)을 다 썼습니다. 이미 받아 둔 결과는 그대로 볼 수 있고, 내일(한국 시간 0시 이후) 다시 조회할 수 있습니다.");
        }
    }

    public int getCap() {
        return cap;
    }
}
