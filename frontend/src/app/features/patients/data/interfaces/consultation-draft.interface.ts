import { Scope } from "./consultation-instance.interface";
import { StepStatusEnum } from "../../utils/enums/consultation-instance.enum";

/** Step of a new prestation: catalog step id + the status chosen in the consultation. */
export interface DraftStep {
  stepId: number;
  label: string;
  status: StepStatusEnum;
}

/** New prestation not yet saved (hangs from a new treatment or has its own location). */
export interface DraftPrestation {
  prestationTypeId: number;
  label: string;
  price: number;
  isUnique: boolean;
  steps: DraftStep[];
}

/** New prestation with its own location (no treatment). */
export interface StandalonePrestation extends DraftPrestation {
  scope: Scope;
}
