import { OdontogramInterface } from "../data/interfaces/odontogram.interface";
import { ToothInterface } from "../data/interfaces/tooth.interface";
import { ToothEnum } from "../../patients/utils/enums/consultation-instance.enum";
import { PrestationInstanceItem, Scope, TreatmentInstanceItem, TreatmentInstanceRef } from "../../patients/data/interfaces/consultation-instance.interface";
import { OriginRef } from "../../patients/data/interfaces/consultation-draft.interface";
import { discountFields } from "../../patients/utils/discount";
import { TreatmentEnum } from "./enums/treatment.enum";
import { ToothFaceEnum } from "./enums/tooth-face.enum";
import { ToothFaceMapper } from "./tooth-face.mapper";

const toApiTooth = (n: number) => `T${n}` as ToothEnum;

/** Teeth of each arch in anatomical order (midline crossing included). */
export const archs = (o: OdontogramInterface): number[][] =>
  [
    [o.upperTeethLeft, o.upperTeethRight],
    [o.lowerTeethLeft, o.lowerTeethRight],
    [o.temporaryUpperLeft, o.temporaryUpperRight],
    [o.temporaryLowerLeft, o.temporaryLowerRight],
  ].map((sides) => sides.flatMap((s) => (s ?? []).map((t) => t.number)));

/** Every tooth between start and end (inclusive) following the arch order. */
function bridgeTeeth(o: OdontogramInterface, start: number, end: number): number[] {
  const arch = archs(o).find((a) => a.includes(start) && a.includes(end));
  if (!arch) return [start, end];
  const [from, to] = [arch.indexOf(start), arch.indexOf(end)].sort((a, b) => a - b);
  return arch.slice(from, to + 1);
}

/**
 * Converts the new treatments loaded in the odontogram into `treatmentInstance[]` and `prestation[]`.
 * Treatments already saved (`instanceId`) are skipped. One item per treatment (a grouped treatment, e.g. a prosthesis over
 * several teeth, is one item with all its teeth); face treatments produce one item per face (a Scope admits a single `toothFace`).
 * A treatment with prestations goes with a `tempId` and no condition (the backend derives it); the prestations reference that `tempId`.
 * A treatment without prestations goes with its condition (REQUIRED / PREEXISTING), and with a `tempId` only when a repair
 * (`origin`) points at it as its prosthesis. `originRef` resolves an `OriginRef` to what the request sends.
 */
