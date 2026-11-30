import { PrestationScopeEnum, QuadrantEnum, ToothEnum } from "./enums/consultation-instance.enum";

const range = (from: number, to: number) => Array.from({ length: Math.abs(to - from) + 1 }, (_, i) => from + Math.sign(to - from) * i);

/** Teeth of each quadrant in arch order (from the back to the midline for the right side, from the midline to the back for the left). */
export const QUADRANT_TEETH: Record<QuadrantEnum, number[]> = {
  [QuadrantEnum.UPPER_RIGHT]: range(18, 11),
  [QuadrantEnum.UPPER_LEFT]: range(21, 28),
  [QuadrantEnum.LOWER_LEFT]: range(31, 38),
  [QuadrantEnum.LOWER_RIGHT]: range(48, 41),
  [QuadrantEnum.UPPER_RIGHT_TEMPORARY]: range(55, 51),
  [QuadrantEnum.UPPER_LEFT_TEMPORARY]: range(61, 65),
  [QuadrantEnum.LOWER_LEFT_TEMPORARY]: range(71, 75),
  [QuadrantEnum.LOWER_RIGHT_TEMPORARY]: range(85, 81),
};

/** The four arches in anatomical order (crossing the midline). Contiguity is evaluated inside one arch. */
export const ARCHES: number[][] = [
  [...QUADRANT_TEETH.UPPER_RIGHT, ...QUADRANT_TEETH.UPPER_LEFT],
  [...QUADRANT_TEETH.LOWER_RIGHT, ...QUADRANT_TEETH.LOWER_LEFT],
  [...QUADRANT_TEETH.UPPER_RIGHT_TEMPORARY, ...QUADRANT_TEETH.UPPER_LEFT_TEMPORARY],
  [...QUADRANT_TEETH.LOWER_RIGHT_TEMPORARY, ...QUADRANT_TEETH.LOWER_LEFT_TEMPORARY],
];
export const ALL_TEETH = ARCHES.flat();

/** Upper teeth belong to quadrants 1, 2, 5 and 6. */
const isUpper = (tooth: number) => [1, 2, 5, 6].includes(Math.floor(tooth / 10));
const sameSet = (a: number[], b: number[]) => a.length === b.length && a.every((t) => b.includes(t));

export const toApiTooth = (n: number) => `T${n}` as ToothEnum;

/**
 * Rules of the backend for a list of teeth (so the user fixes them before sending).
 * `maxTooth` null = no limit; `contiguous` is for SPLINTING (adjacent teeth of the same arch, midline crossing allowed).
 */
export function validateTeeth(teeth: number[], maxTooth: number | null, contiguous: boolean): string | null {
  if (!teeth.length) return "Seleccioná al menos un diente.";
  if (maxTooth !== null && teeth.length > maxTooth) return `Esta prestación admite hasta ${maxTooth} diente${maxTooth === 1 ? "" : "s"}.`;
  if (maxTooth !== null && maxTooth > 1 && new Set(teeth.map(isUpper)).size > 1) return "Los dientes deben ser del mismo maxilar.";

  const wholeQuadrant = Object.values(QUADRANT_TEETH).some((q) => sameSet(teeth, q));
  const wholeMaxillary = ARCHES.some((a) => sameSet(teeth, a));
  if (wholeQuadrant || wholeMaxillary) return "Esos dientes completan un cuadrante o un maxilar: elegí ese nivel de ubicación.";

  if (contiguous) {
    const arch = ARCHES.find((a) => teeth.every((t) => a.includes(t)));
    const positions = teeth.map((t) => arch?.indexOf(t) ?? -1).sort((a, b) => a - b);
    if (!arch || positions.some((p, i) => i > 0 && p !== positions[i - 1] + 1)) return "Los dientes deben ser contiguos.";
  }
  return null;
}

export const SCOPE_LEVEL_LABEL: Record<PrestationScopeEnum, string> = {
  [PrestationScopeEnum.TOOTH]: "Diente",
  [PrestationScopeEnum.TOOTH_FACE]: "Cara dental",
  [PrestationScopeEnum.QUADRANT]: "Cuadrante",
  [PrestationScopeEnum.MAXILLARY]: "Maxilar",
  [PrestationScopeEnum.FULL_MOUTH]: "Boca completa",
};
