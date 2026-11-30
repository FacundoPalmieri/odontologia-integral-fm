# Pending review

Open points to revisit. Remove an item once it is resolved.

## Consultation instance — diagnoses save (odontogram → `treatmentInstance[]`)

- **Face treatments.** A `Scope` admits a single `toothFace`, so a caries on 3 faces is sent as 3 `treatmentInstance` items. Confirm this matches the backend's idea of one diagnosis. Code: `odontogram-to-treatment-instances.ts`.
- **Bridges.** Sent as `scope.tooth` with every tooth between `bridgeStart` and `bridgeEnd` following the arch order. If both ends are not in the same arch, only the two ends are sent. A bridge spanning exactly a full quadrant or maxillary would get a `400`.
- **`treatmentId` lookup.** Resolved by treatment `name` against the catalog tree (`CatalogTreeStore.treatmentIdByName`). If the catalog has not loaded or a name is unknown, `treatmentId` goes out undefined and the backend rejects it.
- **Odontogram starts empty.** Existing diagnoses of the patient are not loaded yet, so everything in the odontogram is sent as new. Closing existing `REQUIRED` treatments (`REPLACED`/`CANCELED`) is not supported until the backend exposes them.

## Prestations (create + advance) — what is still missing

- **Origin prosthesis (REQ-038).** Types with `requiresOriginTreatment` or empty `allowedScopes` (Agregado, Compostura, Rebasado, Refuerzo metálico) are listed but disabled: there is no UI to pick the prosthesis of origin (`GET .../patient/{patientId}/prostheses` for saved ones, `tempId` for one created in the same form).
- **Discounts and promotions.** Not sent (`discountType`/`discountValue`/`promotionId`).
- **Closing `REQUIRED` treatments** (`REPLACED`/`CANCELED`) is not supported; `REPLACED` also needs the "something new covers the location" rule.
- **Abandoning a prestation** only offers `CANCELED` (no cover required). `REPLACED` needs the cover check.
- **Unique types in advances.** `isUnique` is checked for new prestations only; the clinical context does not say if an in-progress prestation is of a unique type.
- `PrestationService.getNextSteps` points to `/prestation-instance/{id}/next-steps`, which was not found in the backend controllers (unused).

## Specialty guard (clinical context)

- The backend does not validate the dentist's specialty when a step advances or a treatment is closed (`REPLACED`/`CANCELED`); it only validates on creation. The front must hide/disable those actions when `specialties[]` of the treatment/prestation is non-empty and does not include the logged-in dentist's specialty (empty list = no restriction).
- The backend reads the specialty from the JWT user id. Check whether login/token/profile already exposes the logged-in dentist's specialty to the front; if not, a backend change is needed.
- **Not implemented:** the panel already lets the user advance steps / cancel a prestation, but without this guard (the front does not know the dentist's specialty). Until then the backend accepts advances from any dentist.

## Full clinical state endpoint (backend request) and integration with the consultation page

- **Backend gap.** No active endpoint returns the patient's full clinical state. `GET /api/consultation-instance/patient/{patientId}` only returns what is open (treatments `REQUIRED`/`IN_PROGRESS`, prestations `IN_PROGRESS`); `PREEXISTING`, `FINISHED`, `REPLACED` and `CANCELED` are not returned (only prostheses, via `.../patient/{patientId}/prostheses`). `GET /api/consultation-instance/{id}` is commented out in the controller. The data exists in the database (entities are per patient, plus `TreatmentInstanceHistory`).
- **Request to the backend developer.** An endpoint returning every treatment and prestation of the patient (no open-only filter) with condition/status, scope, specialties and the full steps chain, so the front can paint the odontogram and show history before a consultation starts.
- **Front integration (not a separate tab).** The clinical context is currently shown as its own panel (`clinical-context-panel`), but it must be integrated with the rest of the consultation page: the odontogram (use `scope` and `originScopes` to place what is open/previous), the prestation table, etc. The odontogram on the consultation page starts empty, so existing diagnoses are not shown.
- **Display model for states** (agreed direction, to confirm): treatment condition is derived from its prestations, prestation status from its steps; steps belong only to prestations. A prestation can hang from a treatment (`treatmentInstanceId`), have its own scope, or act on a prosthesis origin (`originTreatmentInstanceId`). Proposed: expandable treatments table (prestations and steps inside) plus a list for prestations without a treatment.

## Open treatments painted on the odontogram

- **Match by label.** `TreatmentInstanceContext` only carries `label`, not the treatment `id`/`name`, so the front resolves the catalog `name` (which drives the odontogram icons) by comparing `label` with `GET /api/treatment/all`. Ask the backend to add `treatmentId` (or `name`) to `TreatmentInstanceContext`; label matching breaks if a label is edited.
- **Only tooth scopes are drawn.** Treatments whose scope is quadrant, maxillary or full mouth show in the treatments table but not on the odontogram (it has no UI for them).
- **Saved treatments are read-only.** They carry `instanceId`, are skipped when building the `POST` (`odontogramToTreatmentInstances`) and cannot be removed from the add-treatment dialog. Closing a `REQUIRED` treatment (`REPLACED`/`CANCELED`) is still not supported.
- **Tooth-level face treatments.** A caries/composite saved without `toothFace` is painted on all five faces of the tooth.
- **Temporary panel.** `clinical-context-panel` now only lists open prestations with their steps; it must be replaced by the prestations table (the name is outdated).
