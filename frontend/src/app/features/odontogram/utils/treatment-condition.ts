import { TreatmentConditionEnum } from "./enums/treatment.enum";

/** Display label and color token for each condition key. */
export const TREATMENT_CONDITIONS: Record<TreatmentConditionEnum, { label: string; color: string }> = {
  [TreatmentConditionEnum.PREEXISTING]: { label: "Preexistente", color: "var(--input)" },
  [TreatmentConditionEnum.REQUIRED]: { label: "Requerida", color: "var(--primary)" },
  [TreatmentConditionEnum.IN_PROGRESS]: { label: "En curso", color: "var(--primary)" },
  [TreatmentConditionEnum.FINISHED]: { label: "Finalizada", color: "var(--success)" },
  [TreatmentConditionEnum.REPLACED]: { label: "Reemplazada", color: "var(--muted-foreground)" },
  [TreatmentConditionEnum.CANCELED]: { label: "Cancelada", color: "var(--destructive)" },
};

export const conditionLabel = (c: TreatmentConditionEnum) => TREATMENT_CONDITIONS[c].label;
export const conditionColor = (c: TreatmentConditionEnum) => TREATMENT_CONDITIONS[c].color;
