import { DiscountTypeEnum } from "../../utils/enums/consultation-instance.enum";

/** Item of GET /api/promotion/current. */
export interface CurrentPromotion {
  id: number;
  label: string;
  discountType: DiscountTypeEnum;
  value: number;
}

/**
 * Discount chosen for a new prestation: a current promotion, or a manual one (type + value); never both in the request.
 * A promotion also keeps its type and value, only to show the discounted price.
 */
export interface DraftDiscount {
  promotionId?: number;
  discountType?: DiscountTypeEnum;
  discountValue?: number;
  /** What the user sees, e.g. "Promo verano (-15%)" or "-$500". */
  label: string;
}
