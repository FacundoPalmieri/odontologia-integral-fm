import { TreatmentDto } from "../../../odontogram/data/dtos/treatment.dto";
import { PrestationScopeEnum } from "../../utils/enums/consultation-instance.enum";

/** Response of GET /api/consultation-instance/catalog-tree: the dentist's specialty catalog. */
export interface CatalogTreeResponse {
  treatments: TreatmentWithPrestationTypes[];
  /** Located by `allowedScopes`, or by the origin treatment when `requiresOriginTreatment`. */
  prestationTypesWithoutTreatment: PrestationTypeWithSteps[];
}

export interface TreatmentWithPrestationTypes {
  treatment: TreatmentDto;
  prestationTypes: PrestationTypeWithSteps[];
}

export interface PrestationTypeWithSteps {
  id: number;
  /** Stable key, e.g. 'SPLINTING'. */
  name: string;
  label: string;
  isUnique: boolean;
  /** Max teeth allowed; null = no limit. */
  maxTooth: number | null;
  requiresOriginTreatment: boolean;
  /** Empty = the type has no own location (only origin treatment). */
  allowedScopes: PrestationScopeEnum[];
  price: number;
  steps: CatalogPrestationStep[];
}

/** `id` is the PrestationStep id sent as-is to the create endpoint. */
export interface CatalogPrestationStep {
  id: number;
  name: string;
  label: string;
  required: boolean;
  position: number;
}
