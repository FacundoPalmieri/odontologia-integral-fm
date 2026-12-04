import { DentistSpecialty } from "../data/interfaces/clinical-context.interface";

/**
 * The backend only checks the specialty when something is born, not when a step advances or a treatment closes, so the
 * interface has to: an empty `specialties` list means no restriction, otherwise the dentist's specialty must be listed.
 */
export const canActOn = (specialties: DentistSpecialty[], mySpecialty: string | null): boolean =>
  !specialties.length || (!!mySpecialty && specialties.some((s) => s.name === mySpecialty));
