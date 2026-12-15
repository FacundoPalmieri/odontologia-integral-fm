package com.odontologiaintegralfm.feature.appointmentscheduling.dentistlock.dto;


import jakarta.validation.constraints.NotNull;

public record DentistCalendarLockRequestUpdateDTO(

        @NotNull(message = "dentistCalendarLockRequestUpdateDTO.idDentistCalendarLock.empty")
        Long idDentistCalendarLock,

        String observationUpdate

) {
}
