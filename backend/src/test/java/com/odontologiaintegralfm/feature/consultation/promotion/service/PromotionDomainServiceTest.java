package com.odontologiaintegralfm.feature.consultation.promotion.service;

import com.odontologiaintegralfm.feature.consultation.promotion.enums.DiscountType;
import com.odontologiaintegralfm.feature.consultation.promotion.enums.PromotionStatus;
import com.odontologiaintegralfm.feature.consultation.promotion.model.Promotion;
import com.odontologiaintegralfm.feature.consultation.promotion.service.PromotionDomainService;
import com.odontologiaintegralfm.shared.exception.AppException;
import com.odontologiaintegralfm.shared.exception.BadRequestException;
import com.odontologiaintegralfm.shared.exception.ConflictException;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@Tag("unit")
class PromotionDomainServiceTest {

    private final PromotionDomainService domainService = new PromotionDomainService();

    /**
     * CASO: finishedAt seteado con startDate/endDate que darían ACTIVE si se ignorara finishedAt.
     * Regla: finishedAt tiene prioridad absoluta sobre el cálculo por fechas (ADR-0025).
     * Validación: resolveStatus devuelve FINISHED.
     */
    @Test
    void resolveStatus_whenFinishedAtSet_takesPriorityOverActiveDates() {
        LocalDate startDate = LocalDate.now().minusDays(5);
        LocalDate endDate = LocalDate.now().plusDays(5);
        LocalDateTime finishedAt = LocalDateTime.now().minusHours(1);

        PromotionStatus status = domainService.resolveStatus(startDate, endDate, finishedAt);

        assertThat(status).isEqualTo(PromotionStatus.FINISHED);
    }

    /**
     * CASO: finishedAt seteado con startDate posterior a hoy (daría NOT_STARTED si se ignorara finishedAt).
     * Regla: cubre el corte manual de una promoción finalizada antes de arrancar.
     * Validación: resolveStatus devuelve FINISHED.
     */
    @Test
    void resolveStatus_whenFinishedAtSet_takesPriorityOverNotStartedDates() {
        LocalDate startDate = LocalDate.now().plusDays(5);
        LocalDate endDate = LocalDate.now().plusDays(10);
        LocalDateTime finishedAt = LocalDateTime.now().minusHours(1);

        PromotionStatus status = domainService.resolveStatus(startDate, endDate, finishedAt);

        assertThat(status).isEqualTo(PromotionStatus.FINISHED);
    }

    /**
     * CASO: finishedAt = null, endDate anterior a hoy (vencimiento natural).
     * Adaptación de resolveStatus_whenEndDateBeforeToday_returnsFinished con el nuevo parámetro.
     * Validación: resolveStatus devuelve FINISHED.
     */
    @Test
    void resolveStatus_whenFinishedAtNullAndEndDateBeforeToday_returnsFinished() {
        LocalDate startDate = LocalDate.now().minusDays(10);
        LocalDate endDate = LocalDate.now().minusDays(1);

        PromotionStatus status = domainService.resolveStatus(startDate, endDate, null);

        assertThat(status).isEqualTo(PromotionStatus.FINISHED);
    }

    /**
     * CASO: finishedAt = null, startDate posterior a hoy.
     * Validación: resolveStatus devuelve NOT_STARTED.
     */
    @Test
    void resolveStatus_whenStartDateAfterToday_returnsNotStarted() {
        LocalDate startDate = LocalDate.now().plusDays(1);
        LocalDate endDate = LocalDate.now().plusDays(10);

        PromotionStatus status = domainService.resolveStatus(startDate, endDate, null);

        assertThat(status).isEqualTo(PromotionStatus.NOT_STARTED);
    }

    /**
     * CASO: finishedAt = null, startDate == hoy (boundary).
     * Regla: startDate <= hoy, no <.
     * Validación: resolveStatus devuelve ACTIVE.
     */
    @Test
    void resolveStatus_whenStartDateEqualsToday_returnsActive() {
        LocalDate startDate = LocalDate.now();
        LocalDate endDate = LocalDate.now().plusDays(10);

        PromotionStatus status = domainService.resolveStatus(startDate, endDate, null);

        assertThat(status).isEqualTo(PromotionStatus.ACTIVE);
    }