export function odontogramToTreatmentInstances(
  odontogram: OdontogramInterface,
  treatmentIdByName: Map<string, number>,
  standaloneOrigins: (OriginRef | undefined)[] = [],
): {
  treatmentInstance: TreatmentInstanceItem[];
  prestation: PrestationInstanceItem[];
  originRef: (origin: OriginRef) => TreatmentInstanceRef | undefined;
  /** First origin of an attached prestation that no longer exists in the consultation. */
  missingOrigin?: OriginRef;
} {
  const teeth: ToothInterface[] = Object.values(odontogram).flat();
  const order = archs(odontogram).flat();
  const treatmentInstance: TreatmentInstanceItem[] = [];
  const prestation: PrestationInstanceItem[] = [];
  const tempIdByDraft = new Map<string, string>();
  const pendingOrigins: [PrestationInstanceItem, OriginRef][] = [];

  // each new treatment once (a grouped one sits on several teeth with the same draftId)
  const seen = new Set<unknown>();
  const drafts = teeth.flatMap((tooth) =>
    (tooth.treatments ?? [])
      .filter((t) => !t.instanceId && !seen.has(t.draftId ?? t) && seen.add(t.draftId ?? t))
      .map((t) => ({ t, tooth })),
  );
  const originDrafts = new Set(
    [...drafts.flatMap(({ t }) => (t.prestations ?? []).map((p) => p.origin)), ...standaloneOrigins].flatMap((o) => (o?.draftId ? [o.draftId] : [])),
  );

  drafts.forEach(({ t, tooth }) => {
    const scopes: Scope[] =
      t.name === TreatmentEnum.PUENTE && t.bridgeStart && t.bridgeEnd
        ? [{ tooth: bridgeTeeth(odontogram, t.bridgeStart, t.bridgeEnd).map(toApiTooth) }]
        : t.teeth?.length
          ? [{ tooth: [...t.teeth].sort((a, b) => order.indexOf(a) - order.indexOf(b)).map(toApiTooth) }]
          : t.faces?.length
            ? t.faces.map((f) => ({
                tooth: [toApiTooth(tooth.number)],
                toothFace: ToothFaceMapper.toApiFace(tooth.number, f as ToothFaceEnum),
              }))
            : [{ tooth: [toApiTooth(tooth.number)] }];

    scopes.forEach((scope, i) => {
      const base = { treatmentId: treatmentIdByName.get(t.name), scope };
      const referenced = !!t.draftId && i === 0 && originDrafts.has(t.draftId);
      if (!t.prestations?.length) {
        const tempId = referenced ? `t${treatmentInstance.length}` : undefined;
        if (tempId) tempIdByDraft.set(t.draftId!, tempId);
        treatmentInstance.push({ ...base, ...(tempId && { tempId }), treatmentCondition: t.treatmentType });
        return;
      }
      const tempId = `t${treatmentInstance.length}`;
      if (t.draftId && i === 0) tempIdByDraft.set(t.draftId, tempId);
      treatmentInstance.push({ ...base, tempId });
      t.prestations.forEach((p) => {
        const item: PrestationInstanceItem = {
          prestationTypeId: p.prestationTypeId,
          treatmentInstanceRef: { tempId },
          steps: p.steps.map((s) => ({ stepId: s.stepId, status: s.status })),
          ...discountFields(p.discount),
        };
        prestation.push(item);
        if (p.origin) pendingOrigins.push([item, p.origin]);
      });
    });
  });

  const originRef = (origin: OriginRef): TreatmentInstanceRef | undefined =>
    origin.instanceId ? { id: origin.instanceId } : origin.draftId && tempIdByDraft.has(origin.draftId) ? { tempId: tempIdByDraft.get(origin.draftId)! } : undefined;

  // the origin may be born after the repair that points at it: resolve once everything has its tempId
  pendingOrigins.forEach(([item, origin]) => (item.originTreatmentInstanceRef = originRef(origin)));

  return { treatmentInstance, prestation, originRef, missingOrigin: pendingOrigins.find(([, o]) => !originRef(o))?.[1] };
}

/** New treatments (each once) among `teeth` that a repair can use as its origin; saved ones come from the prostheses endpoint. */
export function originsOf(teeth: ToothInterface[]): OriginRef[] {
  const seen = new Set<string>();
  return teeth.flatMap((tooth) =>
    (tooth.treatments ?? [])
      .filter((t) => !t.instanceId && t.draftId && !seen.has(t.draftId) && seen.add(t.draftId))
      .map((t) => ({
        draftId: t.draftId,
        treatmentName: t.name,
        label: `${t.label} · ${t.teeth?.length ? t.teeth.map((n) => `T${n}`).join(", ") : t.bridgeStart ? `T${t.bridgeStart} – T${t.bridgeEnd}` : `T${tooth.number}`}`,
      })),
  );
}

export const draftOrigins = (odontogram: OdontogramInterface): OriginRef[] => originsOf(Object.values(odontogram).flat() as ToothInterface[]);

/**
 * A grouped treatment (prosthesis over several teeth) lives on each of its teeth. When it was removed from some of them
 * (the dialog only sees the selected teeth), drop the rest so it does not survive half-deleted.
 */
export function dropBrokenGroups(teeth: ToothInterface[]): void {
  const present = new Map<string, Set<number>>();
  teeth.forEach((tooth) => (tooth.treatments ?? []).forEach((t) => t.draftId && t.teeth && (present.get(t.draftId) ?? present.set(t.draftId, new Set()).get(t.draftId)!).add(tooth.number)));
  const broken = new Set([...present].filter(([draftId]) => {
    const group = teeth.flatMap((tooth) => tooth.treatments ?? []).find((t) => t.draftId === draftId)!.teeth!;
    return group.some((n) => !present.get(draftId)!.has(n));
  }).map(([draftId]) => draftId));
  if (broken.size) teeth.forEach((tooth) => (tooth.treatments = (tooth.treatments ?? []).filter((t) => !t.draftId || !broken.has(t.draftId))));
}
