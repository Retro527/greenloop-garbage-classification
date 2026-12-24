package com.greenloop.service;

import com.greenloop.common.BizException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderAppointmentValidationTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 24);

    @Test
    void rejectsAnElapsedSlotToday() {
        assertSlotRejected(TODAY.atTime(15, 0), "09:00-12:00",
                "预约时段需至少提前 2 小时");
    }

    @Test
    void rejectsASlotStartingWithinTwoHours() {
        assertSlotRejected(TODAY.atTime(12, 1), "14:00-18:00",
                "预约时段需至少提前 2 小时");
    }

    @Test
    void acceptsASlotStartingExactlyTwoHoursLater() {
        assertThatCode(() -> OrderService.validateAppointment(TODAY, "14:00-18:00", TODAY.atTime(12, 0)))
                .doesNotThrowAnyException();
    }

    @Test
    void acceptsALaterSlotTodayWhenItIsAtLeastTwoHoursAway() {
        assertThatCode(() -> OrderService.validateAppointment(TODAY, "19:00-21:00", TODAY.atTime(12, 0)))
                .doesNotThrowAnyException();
    }

    @Test
    void acceptsTheEarliestSlotTomorrow() {
        assertThatCode(() -> OrderService.validateAppointment(TODAY.plusDays(1), "09:00-12:00", TODAY.atTime(23, 30)))
                .doesNotThrowAnyException();
    }

    @Test
    void rejectsACompletelyElapsedDateBeforeCheckingTheSlot() {
        assertThatThrownBy(() -> OrderService.validateAppointment(TODAY.minusDays(1), "invalid", TODAY.atTime(9, 0)))
                .isInstanceOf(BizException.class)
                .hasMessage("预约日期不能早于今天");
    }

    @Test
    void keepsTheSevenDayBookingWindow() {
        assertThatCode(() -> OrderService.validateAppointment(TODAY.plusDays(7), "09:00-12:00", TODAY.atTime(9, 0)))
                .doesNotThrowAnyException();
        assertThatThrownBy(() -> OrderService.validateAppointment(TODAY.plusDays(8), "09:00-12:00", TODAY.atTime(9, 0)))
                .isInstanceOf(BizException.class)
                .hasMessage("最多只能预约未来 7 天");
    }

    @Test
    void rejectsSlotsOutsideThePublishedSchedule() {
        assertThatThrownBy(() -> OrderService.validateAppointment(TODAY.plusDays(1), "12:00-14:00", TODAY.atTime(9, 0)))
                .isInstanceOf(BizException.class)
                .satisfies(ex -> {
                    BizException biz = (BizException) ex;
                    assertThat(biz.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(biz.getMessage()).isEqualTo("预约时段不合法");
                });
    }

    private void assertSlotRejected(LocalDateTime now, String slot, String message) {
        assertThatThrownBy(() -> OrderService.validateAppointment(TODAY, slot, now))
                .isInstanceOf(BizException.class)
                .hasMessage(message);
    }
}
