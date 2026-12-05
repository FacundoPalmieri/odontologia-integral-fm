import { OdontogramInterface } from "../../odontogram/data/interfaces/odontogram.interface";
import { QuadrantEnum } from "./enums/consultation-instance.enum";
import { QUADRANT_TEETH } from "./scope-rules";

const teeth = (q: QuadrantEnum) => QUADRANT_TEETH[q].map((number) => ({ number }));

/** An odontogram with every tooth (permanent and temporary) and no treatments. */
export const emptyOdontogram = (): OdontogramInterface => ({
  upperTeethLeft: teeth(QuadrantEnum.UPPER_RIGHT),
  upperTeethRight: teeth(QuadrantEnum.UPPER_LEFT),
  lowerTeethLeft: teeth(QuadrantEnum.LOWER_RIGHT),
  lowerTeethRight: teeth(QuadrantEnum.LOWER_LEFT),
  temporaryUpperLeft: teeth(QuadrantEnum.UPPER_RIGHT_TEMPORARY),
  temporaryUpperRight: teeth(QuadrantEnum.UPPER_LEFT_TEMPORARY),
  temporaryLowerLeft: teeth(QuadrantEnum.LOWER_RIGHT_TEMPORARY),
  temporaryLowerRight: teeth(QuadrantEnum.LOWER_LEFT_TEMPORARY),
});
