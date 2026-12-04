import { inject } from "@angular/core";
import { patchState, signalStore, withMethods, withState } from "@ngrx/signals";
import { Observable, tap } from "rxjs";
import { ApiResponseInterface } from "../../../../shared/interfaces/api-response.interface";
import { PromotionService } from "../../../promotions/services/promotion.service";
import { CurrentPromotion } from "../interfaces/discount.interface";

/** Promotions in force, offered when a prestation of the consultation gets a discount. */
export const CurrentPromotionsStore = signalStore(
  { providedIn: "root" },

  withState<{ list: CurrentPromotion[] }>({ list: [] }),

  withMethods((store, service = inject(PromotionService)) => ({
    load(): Observable<ApiResponseInterface<CurrentPromotion[]>> {
      return service.getCurrent().pipe(tap((response) => patchState(store, { list: response.data })));
    },
  })),
);
