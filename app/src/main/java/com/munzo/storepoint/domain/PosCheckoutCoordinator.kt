package com.munzo.storepoint.domain

import com.munzo.storepoint.data.CartItemDetails
import com.munzo.storepoint.data.StorePointRepository

/**
 * Domain Coordinator for POS ringing, pricing precision, Philippine BIR/DTI statutory discounts,
 * 12% VAT breakdown, and split-tender payment calculations.
 *
 * Encapsulates core business rules for:
 * 1. Line item pricing with multi-UOM unit multipliers
 * 2. Order discounts:
 *    - Percentage & Fixed cart discounts
 *    - Senior/PWD 20% + 12% VAT Exemption (RA 9994 / RA 10754)
 *    - Senior/PWD 5% BNPC Grocery Special Discount, VAT-inclusive, ₱2,500/week (₱125 max) cap (DTI-DA-DOE JAO No. 24-02)
 *    - Anti-stacking ("whichever is higher" rule between line promos and statutory discounts)
 * 3. Philippine 12% Value Added Tax (VAT) & per-SKU VAT-exempt precision breakdown
 * 4. Split-tender payment settlement and change calculation
 */
object PosCheckoutCoordinator {

    const val BNPC_DISCOUNT_RATE = 0.05
    const val BNPC_WEEKLY_PURCHASE_CAP = 2500.0
    const val BNPC_MAX_DISCOUNT_CAP = 125.0

    enum class DiscountType {
        NONE,
        PERCENTAGE,
        FIXED,
        SENIOR_PWD,
        SENIOR_PWD_BNPC_5;

        val isStatutorySeniorPwd: Boolean
            get() = this == SENIOR_PWD || this == SENIOR_PWD_BNPC_5

        companion object {
            fun fromString(value: String): DiscountType {
                return when (value.trim().uppercase()) {
                    "PERCENTAGE" -> PERCENTAGE
                    "FIXED" -> FIXED
                    "SENIOR_PWD", "SENIOR", "PWD", "SENIOR_PWD_20" -> SENIOR_PWD
                    "SENIOR_PWD_BNPC_5", "BNPC_5", "BNPC", "SENIOR_BNPC" -> SENIOR_PWD_BNPC_5
                    else -> NONE
                }
            }
        }
    }

    data class CheckoutTotals(
        val subtotal: Double,
        val discountAmount: Double,
        val netTotal: Double,
        val vatableSales: Double,
        val vatAmount: Double,
        val vatExemptSales: Double = 0.0,
        val bnpcEligibleSubtotal: Double = 0.0,
        val bnpcCapApplied: Boolean = false,
        val promoAntiStackingApplied: Boolean = false
    )

    data class SplitPaymentResult(
        val nonCashAmount: Double,
        val cashRequired: Double,
        val cashPaid: Double,
        val changeAmount: Double,
        val isFullySettled: Boolean
    )

    /**
     * Computes the net line item total for a given cart item after any per-unit line discount.
     */
    fun computeLineTotal(item: CartItemDetails): Double {
        val unitNet = (item.selectedPrice - item.discountPerUnit.coerceAtLeast(0.0)).coerceAtLeast(0.0)
        return StorePointRepository.roundMoney(item.quantity * unitNet)
    }

    /**
     * Computes the original undiscounted line total before any promotional per-unit discount.
     */
    fun computeOriginalLineTotal(item: CartItemDetails): Double {
        return StorePointRepository.roundMoney(item.quantity * item.selectedPrice.coerceAtLeast(0.0))
    }

    /**
     * Computes the effective inventory base units deducted for a multi-UOM cart item.
     */
    fun computeBaseUnitsNeeded(item: CartItemDetails): Int {
        val multiplier = if (item.multiplier > 0) item.multiplier else 1
        return item.quantity * multiplier
    }

    /**
     * Computes complete checkout totals including subtotal, discount, net amount,
     * and statutory 12% VAT / VAT-exempt breakdown.
     */
    fun computeCheckoutTotals(
        items: List<CartItemDetails>,
        discountType: String = "NONE",
        discountValue: Double = 0.0,
        isVatInclusive: Boolean = true,
        vatRate: Double = 12.0
    ): CheckoutTotals {
        return computeCheckoutTotals(
            items = items,
            type = DiscountType.fromString(discountType),
            discountValue = discountValue,
            isVatInclusive = isVatInclusive,
            vatRate = vatRate
        )
    }

