import { ToothFaceEnum } from "./enums/tooth-face.enum";

/** A whole tooth (no `face`) or a single face of a tooth picked in the odontogram. */
export interface SelectionItem {
  tooth: number;
  face?: ToothFaceEnum;
}

const FACE_LETTER: Record<ToothFaceEnum, string> = {
  [ToothFaceEnum.OCLUSAL]: "O",
  [ToothFaceEnum.VESTIBULAR]: "V",
  [ToothFaceEnum.LINGUAL]: "L",
  [ToothFaceEnum.PALATINO]: "P",
  [ToothFaceEnum.MESIAL]: "M",
  [ToothFaceEnum.DISTAL]: "D",
};

export const sameItem = (a: SelectionItem, b: SelectionItem) => a.tooth === b.tooth && a.face === b.face;

/** `T11` for a whole tooth, `T11-O` for a face. */
export const selectionLabel = ({ tooth, face }: SelectionItem) => `T${tooth}${face ? "-" + FACE_LETTER[face] : ""}`;
