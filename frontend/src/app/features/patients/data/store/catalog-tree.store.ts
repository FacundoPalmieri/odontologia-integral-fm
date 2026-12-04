import { computed, inject } from "@angular/core";
import { patchState, signalStore, withComputed, withMethods, withState } from "@ngrx/signals";
import { Observable, tap } from "rxjs";
import { ApiResponseInterface } from "../../../../shared/interfaces/api-response.interface";
import { CatalogTreeResponse, PrestationTypeWithSteps } from "../interfaces/catalog-tree.interface";
import { ConsultationInstanceService } from "../../services/consultation-instance.service";

/** Clinical catalog tree of the dentist, shared by the odontogram and the prestation dialogs. */
export const CatalogTreeStore = signalStore(
  { providedIn: "root" },

  withState<{ tree: CatalogTreeResponse | null }>({ tree: null }),

  withComputed(({ tree }) => ({
    /** Treatments of the dentist's specialty. */
    treatments: computed(() => tree()?.treatments.map((t) => t.treatment) ?? []),
    prestationTypesWithoutTreatment: computed(() => tree()?.prestationTypesWithoutTreatment ?? []),
    treatmentIdByName: computed(() => new Map(tree()?.treatments.map(({ treatment: t }) => [t.name, t.id]))),
  })),

  withMethods((store, service = inject(ConsultationInstanceService)) => ({
    /** Prestation types that hang from the catalog treatment with this label (a saved treatment only carries its label). */
    prestationTypesOfTreatment: (label: string): PrestationTypeWithSteps[] =>
      store.tree()?.treatments.find((t) => t.treatment.label === label)?.prestationTypes ?? [],

    /** Loads the tree (a correction when `consultationInstanceId` is given). Drops the previous one first. */
    load(consultationInstanceId?: number): Observable<ApiResponseInterface<CatalogTreeResponse>> {
      patchState(store, { tree: null });
      return service
        .getCatalogTree(consultationInstanceId)
        .pipe(tap((response) => patchState(store, { tree: response.data })));
    },
  })),
);