    fun computeCheckoutTotals(
        items: List<CartItemDetails>,
        type: DiscountType = DiscountType.NONE,
        discountValue: Double = 0.0,
        isVatInclusive: Boolean = true,
        vatRate: Double = 12.0
    ): CheckoutTotals {
        if (items.isEmpty()) {
            return CheckoutTotals(0.0, 0.0, 0.0, 0.0, 0.0, 0.0)
        }

        return when (type) {
            DiscountType.SENIOR_PWD -> computeSeniorPwd20Totals(items, isVatInclusive, vatRate)
            DiscountType.SENIOR_PWD_BNPC_5 -> computeSeniorPwdBnpc5Totals(items, isVatInclusive, vatRate)
            DiscountType.NONE,
            DiscountType.PERCENTAGE,
            DiscountType.FIXED -> computeStandardOrOrderDiscountTotals(items, type, discountValue, isVatInclusive, vatRate)
        }
    }

    /**
     * RA 9994 / RA 10754: 20% statutory discount + 12% VAT exemption.
     * Enforces BIR "no double discount / whichever is higher" against per-item promo discounts.
     */
    private fun computeSeniorPwd20Totals(
        items: List<CartItemDetails>,
        isVatInclusive: Boolean,
        vatRate: Double
    ): CheckoutTotals {
        val originalGross = StorePointRepository.roundMoney(items.sumOf { computeOriginalLineTotal(it) })
        if (originalGross <= 0.0) return CheckoutTotals(0.0, 0.0, 0.0, 0.0, 0.0, 0.0)

        var totalStatutoryDiscount = 0.0
        var totalVatExemptNet = 0.0
        var totalPromoTaxableNet = 0.0
        var antiStackingTriggered = false

        for (item in items) {
            val origLine = computeOriginalLineTotal(item)
            if (origLine <= 0.0) continue
            val promoLine = computeLineTotal(item)
            val hasLinePromo = item.discountPerUnit > 0.0 && promoLine < origLine

            val vatExemptBase = if (isVatInclusive && vatRate > 0.0 && !item.product.isVatExempt) {
                StorePointRepository.calculateVatableSalesFromInclusive(origLine, vatRate)
            } else {
                origLine
            }
            val statutoryDisc = StorePointRepository.roundMoney(vatExemptBase * 0.20)
            val statutoryNet = StorePointRepository.roundMoney(vatExemptBase - statutoryDisc)

            if (hasLinePromo) {
                antiStackingTriggered = true
                if (promoLine < statutoryNet) {
                    // Existing promo gives a deeper discount than 20% + VAT-exempt -> keep promo only (no double discount)
                    if (item.product.isVatExempt) {
                        totalVatExemptNet = StorePointRepository.roundMoney(totalVatExemptNet + promoLine)
                    } else {
                        totalPromoTaxableNet = StorePointRepository.roundMoney(totalPromoTaxableNet + promoLine)
                    }
                    continue
                }
            }

            totalStatutoryDiscount = StorePointRepository.roundMoney(totalStatutoryDiscount + statutoryDisc)
            totalVatExemptNet = StorePointRepository.roundMoney(totalVatExemptNet + statutoryNet)
        }

        val (vatableSales, vatAmount) = if (totalPromoTaxableNet > 0.0 && vatRate > 0.0) {
            if (isVatInclusive) {
                Pair(
                    StorePointRepository.calculateVatableSalesFromInclusive(totalPromoTaxableNet, vatRate),
                    StorePointRepository.calculateVatFromInclusive(totalPromoTaxableNet, vatRate)
                )
            } else {
                Pair(
                    totalPromoTaxableNet,
                    StorePointRepository.calculateExclusiveTax(totalPromoTaxableNet, vatRate)
                )
            }
        } else {
            Pair(totalPromoTaxableNet, 0.0)
        }
        val netTotal = StorePointRepository.roundMoney(
            totalVatExemptNet + totalPromoTaxableNet + if (!isVatInclusive) vatAmount else 0.0
        )

        return CheckoutTotals(
            subtotal = originalGross,
            discountAmount = totalStatutoryDiscount,
            netTotal = netTotal,
            vatableSales = vatableSales,
            vatAmount = vatAmount,
            vatExemptSales = totalVatExemptNet,
            promoAntiStackingApplied = antiStackingTriggered
        )
    }

