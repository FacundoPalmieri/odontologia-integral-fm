import { discountFields } from "./discount";
import { ToothInterface } from "../../odontogram/data/interfaces/tooth.interface";
import { OdontogramInterface } from "../../odontogram/data/interfaces/odontogram.interface";
import { odontogramToTreatmentInstances } from "../../odontogram/utils/odontogram-to-treatment-instances";
import { StandalonePrestation } from "../data/interfaces/consultation-draft.interface";
import { ConsultationInstanceRequest, PrestationInstanceItem, TreatmentInstanceItem } from "../data/interfaces/consultation-instance.interface";

interface Draft {
  consultationId: number;
  observation?: string;
  odontogram: OdontogramInterface;
  treatmentIdByName: Map<string, number>;
  standalone: StandalonePrestation[];
  /** Steps advanced on prestations already in progress (`id` + steps). */
  advances: PrestationInstanceItem[];
  /** Saved REQUIRED treatments closed in this consultation. */
  closures?: TreatmentInstanceItem[];
}

/**
 * Builds the POST /api/consultation-instance body and checks what the backend would reject for its shape:
 * at least one treatment or prestation, and a unique prestation type (e.g. "Consulta") travelling alone.
 * Returns the first problem as a user-facing message.
 */
export function buildConsultationInstanceRequest(d: Draft): { request: ConsultationInstanceRequest } | { error: string } {
  const { treatmentInstance: created, prestation: attached, originRef, missingOrigin } = odontogramToTreatmentInstances(
    d.odontogram,
    d.treatmentIdByName,
    d.standalone.map((p) => p.origin),
  );
  const missing = missingOrigin ?? d.standalone.find((p) => p.origin && !originRef(p.origin))?.origin;
  if (missing) return { error: `El tratamiento de origen «${missing.label}» ya no está en la consulta.` };

  const treatmentInstance = [...(d.closures ?? []), ...created];

  // a repair without own location carries only its origin; the rest carries its location
  const standalone: PrestationInstanceItem[] = d.standalone.map((p) => ({
    prestationTypeId: p.prestationTypeId,
    ...(p.treatmentInstanceId && { treatmentInstanceRef: { id: p.treatmentInstanceId } }),
    ...(p.scope && { scope: p.scope }),
    ...(p.origin && { originTreatmentInstanceRef: originRef(p.origin) }),
    steps: p.steps.map((s) => ({ stepId: s.stepId, status: s.status })),
    ...discountFields(p.discount),
  }));
  const prestation = [...attached, ...standalone, ...d.advances];

  if (!treatmentInstance.length && !prestation.length) return { error: "Agregá al menos un tratamiento o una prestación." };

  const unique = [...d.standalone, ...allAttached(d.odontogram)].find((p) => p.isUnique);
  if (unique && prestation.length > 1) return { error: `«${unique.label}» no puede cargarse junto con otras prestaciones.` };

  return {
    request: {
      consultationId: d.consultationId,
      observation: d.observation,
      ...(treatmentInstance.length && { treatmentInstance }),
      ...(prestation.length && { prestationInstance: prestation }),
    },
  };
}

/** New prestations hanging from the odontogram's new treatments. */
export const allAttached = (odontogram: OdontogramInterface) =>
  (Object.values(odontogram).flat() as ToothInterface[]).flatMap((tooth) => (tooth.treatments ?? []).filter((t) => !t.instanceId).flatMap((t) => t.prestations ?? []));
