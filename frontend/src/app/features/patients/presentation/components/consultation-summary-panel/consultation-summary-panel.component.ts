import { Component, ChangeDetectionStrategy, input, computed } from "@angular/core";
import { CardIconTitleComponent } from "../../../../../shared/components/card-icon-title/card-icon-title.component";
import { DraftDiscount } from "../../../data/interfaces/discount.interface";
import { finalPrice } from "../../../utils/discount";
import { DiscountedPriceComponent } from "../discounted-price/discounted-price.component";
import { ZardCardImports } from "@/shared/components/card/card.imports";

@Component({
  selector: "app-consultation-summary-panel",
  templateUrl: "./consultation-summary-panel.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    CardIconTitleComponent,
    DiscountedPriceComponent,
    ...ZardCardImports,
  ],
})
export class ConsultationSummaryPanelComponent {
  treatments = input<{ label: string; treatmentLabel?: string; discount?: DraftDiscount; price: number }[]>([]);

  details = (t: { treatmentLabel?: string; discount?: DraftDiscount }) => [t.treatmentLabel, t.discount?.label].filter(Boolean).join(" · ");

  total = computed(() =>
    this.treatments().reduce((acc, t) => acc + finalPrice(t.price, t.discount), 0),
  );
}
