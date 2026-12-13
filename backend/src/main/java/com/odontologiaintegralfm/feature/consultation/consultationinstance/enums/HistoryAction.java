package com.odontologiaintegralfm.feature.consultation.consultationinstance.enums;

/**
 * Qué hacer con la fila de historial de una entidad en esta consulta cuando una corrección cambia su estado final (D-28).
 */
public enum HistoryAction {
    /** No se toca ninguna fila. */
    NONE,
    /** La fila viva de esta consulta se da de baja porque repite el estado anterior. */
    DISABLE_ROW,
    /** La fila viva de esta consulta se edita en el lugar. */
    EDIT_ROW,
    /** La fila deshabilitada de esta consulta se vuelve a habilitar con el estado nuevo. */
    ENABLE_ROW,
    /** La entidad nació en este PUT: se crea su fila. */
    CREATE_ROW
}
