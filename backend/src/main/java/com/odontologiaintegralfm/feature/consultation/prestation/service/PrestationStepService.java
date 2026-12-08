package com.odontologiaintegralfm.feature.consultation.prestation.service;


import com.odontologiaintegralfm.feature.consultation.prestation.model.PrestationStep;
import com.odontologiaintegralfm.feature.consultation.prestation.repository.IPrestationStepRepository;
import com.odontologiaintegralfm.shared.enums.LogLevel;
import com.odontologiaintegralfm.shared.exception.NotFoundException;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class PrestationStepService {

    private final IPrestationStepRepository prestationStepRepository;

    PrestationStepService(IPrestationStepRepository prestationStepRepository) {
        this.prestationStepRepository = prestationStepRepository;
    }


    public List<PrestationStep> findAllPrestationStepsByPrestation(Long prestationId){
        return this.prestationStepRepository.findByPrestationId(prestationId);
    }



    /** Obtiene por lote los steps del catálogo. Si falta alguno arroja la misma excepción que {@link #findById(Long)} (REQ-021, D-40). */
    public List<PrestationStep> findAllByIds(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        List<PrestationStep> found = prestationStepRepository.findAllById(ids);
        Set<Long> foundIds = found.stream().map(PrestationStep::getId).collect(Collectors.toSet());
        for (Long id : new LinkedHashSet<>(ids)) {
            if (!foundIds.contains(id)) {
                throw new NotFoundException("exception.prestationStepService.notFound.user", null, "exception.prestationStepService.notFound.log", new Object[]{id, "PrestationStepService", "findAllByIds"}, LogLevel.ERROR);
            }
        }
        return found;
    }

    public PrestationStep findById(Long id) {
        return prestationStepRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("exception.prestationStepService.notFound.user", null, "exception.prestationStepService.notFound.log", new Object[]{id, "PrestationStepService", "findById"}, LogLevel.ERROR));
    }




}
