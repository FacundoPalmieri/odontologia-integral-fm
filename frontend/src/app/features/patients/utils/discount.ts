import { DraftDiscount } from "../data/interfaces/discount.interface";

/** Discount fields of a prestation item: a promotion, or a manual type + value (the backend rejects both together). */
export const discountFields = (d?: DraftDiscount) =>
  !d ? {} : d.promotionId ? { promotionId: d.promotionId } : { discountType: d.discountType, discountValue: d.discountValue };
