import { TreatmentConditionEnum } from "../../utils/enums/treatment.enum";

export interface TreatmentDto {
  id: number;
  name: string;
  label: string;
  conditions: TreatmentConditionEnum[];
}
