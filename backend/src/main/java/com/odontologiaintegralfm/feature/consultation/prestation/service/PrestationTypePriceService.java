package com.odontologiaintegralfm.feature.consultation.prestation.service;

import com.odontologiaintegralfm.feature.consultation.prestation.model.PrestationTypePrice;
import com.odontologiaintegralfm.feature.consultation.prestation.repository.IPrestationTypePriceRepository;
import com.odontologiaintegralfm.shared.enums.LogLevel;
import com.odontologiaintegralfm.shared.exception.ConflictException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Service
public class PrestationTypePriceService {

    private IPrestationTypePriceRepository  prestationTypePriceRepository;

    PrestationTypePriceService(IPrestationTypePriceRepository prestationTypePriceRepository) {
        this.prestationTypePriceRepository = prestationTypePriceRepository;
    }

    public PrestationTypePrice currentPrice(Long prestationTypeId) {
        return prestationTypePriceRepository.currentPrice(prestationTypeId)
                 .orElseThrow(() -> new ConflictException("exception.currentPrice.user", new Object[]{prestationTypeId}, "exception.currentPrice.log", new Object[]{prestationTypeId,"PrestationTypePriceService","currentPrice"}, LogLevel.ERROR));
    }

    /**
     * Precio vigente a {@code date} de cada tipo pedido, en una sola lectura (REQ-021, D-13, T-08). Solo se validan los
     * tipos pedidos: sin precio o con más de uno es 409. Recorre los tipos en orden de id para que el error sea estable.
     */
    public Map<Long, BigDecimal> pricesAtDate(Collection<Long> prestationTypeIds, LocalDate date) {
        Map<Long, List<BigDecimal>> pricesByType = prestationTypePriceRepository.findAllPricesAtDate(date).stream()
                .collect(Collectors.groupingBy(
                        (PrestationTypePrice price) -> price.getPrestationType().getId(),
                        Collectors.mapping(PrestationTypePrice::getPrice, Collectors.toList())));

        Map<Long, BigDecimal> resolved = new HashMap<>();
        for (Long id : new TreeSet<>(prestationTypeIds)) {
            List<BigDecimal> prices = pricesByType.get(id);
            if (prices == null || prices.isEmpty()) {
                throw new ConflictException("exception.currentPrice.user", new Object[]{id},
                        "exception.currentPrice.log", new Object[]{id, "PrestationTypePriceService", "pricesAtDate"}, LogLevel.ERROR);
            }
            if (prices.size() > 1) {
                throw new ConflictException("exception.prestationTypePriceService.multiplePrices.user", new Object[]{id},
                        "exception.prestationTypePriceService.multiplePrices.log", new Object[]{id, date, "PrestationTypePriceService", "pricesAtDate"}, LogLevel.ERROR);
            }
            resolved.put(id, prices.get(0));
        }
        return resolved;
    }
}
