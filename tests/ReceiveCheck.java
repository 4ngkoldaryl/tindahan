package ph.tapat.pos;

import java.io.IOException;
import java.util.Collections;
import org.json.JSONObject;

public final class ReceiveCheck {
    private static int checks;

    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
        checks++;
    }

    private static final class Store implements Book.Writer {
        String saved;
        boolean fail;
        public void save(String data) throws IOException {
            if (fail) throw new IOException("Simulated write failure");
            saved = data;
        }
    }

    private static void aliases(String code, String alias) throws Exception {
        Store store = new Store();
        Book book = new Book(null, store);
        book.setup("Test shop");
        book.product(-1, "Soap", code, 0, 2500, 0, 5, 0, 0, 0, 0, "", "");
        check(book.find(code) == 0 && book.find(alias) == 0, "Recognize alias " + alias);
        check(book.find("1036000291452") == -1, "Only the zero prefix is optional");
        String prior = store.saved;
        try {
            book.product(-1, "Another soap", alias, 0, 3000, 0, 5, 0, 0, 1, 2000, "", "");
            throw new AssertionError("Saved duplicate " + alias);
        } catch (IllegalArgumentException expected) {
            check(prior.equals(store.saved) && prior.equals(book.db.toString()), "Reject duplicate atomically");
        }
        book.product(0, "Soap", alias, 0, 2500, 0, 5, 0, 0, 0, 0, "", "");
        check(book.products().length() == 1 && book.find(code) == 0, "Allow alias on same item");
    }

    public static void main(String[] args) throws Exception {
        aliases("036000291452", "0036000291452");
        aliases("0036000291452", "036000291452");
        Store store = new Store();
        Book book = new Book(null, store);
        book.setup("Test shop");
        // Purchase totals include delivery. Sell two of ten before receiving two packs of six.
        book.product(-1, "Beans", "", 0, 1300, 0, 24, 0, 0, 10, 10000, "", "", 500);
        check(book.entry(0).getLong("total") == 10000 && book.entry(0).getLong("delivery") == 500,
                "Opening purchase records delivery");
        book.sell(Collections.singletonList(new Book.Line(0, 2, 2600)), 2600, 0, 0, "", "", 1);
        Pricing preview = Pricing.onHand(book.item(0), 12, 16000, 25, 100);
        check(preview.qty == 20 && preview.cost == 24000, "Pool unsold value and incoming cost");
        check(preview.minimum == 1200 && preview.suggested == 1500, "Pooled price");
        String prior = store.saved;
        store.fail = true;
        try {
            book.receive(0, 2, 6, 16000, "", 1000, preview.suggested);
            throw new AssertionError("Write failure ignored");
        } catch (IOException expected) {
            check(prior.equals(store.saved) && prior.equals(book.db.toString()), "Rollback after failed receive");
            check(book.stock(0) == 8 && book.history().length() == 2 && book.item(0).getLong("price") == 1300,
                    "No extra stock, history or price change");
            check(Pricing.onHand(book.item(0), 12, 16000, 25, 100).cost == 24000, "Retry counts purchase once");
        } finally {
            store.fail = false;
        }
        book.receive(0, 2, 6, 16000, "", 1000, preview.suggested);
        Book loaded = new Book(store.saved, store);
        check(loaded.history().length() == 3 && loaded.stock(0) == 20, "One successful receipt after retry");
        JSONObject event = loaded.entry(2);
        check("Purchase".equals(event.getString("type")) && event.getLong("units") == 12, "Record singles");
        check(event.getLong("total") == 16000 && event.getLong("delivery") == 1000, "Delivery included once");
        check(event.getLong("oldPrice") == 1300 && event.getLong("newPrice") == 1500
                && loaded.item(0).getLong("price") == 1500, "Price change history");
        Pricing actual = Pricing.onHand(loaded.item(0), 0, 0, 25, 100);
        check(actual.cost == preview.cost && actual.suggested == preview.suggested, "Persisted stock matches preview");
        Book.Report report = loaded.report(loaded.entry(0).getString("date"), event.getString("date"));
        check(report.purchases == 26000 && report.expenses == 0, "Delivery not charged again as expense");
        System.out.println(checks + " receiving and barcode alias checks passed");
    }
}
