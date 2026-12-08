package com.odontologiaintegralfm.feature.consultation.prestation.service;

import com.odontologiaintegralfm.feature.consultation.prestation.dto.PrestationTypeResponseDTO;
import com.odontologiaintegralfm.feature.consultation.prestation.mapper.PrestationTypeMapper;
import com.odontologiaintegralfm.feature.consultation.prestation.model.PrestationType;
import com.odontologiaintegralfm.feature.consultation.prestation.repository.IPrestationTypePriceRepository;
import com.odontologiaintegralfm.feature.consultation.prestation.repository.IPrestationTypeRepository;
import com.odontologiaintegralfm.shared.dto.Response;
import com.odontologiaintegralfm.shared.enums.LogLevel;
import com.odontologiaintegralfm.shared.exception.DataBaseException;
import com.odontologiaintegralfm.shared.exception.NotFoundException;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.CannotCreateTransactionException;

import java.time.LocalDate;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class PrestationTypeService {

    private final IPrestationTypeRepository prestationTypeRepository;
    private final IPrestationTypePriceRepository prestationTypePriceRepository;
    private final PrestationTypeMapper prestationTypeMapper;

    PrestationTypeService(IPrestationTypeRepository prestationTypeRepository,
                          IPrestationTypePriceRepository prestationTypePriceRepository,
                          PrestationTypeMapper prestationTypeMapper) {
        this.prestationTypeRepository = prestationTypeRepository;
        this.prestationTypePriceRepository = prestationTypePriceRepository;
        this.prestationTypeMapper = prestationTypeMapper;
    }

    public PrestationType findById(Long id) {
        return prestationTypeRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("exception.prestationTypeService.notFound.user",null,"exception.prestationTypeService.notFound.log", new Object[]{id, "prestationTypeService","findById"}, LogLevel.ERROR));
    }

    /**
     * Obtiene por lote los tipos con sus especialidades, sus ubicaciones admitidas y los tratamientos de su catálogo
     * cargados, para que las validaciones no lean colecciones perezosas. Son tres consultas por lote sobre la misma
     * sesión: no dependen de cuántos tipos se piden (REQ-021, D-40, T-02). Si falta alguno arroja la misma excepción
     * que {@link #findById(Long)}.
     */
    @Transactional(readOnly = true)
    public List<PrestationType> findAllByIds(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        List<PrestationType> found = prestationTypeRepository.findAllWithSpecialtiesByIdIn(ids);
        Set<Long> foundIds = found.stream().map(PrestationType::getId).collect(Collectors.toSet());
        for (Long id : new LinkedHashSet<>(ids)) {
            if (!foundIds.contains(id)) {
                throw new NotFoundException("exception.prestationTypeService.notFound.user",null,"exception.prestationTypeService.notFound.log", new Object[]{id, "prestationTypeService","findAllByIds"}, LogLevel.ERROR);
            }
        }
        prestationTypeRepository.findAllWithAllowedScopesByIdIn(ids);
        prestationTypeRepository.findAllWithTreatmentsByIdIn(ids);
        return found;
    }

    @Transactional(readOnly = true)
    public Response<List<PrestationTypeResponseDTO>> getAll() {
        try {
            List<PrestationTypeResponseDTO> prestations = prestationTypeMapper.toDTO(
                    prestationTypePriceRepository.findAllActive(LocalDate.now())
            );
            return new Response<>(true, null, prestations);
        } catch (DataAccessException | CannotCreateTransactionException e) {
            throw new DataBaseException(e, "PrestationTypeService", null, null, "getAll");
        }
    }
}
