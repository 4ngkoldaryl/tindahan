package ph.tapat.pos;

import java.math.BigDecimal;
import java.math.RoundingMode;
import org.json.JSONArray;
import org.json.JSONObject;
import static java.math.BigDecimal.valueOf;
import static ph.tapat.pos.Book.require;

/** All money is in centavos. Quantity counts pieces, grams or milliliters. */
final class Pricing {
    final long cost, qty, minimum, suggested;
    private final int scale;
    private static final String TOO_LARGE = "Amount too large. Check the cost, quantity and selling price.";

    private Pricing(long cost, long qty, int scale, long minimum, long suggested) {
        this.cost = cost;
        this.qty = qty;
        this.scale = scale;
        this.minimum = minimum;
        this.suggested = suggested;
    }

    static int parseMarkup(String text) {
        String message = "Enter a whole markup from 0% to 500%.";
        require(text != null && text.matches("[0-9]{1,8}"), message);
        int percent = Integer.parseInt(text);
        require(percent <= 500, message);
        return percent;
    }

    /** Actual markup on cost, including rounding or a manual selling price. */
    String actualMarkup(long price) {
        require(cost > 0, "A positive cost is required to calculate markup.");
        return valueOf(profit(price)).movePointRight(2).divide(valueOf(cost), 2, RoundingMode.HALF_UP)
                .stripTrailingZeros().toPlainString();
    }

    /** Include delivery in cost. Apply markup to the exact cost before rounding once. */
    static Pricing quote(long cost, long qty, int scale, int markup, long step) {
        require(cost >= 0, "Enter a total cost of zero or more.");
        require(qty > 0, "Enter a quantity greater than zero.");
        require(scale == 1 || scale == 1000, "Choose pieces, kilograms or liters.");
        require(markup >= 0 && markup <= 500, "Enter a markup from 0% to 500%.");
        require(step == 1 || step == 50 || step == 100, "Round up to ₱0.01, ₱0.50 or ₱1.");
        try {
            BigDecimal scaledCost = valueOf(cost).multiply(valueOf(scale));
            long minimum = scaledCost.divide(valueOf(qty), 0, RoundingMode.CEILING).longValueExact();
            BigDecimal marked = scaledCost.multiply(valueOf(100 + markup, 2));
            BigDecimal steps = marked.divide(valueOf(qty).multiply(valueOf(step)), 0, RoundingMode.CEILING);
            return new Pricing(cost, qty, scale, minimum, steps.multiply(valueOf(step)).longValueExact());
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException(TOO_LARGE, e);
        }
    }

    /** Gross profit if the entire quantity is sold together at this unit price. */
    long profit(long sellingPrice) {
        require(sellingPrice > 0, "Enter a selling price greater than zero.");
        try {
            BigDecimal revenue = valueOf(sellingPrice).multiply(valueOf(qty))
                    .divide(valueOf(scale), 0, RoundingMode.HALF_UP);
            return revenue.subtract(valueOf(cost)).longValueExact();
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException(TOO_LARGE, e);
        }
    }

    /** Base units needed to recover total cost. May exceed stock if priced below cost. */
    long recover(long sellingPrice) {
        require(sellingPrice > 0, "Enter a selling price greater than zero.");
        try {
            return valueOf(cost).multiply(valueOf(scale))
                    .divide(valueOf(sellingPrice), 0, RoundingMode.CEILING).longValueExact();
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException(TOO_LARGE, e);
        }
    }

    /** Combine unsold, unexpired lot values with an optional purchase, without changing stock. */
    static Pricing onHand(JSONObject item, long extraQty, long extraCost, int markup, long step) {
        require(item != null, "Choose a product.");
        require(extraQty >= 0 && extraCost >= 0, "Check the quantity received and purchase cost.");
        require(extraQty > 0 || extraCost == 0, "Enter the quantity received for this cost.");
        JSONArray lots = item.optJSONArray("lots");
        require(lots != null, "Check the product's stock records.");
        long qty = extraQty, cost = extraCost;
        try {
            for (int i = 0; i < lots.length(); i++) {
                JSONObject lot = lots.optJSONObject(i);
                require(lot != null, "Check the product's stock records.");
                long left = lot.optLong("left", -1);
                if (left == 0 || Book.expired(lot)) continue;
                // Book.take writes the remaining centavos to value after the first sale.
                long value = lot.has("value") ? lot.optLong("value", -1) : lot.optLong("cost", -1);
                require(left > 0 && value >= 0, "Check the remaining quantity and cost.");
                qty = Math.addExact(qty, left);
                cost = Math.addExact(cost, value);
            }
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException(TOO_LARGE, e);
        }
        return qty == 0 ? null : quote(cost, qty, Book.scale(item), markup, step);
    }
}
