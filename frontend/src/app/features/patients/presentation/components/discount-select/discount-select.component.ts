import { ChangeDetectionStrategy, Component, inject, model, signal } from "@angular/core";
import { CurrentPromotion, DraftDiscount } from "../../../data/interfaces/discount.interface";
import { CurrentPromotionsStore } from "../../../data/store/current-promotions.store";
import { DiscountTypeEnum } from "../../../utils/enums/consultation-instance.enum";
import { ZardFieldImports } from "@/shared/components/field/field.imports";
import { ZardInputComponent } from "@/shared/components/input/input.component";
import { ZardSelectImports } from "@/shared/components/select/select.imports";

const MANUAL = "manual";
const amountLabel = (type: DiscountTypeEnum, value: number) => (type === DiscountTypeEnum.PERCENTAGE ? `-${value}%` : `-$${value}`);

/**
 * Discount of a new prestation: none, one of the promotions in force, or a manual one (fixed amount or percentage).
 * A promotion and a manual value never travel together; a manual type needs its value (greater than 0).
 */
@Component({
  selector: "app-discount-select",
  templateUrl: "./discount-select.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [...ZardSelectImports, ...ZardFieldImports, ZardInputComponent],
})
export class DiscountSelectComponent {
  readonly promotions = inject(CurrentPromotionsStore).list;
  readonly value = model<DraftDiscount | null>(null);

  readonly Manual = MANUAL;
  readonly Type = DiscountTypeEnum;
  readonly choice = signal<CurrentPromotion | typeof MANUAL | null>(null);
  readonly type = signal<DiscountTypeEnum>(DiscountTypeEnum.FIXED);
  readonly amount = signal<number | null>(null);

  readonly promotionText = (p: CurrentPromotion) => `${p.label} (${amountLabel(p.discountType, p.value)})`;

  onChoice(choice: CurrentPromotion | typeof MANUAL | null) {
    this.choice.set(choice);
    this._emit();
  }

  onType(type: DiscountTypeEnum) {
    this.type.set(type);
    this._emit();
  }

  onAmount(value: string) {
    this.amount.set(value === "" ? null : Number(value));
    this._emit();
  }

  private _emit() {
    const choice = this.choice();
    if (choice && choice !== MANUAL) {
      this.value.set({ promotionId: choice.id, discountType: choice.discountType, discountValue: choice.value, label: this.promotionText(choice) });
    } else if (choice === MANUAL && (this.amount() ?? 0) > 0) {
      this.value.set({ discountType: this.type(), discountValue: this.amount()!, label: amountLabel(this.type(), this.amount()!) });
    } else {
      this.value.set(null);
    }
  }
}
