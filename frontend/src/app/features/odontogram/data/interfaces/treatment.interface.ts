import { DraftPrestation } from "../../../patients/data/interfaces/consultation-draft.interface";
import {
  TreatmentEnum,
  TreatmentConditionEnum,
} from "../../utils/enums/treatment.enum";

export interface TreatmentInterfaceOld {
  name: TreatmentEnum;
  label: string;
  treatmentType: TreatmentConditionEnum;
  bridgeStart?: number;
  bridgeEnd?: number;
  faces?: string[];
  /** Id of the saved treatment instance; absent for treatments added in this consultation. */
  instanceId?: number;
  /** New prestations hanging from this treatment; when present the treatment goes without condition. */
  prestations?: DraftPrestation[];
}

export interface ShowTreatmentInterface {
  name: TreatmentEnum;
  label: string;
  faces?: string[];
  icons?: string[];
}