    /**
     * CASO: finishedAt = null, hoy está estrictamente entre startDate y endDate.
     * Validación: resolveStatus devuelve ACTIVE.
     */
    @Test
    void resolveStatus_whenTodayBetweenStartAndEnd_returnsActive() {
        LocalDate startDate = LocalDate.now().minusDays(5);
        LocalDate endDate = LocalDate.now().plusDays(5);

        PromotionStatus status = domainService.resolveStatus(startDate, endDate, null);

        assertThat(status).isEqualTo(PromotionStatus.ACTIVE);
    }

    /**
     * CASO: finishedAt = null, endDate == hoy (boundary).
     * Regla: endDate >= hoy, no > — confirmado con el dev como bug más probable en producción.
     * Validación: resolveStatus devuelve ACTIVE.
     */
    @Test
    void resolveStatus_whenEndDateEqualsToday_returnsActive() {
        LocalDate startDate = LocalDate.now().minusDays(5);
        LocalDate endDate = LocalDate.now();

        PromotionStatus status = domainService.resolveStatus(startDate, endDate, null);

        assertThat(status).isEqualTo(PromotionStatus.ACTIVE);
    }

    /**
     * CASO: discountType=PERCENTAGE con value por debajo del mínimo (0).
     * Validación: Lanza BadRequestException.
     */
    @Test
    void validateValueRange_whenPercentageBelowMinimum_throwsBadRequestException() {
        assertThatThrownBy(() -> domainService.validateValueRange(DiscountType.PERCENTAGE, BigDecimal.ZERO))
                .isInstanceOf(BadRequestException.class);
    }

    /**
     * CASO: discountType=PERCENTAGE con value por encima del máximo (101).
     * Validación: Lanza BadRequestException.
     */
    @Test
    void validateValueRange_whenPercentageAboveMaximum_throwsBadRequestException() {
        assertThatThrownBy(() -> domainService.validateValueRange(DiscountType.PERCENTAGE, BigDecimal.valueOf(101)))
                .isInstanceOf(BadRequestException.class);
    }

    /**
     * CASO: discountType=FIXED con value por debajo del mínimo (0).
     * Validación: Lanza BadRequestException.
     */
    @Test
    void validateValueRange_whenFixedBelowMinimum_throwsBadRequestException() {
        assertThatThrownBy(() -> domainService.validateValueRange(DiscountType.FIXED, BigDecimal.ZERO))
                .isInstanceOf(BadRequestException.class);
    }

    /**
     * CASO: discountType=PERCENTAGE con value dentro de rango (50).
     * Validación: No lanza excepción.
     */
    @Test
    void validateValueRange_withValidPercentage_doesNotThrow() {
        assertThatCode(() -> domainService.validateValueRange(DiscountType.PERCENTAGE, BigDecimal.valueOf(50)))
                .doesNotThrowAnyException();
    }

    /**
     * CASO: discountType=FIXED con value dentro de rango (100).
     * Validación: No lanza excepción.
     */
    @Test
    void validateValueRange_withValidFixed_doesNotThrow() {
        assertThatCode(() -> domainService.validateValueRange(DiscountType.FIXED, BigDecimal.valueOf(100)))
                .doesNotThrowAnyException();
    }

    // ─── validateValidAt (REQ-021, D-13) ──────────────────────────────────────

    /** Martes 2026-12-01; el miércoles siguiente es 2026-12-02. */
    private static final LocalDate TUESDAY = LocalDate.of(2026, 12, 1);
    private static final LocalDate WEDNESDAY = LocalDate.of(2026, 12, 2);

    /** Promotion es un dato de entrada que el service solo lee: se mockean sus tres fechas. */
    private static Promotion promotion(LocalDate startDate, LocalDate endDate, LocalDateTime finishedAt) {
        Promotion promotion = mock(Promotion.class);
        when(promotion.getStartDate()).thenReturn(startDate);
        when(promotion.getEndDate()).thenReturn(endDate);
        when(promotion.getFinishedAt()).thenReturn(finishedAt);
        return promotion;
    }