    /**
     * DTI-DA-DOE JAO No. 24-02: 5% special grocery discount on Basic Necessities & Prime Commodities
     * (BNPC), VAT-inclusive (NOT VAT-exempt), capped at ₱2,500 eligible purchase (₱125 max discount).
     *
     * If any item in the cart is explicitly marked `product.isBnpcEligible`, only tagged items
     * receive the 5% discount. If no items are tagged yet, all cart items are treated as eligible
     * so stores can use 5% BNPC immediately without tagging every SKU upfront.
     */
    private fun computeSeniorPwdBnpc5Totals(
        items: List<CartItemDetails>,
        isVatInclusive: Boolean,
        vatRate: Double
    ): CheckoutTotals {
        val originalGross = StorePointRepository.roundMoney(items.sumOf { computeOriginalLineTotal(it) })
        if (originalGross <= 0.0) return CheckoutTotals(0.0, 0.0, 0.0, 0.0, 0.0, 0.0)

        val anyExplicitlyTagged = items.any { it.product.isBnpcEligible }
        var eligibleSubtotal = 0.0
        var rawBnpcDiscount = 0.0
        var taxableGrossAfterPromoOrBnpc = 0.0
        var vatExemptGrossAfterPromoOrBnpc = 0.0
        var antiStackingTriggered = false

        // Pass 1: evaluate per-line eligibility and anti-stacking ("whichever is higher")
        data class EvaluatedBnpcLine(
            val item: CartItemDetails,
            val baseAfterChoice: Double,
            val rawBnpcDisc: Double
        )
        val evaluated = mutableListOf<EvaluatedBnpcLine>()

        for (item in items) {
            val origLine = computeOriginalLineTotal(item)
            if (origLine <= 0.0) continue
            val promoLine = computeLineTotal(item)
            val hasLinePromo = item.discountPerUnit > 0.0 && promoLine < origLine
            val isEligible = if (anyExplicitlyTagged) item.product.isBnpcEligible else true

            if (!isEligible) {
                evaluated.add(EvaluatedBnpcLine(item, promoLine, 0.0))
                continue
            }

            eligibleSubtotal = StorePointRepository.roundMoney(eligibleSubtotal + origLine)
            val lineBnpcDisc = StorePointRepository.roundMoney(origLine * BNPC_DISCOUNT_RATE)
            val lineBnpcNet = StorePointRepository.roundMoney(origLine - lineBnpcDisc)

            if (hasLinePromo) {
                antiStackingTriggered = true
                if (promoLine < lineBnpcNet) {
                    // Promo beats 5% BNPC -> keep promo only, do not stack 5%
                    evaluated.add(EvaluatedBnpcLine(item, promoLine, 0.0))
                    continue
                }
            }
            rawBnpcDiscount = StorePointRepository.roundMoney(rawBnpcDiscount + lineBnpcDisc)
            evaluated.add(EvaluatedBnpcLine(item, origLine, lineBnpcDisc))
        }

        // Enforce JAO 24-02 ₱125.00 max discount cap (5% of ₱2,500)
        val capApplied = rawBnpcDiscount > BNPC_MAX_DISCOUNT_CAP + 0.001
        val appliedBnpcDiscount = StorePointRepository.roundMoney(
            rawBnpcDiscount.coerceAtMost(BNPC_MAX_DISCOUNT_CAP)
        )
        val capScale = if (rawBnpcDiscount > 0.0) appliedBnpcDiscount / rawBnpcDiscount else 0.0

        var distributedDiscount = 0.0
        for ((index, line) in evaluated.withIndex()) {
            val lineDiscount = if (line.rawBnpcDisc > 0.0) {
                val isLastDiscounted = evaluated.drop(index + 1).none { it.rawBnpcDisc > 0.0 }
                if (isLastDiscounted) {
                    StorePointRepository.roundMoney((appliedBnpcDiscount - distributedDiscount).coerceAtLeast(0.0))
                } else {
                    StorePointRepository.roundMoney(line.rawBnpcDisc * capScale).also {
                        distributedDiscount = StorePointRepository.roundMoney(distributedDiscount + it)
                    }
                }
            } else {
                0.0
            }
            val lineNet = StorePointRepository.roundMoney((line.baseAfterChoice - lineDiscount).coerceAtLeast(0.0))
            if (line.item.product.isVatExempt) {
                vatExemptGrossAfterPromoOrBnpc = StorePointRepository.roundMoney(vatExemptGrossAfterPromoOrBnpc + lineNet)
            } else {
                taxableGrossAfterPromoOrBnpc = StorePointRepository.roundMoney(taxableGrossAfterPromoOrBnpc + lineNet)
            }
        }

        val (vatableSales, vatAmount) = if (taxableGrossAfterPromoOrBnpc > 0.0 && vatRate > 0.0) {
            if (isVatInclusive) {
                Pair(
                    StorePointRepository.calculateVatableSalesFromInclusive(taxableGrossAfterPromoOrBnpc, vatRate),
                    StorePointRepository.calculateVatFromInclusive(taxableGrossAfterPromoOrBnpc, vatRate)
                )
            } else {
                Pair(
                    taxableGrossAfterPromoOrBnpc,
                    StorePointRepository.calculateExclusiveTax(taxableGrossAfterPromoOrBnpc, vatRate)
                )
            }
        } else {
            Pair(taxableGrossAfterPromoOrBnpc, 0.0)
        }
        val netTotal = StorePointRepository.roundMoney(
            taxableGrossAfterPromoOrBnpc + vatExemptGrossAfterPromoOrBnpc + if (!isVatInclusive) vatAmount else 0.0
        )

        return CheckoutTotals(
            subtotal = originalGross,
            discountAmount = appliedBnpcDiscount,
            netTotal = netTotal,
            vatableSales = vatableSales,
            vatAmount = vatAmount,
            vatExemptSales = vatExemptGrossAfterPromoOrBnpc,
            bnpcEligibleSubtotal = eligibleSubtotal,
            bnpcCapApplied = capApplied,
            promoAntiStackingApplied = antiStackingTriggered
        )
    }

