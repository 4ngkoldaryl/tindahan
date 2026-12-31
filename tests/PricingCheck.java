package ph.tapat.pos;

import java.time.LocalDate;
import java.util.Collections;
import org.json.JSONObject;
import static ph.tapat.pos.Pricing.onHand;
import static ph.tapat.pos.Pricing.quote;

public class PricingCheck {
    private static int checks;

    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
        checks++;
    }

    private static void invalid(Runnable operation, String label) {
        try {
            operation.run();
            throw new AssertionError("Accepted " + label);
        } catch (IllegalArgumentException expected) {
            check(expected.getMessage() != null && !expected.getMessage().isEmpty(), label);
        }
    }

    public static void main(String[] args) throws Exception {
        Pricing pieces = quote(57600, 48, 1, 25, 100);
        check(pieces.minimum == 1200 && pieces.suggested == 1500, "48 pieces for ₱576");
        check(pieces.profit(1500) == 14400 && pieces.recover(1500) == 39, "whole pieces to recover");
        check(pieces.profit(1000) == -9600 && pieces.recover(1000) == 58, "below cost");
        check(quote(57600 + 2400, 48, 1, 25, 50).suggested == 1600, "including ₱24 delivery");

        Pricing weighed = quote(40000, 5000, 1000, 25, 1);
        check(weighed.minimum == 8000 && weighed.suggested == 10000, "5 kg for ₱400");
        check(weighed.profit(10000) == 10000 && weighed.recover(10000) == 4000, "grams to recover");
        Pricing half = quote(200, 500, 1000, 0, 1);
        check(half.profit(401) == 1 && half.profit(399) == 0, "round revenue half up before subtracting cost");
        check(half.recover(401) == 499, "round fractional gram up");
        Pricing third = quote(1000, 3, 1, 25, 1);
        check(third.minimum == 334 && third.suggested == 417, "apply markup before rounding");
        check(quote(1000, 3, 1, 25, 50).suggested == 450, "half peso step");
        check(quote(1000, 3, 1, 25, 100).suggested == 500, "one peso step");
        check(quote(1000, 3, 1, 0, 100).minimum == 334, "minimum ignores step");
        check(quote(100, 1, 1, 500, 1).suggested == 600, "maximum markup");
        Pricing free = quote(0, 48, 1, 25, 50);
        check(free.minimum == 0 && free.suggested == 0 && free.recover(10) == 0 && free.profit(10) == 480,
                "free stock");

        Book book = new Book(null, data -> {});
        book.setup("Test shop");
        book.product(-1, "Oil", "", 2, 6000, 0, 5000, 0, 0, 0, 0, "", "");
        JSONObject oil = book.item(0);
        check(onHand(oil, 0, 0, 25, 1) == null, "empty shelf");
        book.restock(0, 1, 1500, 6001, Book.today());
        Pricing full = onHand(oil, 0, 0, 25, 1);
        check(full.qty == 1500 && full.minimum == 4001 && full.suggested == 5001, "today is sellable");
        int sale = book.sell(Collections.singletonList(new Book.Line(0, 500, 3000)),
                3000, 0, 0, "", "", book.history().length());
        Pricing left = onHand(oil, 0, 0, 25, 1);
        check(left.qty == 1000 && left.cost == 4001, "remaining stock value after partial sale");
        String before = book.db.toString();
        Pricing blend = onHand(oil, 1000, 5999, 25, 1);
        check(blend.qty == 2000 && blend.cost == 10000 && blend.suggested == 6250, "weighted restock");
        check(before.equals(book.db.toString()), "preview leaves book untouched");
        book.cancel(sale, "Test void");
        Pricing restored = onHand(oil, 0, 0, 25, 1);
        check(restored.qty == 1500 && restored.cost == 6001, "void restores value");
        oil.getJSONArray("lots").getJSONObject(0).put("expiry", LocalDate.now().minusDays(1).toString());
        check(onHand(oil, 0, 0, 25, 1) == null, "expired only");
        check(onHand(oil, 500, 2000, 25, 1).suggested == 5000, "exclude expired from preview");
        book.restock(0, 1, 500, 2000, "");
        book.sell(Collections.singletonList(new Book.Line(0, 500, 3000)),
                3000, 0, 0, "", "", book.history().length());
        check(onHand(oil, 0, 0, 25, 1) == null, "expired and sold out");

        invalid(() -> quote(-1, 1, 1, 25, 1), "negative cost");
        invalid(() -> quote(1, 0, 1, 25, 1), "zero quantity");
        invalid(() -> quote(1, -1, 1, 25, 1), "negative quantity");
        invalid(() -> quote(1, 1, 100, 25, 1), "unknown scale");
        invalid(() -> quote(1, 1, 1, -1, 1), "negative markup");
        invalid(() -> quote(1, 1, 1, 501, 1), "excessive markup");
        invalid(() -> quote(1, 1, 1, 25, 10), "invalid step");
        invalid(() -> pieces.recover(0), "zero selling price");
        invalid(() -> pieces.profit(-1), "negative selling price");
        invalid(() -> onHand(oil, 0, 10, 25, 1), "extra cost without quantity");
        invalid(() -> onHand(oil, -1, 0, 25, 1), "negative restock");
        invalid(() -> onHand(oil, 1, -1, 25, 1), "negative purchase cost");

        long max = Long.MAX_VALUE;
        Pricing big = quote(max, max, 1000, 25, 1);
        check(big.suggested == 1250 && big.profit(1000) == 0 && big.recover(1000) == max,
                "exact arithmetic despite large intermediates");
        invalid(() -> quote(max, 1, 1000, 0, 1), "minimum out of range");
        invalid(() -> quote(max, 1, 1, 0, 100), "step rounding out of range");
        invalid(() -> big.profit(3000), "profit out of range");
        invalid(() -> big.recover(1), "recovery out of range");
        book.restock(0, 1, 1, 1, "");
        invalid(() -> onHand(oil, max, 1, 25, 1), "quantity sum out of range");
        invalid(() -> onHand(oil, 1, max, 25, 1), "cost sum out of range");
        Pricing adobo = quote(45500, 35, 1, 15, 100);
        check(adobo.minimum == 1300 && adobo.suggested == 1500, "15 percent for 35 meals");
        check(adobo.profit(1500) == 7000 && adobo.recover(1500) == 31, "rounded profit and recovery");
        check(adobo.actualMarkup(1500).equals("15.38"), "actual rounded markup");
        check(adobo.actualMarkup(3500).equals("169.23"), "manual price markup");
        check(adobo.actualMarkup(1100).equals("-15.38"), "actual loss percentage");
        check(adobo.actualMarkup(1300).equals("0"), "zero markup");
        check(quote(45500,35,1,35,100).suggested==1800,"original 35 percent");
        check(quote(45500,35,1,15,1).suggested==1495,"15 percent centavo");
        check(quote(55000,15,1,40,1).suggested==5134,"40 percent centavo");
        check(quote(55000,15,1,40,50).suggested==5150,"40 percent half peso");
        check(quote(55000,15,1,40,100).suggested==5200,"40 percent peso");
        invalid(() -> free.actualMarkup(10), "undefined markup on free stock");
        for(String v:new String[]{null,"","501","-10","1.5","15%","999999999999999"})
            invalid(() -> Pricing.parseMarkup(v),"bad markup "+v);
        for(String v:new String[]{"0","15","35","040","500"})
            check(Pricing.parseMarkup(v)==Integer.parseInt(v),"valid markup "+v);
        System.out.println(checks + " pricing checks passed");
    }
}
