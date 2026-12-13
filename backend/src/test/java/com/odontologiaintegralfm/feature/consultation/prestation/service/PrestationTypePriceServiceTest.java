package com.odontologiaintegralfm.feature.consultation.prestation.service;

import com.odontologiaintegralfm.feature.consultation.prestation.model.PrestationType;
import com.odontologiaintegralfm.feature.consultation.prestation.model.PrestationTypePrice;
import com.odontologiaintegralfm.feature.consultation.prestation.repository.IPrestationTypePriceRepository;
import com.odontologiaintegralfm.shared.exception.AppException;
import com.odontologiaintegralfm.shared.exception.ConflictException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.entry;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests de PrestationTypePriceService.pricesAtDate (REQ-021, D-13).
 *
 * El repositorio se mockea. PrestationTypePrice y PrestationType son datos de entrada que el service solo lee: se
 * mockean, con sus getters en lenient porque son datos del fixture (el service puede no leerlos todos).
 */
@ExtendWith(MockitoExtension.class)
@Tag("unit")
class PrestationTypePriceServiceTest {

    /** Lunes 2026-11-30: el día del precio que se pide. */
    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 30);

    @Mock
    private IPrestationTypePriceRepository prestationTypePriceRepository;

    private PrestationTypePriceService service;

    @BeforeEach
    void setUp() {
        service = new PrestationTypePriceService(prestationTypePriceRepository);
    }

    private static PrestationTypePrice price(long prestationTypeId, BigDecimal amount) {
        PrestationType type = mock(PrestationType.class);
        lenient().when(type.getId()).thenReturn(prestationTypeId);
        PrestationTypePrice price = mock(PrestationTypePrice.class);
        lenient().when(price.getPrestationType()).thenReturn(type);
        lenient().when(price.getPrice()).thenReturn(amount);
        return price;
    }

    /**
     * CASO: cada tipo pedido (4 y 5) tiene un solo precio vigente el lunes: 8000 y 12000.
     * Regla: D-13 — el precio de un tipo es el único vigente a la fecha pedida, leído en una sola consulta.
     * Validación: el mapa es exactamente {4: 8000, 5: 12000} y findAllPricesAtDate(lunes) se llamó una sola vez.
     */
    @Test
    void pricesAtDate_oneActivePricePerType_returnsMap() {
        BigDecimal price4 = new BigDecimal("8000");
        BigDecimal price5 = new BigDecimal("12000");
        List<PrestationTypePrice> prices = List.of(price(4L, price4), price(5L, price5));
        when(prestationTypePriceRepository.findAllPricesAtDate(MONDAY)).thenReturn(prices);

        Map<Long, BigDecimal> result = service.pricesAtDate(List.of(4L, 5L), MONDAY);

        assertThat(result).containsOnly(entry(4L, price4), entry(5L, price5));
        verify(prestationTypePriceRepository).findAllPricesAtDate(MONDAY);
    }

    /**
     * CASO: el tipo 4 no tiene precio el lunes (el repositorio devuelve solo el del tipo 5) y se pide el 4.
     * Regla: D-13 — un tipo pedido sin precio vigente se rechaza.
     * Validación: ConflictException con clave de usuario exception.currentPrice.user y argumentos de usuario [4].
     */
    @Test
    void pricesAtDate_typeWithoutPrice_throwsConflict() {
        List<PrestationTypePrice> prices = List.of(price(5L, new BigDecimal("12000")));
        when(prestationTypePriceRepository.findAllPricesAtDate(MONDAY)).thenReturn(prices);

        assertThatThrownBy(() -> service.pricesAtDate(List.of(4L), MONDAY))
                .isInstanceOf(ConflictException.class)
                .satisfies(e -> {
                    AppException exception = (AppException) e;
                    assertThat(exception.getUserMessageKey()).isEqualTo("exception.currentPrice.user");
                    assertThat(exception.getUserArgs()).containsExactly(4L);
                });
    }

    /**
     * CASO: el tipo 4 tiene dos precios vigentes el lunes (8000 y 9000) y se pide el 4.
     * Regla: D-13 — más de un precio vigente para el mismo tipo se rechaza; no se elige uno.
     * Validación: ConflictException con clave de usuario exception.prestationTypePriceService.multiplePrices.user
     * y argumentos de usuario [4].
     */
    @Test
    void pricesAtDate_typeWithTwoPrices_throwsConflict() {
        List<PrestationTypePrice> prices =
                List.of(price(4L, new BigDecimal("8000")), price(4L, new BigDecimal("9000")));
        when(prestationTypePriceRepository.findAllPricesAtDate(MONDAY)).thenReturn(prices);

        assertThatThrownBy(() -> service.pricesAtDate(List.of(4L), MONDAY))
                .isInstanceOf(ConflictException.class)
                .satisfies(e -> {
                    AppException exception = (AppException) e;
                    assertThat(exception.getUserMessageKey())
                            .isEqualTo("exception.prestationTypePriceService.multiplePrices.user");
                    assertThat(exception.getUserArgs()).containsExactly(4L);
                });
    }

    /**
     * CASO: el repositorio devuelve 2 precios del tipo 9 y 1 del tipo 4; se pide solo el 4.
     * Regla: D-13 — solo se validan los tipos pedidos; un tipo ajeno con dos precios no molesta.
     * Validación: no lanza y el mapa es exactamente {4: precio del tipo 4}.
     */
    @Test
    void pricesAtDate_typeNotRequestedWithTwoPrices_doesNotThrow() {
        BigDecimal price4 = new BigDecimal("8000");
        List<PrestationTypePrice> prices =
                List.of(price(9L, new BigDecimal("500")), price(9L, new BigDecimal("600")), price(4L, price4));
        when(prestationTypePriceRepository.findAllPricesAtDate(MONDAY)).thenReturn(prices);

        assertThatCode(() -> service.pricesAtDate(List.of(4L), MONDAY)).doesNotThrowAnyException();
        assertThat(service.pricesAtDate(List.of(4L), MONDAY)).containsOnly(entry(4L, price4));
    }
}
