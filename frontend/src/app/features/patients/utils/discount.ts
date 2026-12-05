import { DraftDiscount } from "../data/interfaces/discount.interface";
import { DiscountTypeEnum } from "./enums/consultation-instance.enum";

/** Discount fields of a prestation item: a promotion, or a manual type + value (the backend rejects both together). */
export const discountFields = (d?: DraftDiscount) =>
  !d ? {} : d.promotionId ? { promotionId: d.promotionId } : { discountType: d.discountType, discountValue: d.discountValue };

/** Price after the discount, as the backend computes it (percentage rounded to cents, never below zero). */
export const finalPrice = (price: number, d?: DraftDiscount | null) => {
  if (!d?.discountType || !d.discountValue) return price;
  const amount = d.discountType === DiscountTypeEnum.PERCENTAGE ? Math.round(price * d.discountValue) / 100 : d.discountValue;
  return Math.max(price - amount, 0);
};
