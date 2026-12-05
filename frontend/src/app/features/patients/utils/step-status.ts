import { CatalogPrestationStep } from "../data/interfaces/catalog-tree.interface";
import { DraftStep } from "../data/interfaces/consultation-draft.interface";
import { StepStatusEnum } from "./enums/consultation-instance.enum";

export const STEP_STATUS_LABEL: Record<StepStatusEnum, string> = {
  [StepStatusEnum.IN_PROGRESS]: "En curso",
  [StepStatusEnum.FINISHED]: "Finalizado",
  [StepStatusEnum.OMITTED]: "Omitido",
  [StepStatusEnum.REPLACED]: "Reemplazado",
  [StepStatusEnum.CANCELED]: "Cancelado",
};

/** A step is resolved when it was finished or skipped: the next one may move. */
export const isResolved = (s: StepStatusEnum | null | undefined) => s === StepStatusEnum.FINISHED || s === StepStatusEnum.OMITTED;

export const sortSteps = (steps: CatalogPrestationStep[]) => [...steps].sort((a, b) => a.position - b.position);

/** First step in progress, the rest untouched. Aligned with `sortSteps`. */
export const defaultStatuses = (count: number): (StepStatusEnum | null)[] =>
  Array.from({ length: count }, (_, i) => (i === 0 ? StepStatusEnum.IN_PROGRESS : null));

/** Steps the user set, as the draft that goes to the request. */
export const toDraftSteps = (steps: CatalogPrestationStep[], statuses: (StepStatusEnum | null)[]): DraftStep[] =>
  sortSteps(steps).flatMap((s, i) => (statuses[i] ? [{ stepId: s.id, label: s.label, status: statuses[i]! }] : []));

/** Classes of the colored dot that marks a step in a tree (null = pending). */
export const stepDotClass = (status: StepStatusEnum | null): string =>
  (
    {
      [StepStatusEnum.FINISHED]: "status-finished bg-(--status)",
      [StepStatusEnum.IN_PROGRESS]: "status-waiting bg-(--status)",
      [StepStatusEnum.CANCELED]: "status-canceled bg-(--status)",
    } as Record<string, string>
  )[status ?? ""] ?? "bg-muted-foreground/40";
