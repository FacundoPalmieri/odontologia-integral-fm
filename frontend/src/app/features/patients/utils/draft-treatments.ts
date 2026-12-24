import { OdontogramInterface } from "../../odontogram/data/interfaces/odontogram.interface";
import { ToothInterface } from "../../odontogram/data/interfaces/tooth.interface";
import { TreatmentInterfaceOld } from "../../odontogram/data/interfaces/treatment.interface";
import { selectionLabel } from "../../odontogram/utils/odontogram-selection";
import { ToothFaceEnum } from "../../odontogram/utils/enums/tooth-face.enum";

/** A treatment added in this consultation (not saved yet) at one location: one per face for a by-face treatment. */
export interface DraftTreatmentRow {
  treatment: TreatmentInterfaceOld;
  scopeLabel: string;
}

/** New treatments of the odontogram; a treatment over several teeth sits on each of them, so it is taken once. */
export function draftTreatments(odontogram: OdontogramInterface): DraftTreatmentRow[] {
  const seen = new Set<string>();
  return (Object.values(odontogram).flat() as ToothInterface[]).flatMap((tooth) =>
    (tooth.treatments ?? [])
      .filter((t) => !t.instanceId && !(t.teeth?.length && t.draftId && (seen.has(t.draftId) || !seen.add(t.draftId))))
      .flatMap((t) => {
        const places = t.bridgeStart
          ? [`T${t.bridgeStart} – T${t.bridgeEnd}`]
          : t.teeth?.length
            ? [t.teeth.map((n) => `T${n}`).join(", ")]
            : t.faces?.length
              ? t.faces.map((f) => selectionLabel({ tooth: tooth.number, face: f as ToothFaceEnum }))
              : [`T${tooth.number}`];
        return places.map((scopeLabel) => ({ treatment: t, scopeLabel }));
      }),
  );
}
