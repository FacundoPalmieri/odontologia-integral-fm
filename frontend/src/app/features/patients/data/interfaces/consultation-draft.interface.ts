import { Scope } from "./consultation-instance.interface";
import { DraftDiscount } from "./discount.interface";
import { StepStatusEnum } from "../../utils/enums/consultation-instance.enum";

/** Step of a new prestation: catalog step id + the status chosen in the consultation. */
export interface DraftStep {
  stepId: number;
  label: string;
  status: StepStatusEnum;
}

/**
 * Prosthesis a repair acts on: a saved treatment (`instanceId`) or one that is born in this same consultation (`draftId`,
 * sent as `tempId`). `label` is what the user sees.
 */
export interface OriginRef {
  instanceId?: number;
  draftId?: string;
  label: string;
  /** Catalog name of the treatment (drafts only), to offer a repair just the prostheses of its own treatment. */
  treatmentName?: string;
}

/** New prestation not yet saved (hangs from a new treatment or has its own location). */
export interface DraftPrestation {
  prestationTypeId: number;
  label: string;
  price: number;
  isUnique: boolean;
  steps: DraftStep[];
  /** Prosthesis of origin, for the types that need one. */
  origin?: OriginRef;
  discount?: DraftDiscount;
}

/**
 * New prestation that does not hang from a new treatment: it has its own location (`scope`), acts only on a prosthesis
 * (`origin`), or hangs from a treatment the patient already has (`treatmentInstanceId`).
 */
export interface StandalonePrestation extends DraftPrestation {
  scope?: Scope;
  /** Saved treatment it hangs from. */
  treatmentInstanceId?: number;
  /** Display only, for the saved treatment: its name and location. */
  treatmentLabel?: string;
  locationLabel?: string;
}
