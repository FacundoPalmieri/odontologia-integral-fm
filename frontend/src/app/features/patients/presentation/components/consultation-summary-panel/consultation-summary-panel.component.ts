import { Component, ChangeDetectionStrategy, input, computed } from "@angular/core";
import { CardIconTitleComponent } from "../../../../../shared/components/card-icon-title/card-icon-title.component";
import { CurrencyFormatDirective } from "../../../../../shared/directives/currency-format/currency-format.directive";
import { ZardCardImports } from "@/shared/components/card/card.imports";

const IVA_RATE = 0.15;

@Component({
  selector: "app-consultation-summary-panel",
  templateUrl: "./consultation-summary-panel.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    CardIconTitleComponent,
    CurrencyFormatDirective,
    ...ZardCardImports,
  ],
})
export class ConsultationSummaryPanelComponent {
  treatments = input<{ price: number }[]>([]);

  subtotal = computed(() =>
    this.treatments().reduce((acc, t) => acc + t.price, 0),
  );

  iva = computed(() => this.subtotal() * IVA_RATE);

  total = computed(() => this.subtotal() + this.iva());
}