    private fun computeStandardOrOrderDiscountTotals(
        items: List<CartItemDetails>,
        type: DiscountType,
        value: Double,
        isVatInclusive: Boolean,
        vatRate: Double
    ): CheckoutTotals {
        val subtotal = StorePointRepository.roundMoney(items.sumOf { computeLineTotal(it) })
        if (subtotal <= 0.0) {
            return CheckoutTotals(0.0, 0.0, 0.0, 0.0, 0.0, 0.0)
        }

        val discountAmount = when (type) {
            DiscountType.PERCENTAGE -> {
                val clampedPercent = value.coerceIn(0.0, 100.0)
                StorePointRepository.roundMoney(subtotal * (clampedPercent / 100.0))
            }
            DiscountType.FIXED -> StorePointRepository.roundMoney(value.coerceIn(0.0, subtotal))
            else -> 0.0
        }
        val netTotal = StorePointRepository.roundMoney((subtotal - discountAmount).coerceAtLeast(0.0))

        val exemptRaw = StorePointRepository.roundMoney(
            items.filter { it.product.isVatExempt }.sumOf { computeLineTotal(it) }
        )
        val netExempt = if (exemptRaw > 0.0 && subtotal > 0.0) {
            StorePointRepository.roundMoney(netTotal * (exemptRaw / subtotal))
        } else {
            0.0
        }
        val netTaxable = StorePointRepository.roundMoney((netTotal - netExempt).coerceAtLeast(0.0))

        val (vatableSales, vatAmount) = if (netTaxable > 0.0 && vatRate > 0.0) {
            if (isVatInclusive) {
                Pair(
                    StorePointRepository.calculateVatableSalesFromInclusive(netTaxable, vatRate),
                    StorePointRepository.calculateVatFromInclusive(netTaxable, vatRate)
                )
            } else {
                Pair(
                    netTaxable,
                    StorePointRepository.calculateExclusiveTax(netTaxable, vatRate)
                )
            }
        } else {
            Pair(netTaxable, 0.0)
        }
        val finalNetTotal = if (!isVatInclusive && vatAmount > 0.0) {
            StorePointRepository.roundMoney(netTotal + vatAmount)
        } else {
            netTotal
        }

        return CheckoutTotals(
            subtotal = subtotal,
            discountAmount = discountAmount,
            netTotal = finalNetTotal,
            vatableSales = vatableSales,
            vatAmount = vatAmount,
            vatExemptSales = netExempt
        )
    }

    /**
     * Resolves split-tender settlements where part of the balance is settled via electronic
     * payments (GCash, Maya, Card) and the remainder in physical cash.
     */
    fun computeSplitPayment(
        netTotal: Double,
        nonCashTendered: Double,
        cashTendered: Double
    ): SplitPaymentResult {
        val roundedNet = StorePointRepository.roundMoney(netTotal.coerceAtLeast(0.0))
        val nonCash = StorePointRepository.roundMoney(nonCashTendered.coerceIn(0.0, roundedNet))
        val cashRequired = StorePointRepository.roundMoney(roundedNet - nonCash)
        val cashPaid = StorePointRepository.roundMoney(cashTendered.coerceAtLeast(0.0))
        val change = if (cashPaid >= cashRequired) {
            StorePointRepository.roundMoney(cashPaid - cashRequired)
        } else 0.0
        val isFullySettled = cashPaid >= cashRequired

        return SplitPaymentResult(
            nonCashAmount = nonCash,
            cashRequired = cashRequired,
            cashPaid = cashPaid,
            changeAmount = change,
            isFullySettled = isFullySettled
        )
    }
}