    /**
     * CASO: "Marzo 20%" se corta el martes a las 10:00 (finishedAt) y la consulta de Marta es del martes a las 09:00.
     * El martes está dentro de startDate y endDate.
     * Regla: D-13 — con finishedAt, el momento se compara contra la hora de corte, no contra el día.
     * Validación: validateValidAt no lanza.
     */
    @Test
    void validateValidAt_momentBeforeFinishedAtSameDay_doesNotThrow() {
        Promotion promotion = promotion(TUESDAY.minusDays(5), TUESDAY.plusDays(5), TUESDAY.atTime(10, 0));

        assertThatCode(() -> domainService.validateValidAt(promotion, TUESDAY.atTime(9, 0)))
                .doesNotThrowAnyException();
    }

    /**
     * CASO: misma promoción cortada el martes a las 10:00; la consulta es del mismo martes a las 11:00.
     * Regla: D-13 — un momento posterior al corte ya no puede usar la promoción, aunque sea el mismo día.
     * Validación: ConflictException con clave de usuario exception.promotionDomainService.validateValidAt.user.
     */
    @Test
    void validateValidAt_momentAfterFinishedAtSameDay_throwsConflict() {
        Promotion promotion = promotion(TUESDAY.minusDays(5), TUESDAY.plusDays(5), TUESDAY.atTime(10, 0));

        assertThatThrownBy(() -> domainService.validateValidAt(promotion, TUESDAY.atTime(11, 0)))
                .isInstanceOf(ConflictException.class)
                .satisfies(e -> assertThat(((AppException) e).getUserMessageKey())
                        .isEqualTo("exception.promotionDomainService.validateValidAt.user"));
    }

    /**
     * CASO: la consulta está justo en el instante del corte (moment == finishedAt, martes 10:00).
     * Regla: D-13 — "no es posterior" incluye el instante exacto.
     * Validación: validateValidAt no lanza.
     */
    @Test
    void validateValidAt_momentExactlyAtFinishedAt_doesNotThrow() {
        LocalDateTime cut = TUESDAY.atTime(10, 0);
        Promotion promotion = promotion(TUESDAY.minusDays(5), TUESDAY.plusDays(5), cut);

        assertThatCode(() -> domainService.validateValidAt(promotion, cut)).doesNotThrowAnyException();
    }

    /**
     * CASO: la promoción empieza el miércoles (startDate) y la consulta es del martes a las 23:00; sin finishedAt.
     * Regla: D-13 — el día del momento tiene que ser igual o posterior a startDate.
     * Validación: lanza ConflictException.
     */
    @Test
    void validateValidAt_dayBeforeStartDate_throwsConflict() {
        Promotion promotion = promotion(WEDNESDAY, WEDNESDAY.plusDays(10), null);

        assertThatThrownBy(() -> domainService.validateValidAt(promotion, TUESDAY.atTime(23, 0)))
                .isInstanceOf(ConflictException.class);
    }

    /**
     * CASO: el último día de vigencia (endDate = martes) y la consulta es del martes a las 23:59; sin finishedAt.
     * Regla: D-13 — endDate se compara por día: el último día vale hasta la noche.
     * Validación: validateValidAt no lanza.
     */
    @Test
    void validateValidAt_lastDayOfEndDateAtNight_doesNotThrow() {
        Promotion promotion = promotion(TUESDAY.minusDays(10), TUESDAY, null);

        assertThatCode(() -> domainService.validateValidAt(promotion, TUESDAY.atTime(23, 59)))
                .doesNotThrowAnyException();
    }

    /**
     * CASO: endDate = martes y la consulta es del miércoles a las 00:00; sin finishedAt.
     * Regla: D-13 — el día siguiente a endDate ya no vale.
     * Validación: lanza ConflictException.
     */
    @Test
    void validateValidAt_dayAfterEndDate_throwsConflict() {
        Promotion promotion = promotion(TUESDAY.minusDays(10), TUESDAY, null);

        assertThatThrownBy(() -> domainService.validateValidAt(promotion, WEDNESDAY.atStartOfDay()))
                .isInstanceOf(ConflictException.class);
    }
}