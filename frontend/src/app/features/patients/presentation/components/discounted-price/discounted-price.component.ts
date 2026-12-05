import { ChangeDetectionStrategy, Component, computed, input } from "@angular/core";
import { CurrencyFormatDirective } from "../../../../../shared/directives/currency-format/currency-format.directive";
import { DraftDiscount } from "../../../data/interfaces/discount.interface";
import { finalPrice } from "../../../utils/discount";

/** A price; when it has a discount, the original is struck through next to the discounted one. */
@Component({
  selector: "app-discounted-price",
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [CurrencyFormatDirective],
  template: `
    @if (final() !== price()) {
      <span class="text-muted-foreground mr-1.5 text-xs font-normal line-through">$<span [appCurrencyFormat]="price()"></span></span>
    }
    $<span [appCurrencyFormat]="final()"></span>
  `,
})
export class DiscountedPriceComponent {
  readonly price = input.required<number>();
  readonly discount = input<DraftDiscount | null | undefined>(null);
  readonly final = computed(() => finalPrice(this.price(), this.discount()));
}
