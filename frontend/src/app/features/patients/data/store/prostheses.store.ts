import { inject } from "@angular/core";
import { patchState, signalStore, withMethods, withState } from "@ngrx/signals";
import { Observable, tap } from "rxjs";
import { ApiResponseInterface } from "../../../../shared/interfaces/api-response.interface";
import { ProsthesisResponse } from "../interfaces/clinical-context.interface";
import { ConsultationInstanceService } from "../../services/consultation-instance.service";

/** Prostheses the patient already has, shared by the dialogs that ask for the prosthesis of origin of a repair. */
export const ProsthesesStore = signalStore(
  { providedIn: "root" },

  withState<{ list: ProsthesisResponse[] }>({ list: [] }),

  withMethods((store, service = inject(ConsultationInstanceService)) => ({
    load(patientId: number): Observable<ApiResponseInterface<ProsthesisResponse[]>> {
      patchState(store, { list: [] });
      return service.getProstheses(patientId).pipe(tap((response) => patchState(store, { list: response.data ?? [] })));
    },
  })),
);
