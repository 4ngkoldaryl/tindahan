# Tindahan user guide · 1.3.1

Developed by Daryl Forones. Settings displays the installed Android package version and developer credit. No changes to the store data format.

Single-store Android pilot, in English, with prices in Philippine pesos. Requires Android 8 or newer. Sales, inventory and price calculations run on the device. Product name search is the only added online feature. The store name appears inside the app and on receipts. The launcher label is Tindahan. Package ph.tapat.pos and the backup format are unchanged to support updates. Some launchers also support a store shortcut.

## Updating a test phone

1. Finish the cart. In Settings → Backup and restore, enter the same password twice (12 or more characters). Choose Save backup and a new file, then check for Backup saved. Keep the password and file safe.
2. Install Tindahan-1.3.1.apk over the signed Tindahan 1.3 pilot. Leave the previous installation in place. If Android asks to uninstall first, stop and check the installed version and signing certificate.
3. Check the store name, an existing product, the last sale and any credit balances. Use sample transactions for evaluation. Restore replaces all existing records.

## Adding inventory in 1.3

Cashier keeps Add on individual rows for cart purchases. The Add new product button at the bottom is gone. Barcode scanning and Clear cart still work as before.

In Mixed Store and Carinderia, open Inventory → Add item. The pop-up uses the selected theme and text size. Choose a type to open its entry form directly.

- **Grocery product** opens Add product for packaged or loose goods. Enter the name manually or use the optional barcode.
- **Dish** opens New dish. Save recipe only keeps a recipe without adding stock. Prepare batch adds fresh servings after confirmation.
- **Combo meal** opens New combo. Enter a price and quantities for at least two existing products or dishes.

Cancel or Android Back closes the pop-up. Back from a new form returns to Inventory. After saving, products appear in Inventory, dishes in Today's menu or Saved recipes, and combos in Combo meals. Open Home to manage the menu or existing combos. In Sari-Sari Store, Add item goes straight to the grocery form. You can switch store type under Settings → Business type.

## Correcting stock in 1.2

- All four main tabs have a text Settings button. In Mixed Store, Cashier shows Dishes, Groceries and Combo meals below Quick sell when eligible items exist. The search covers all three sections. Saved recipes must be on today's menu to sell. Add next to a dish opens portion selection. Current cart and held quantities reduce availability.
- Inventory → Open → Manage batches shows the latest entry first. Choose by batch number, date, time, quantity and cost. Move to draft temporarily removes that batch from stock and its original cost from purchases or cooking totals. Restore returns it to the original reporting date with the same expiry, provided it has not expired. Delete permanently excludes that entry. Current selling prices and recipe settings are independent. Neither action books a loss.
- Inventory → Drafts lists paused items and draft batches. To pause an entire item, choose Draft or delete dish or Draft or delete product. This hides the item and related combos while retaining the stock, barcode and costs. Restore a paused item before managing individual draft batches. Switch back to Mixed Store or Carinderia to see a draft dish.
- Only unused batches can be reversed. Resolve active cart or held orders for that item first, even if a combo uses it. For an item with used stock, use Move to draft. A combo component must be removed from the combo before deleting the entire item. Use Waste & leftovers for real stock losses. Expired drafts can be deleted. Keep confirmed day-close snapshots for reference, as later corrections do not recalculate them.
- History retains marked records. Internal identifiers stay stable so other sales and voids still work. Unmatched legacy stock entries cannot be removed. Use version 1.2 or later to restore backups that contain drafts or deletions. The optional device lock now also guards draft, delete and restore actions.

## Dish pricing

1. From Today's menu, choose Prepare / edit or New dish. From Inventory, Open a dish goes to the same form. The same controls appear in both Mixed Store and Carinderia.
2. Under Regular serving, enter a whole percentage from 0 to 500 in Add to cost (%). It is a markup on cost. A 15% markup multiplies the exact cost per serving by 1.15. The suggested price rounds upward once, to ₱0.01, ₱0.50 or ₱1.
3. On an existing dish the Regular price stays unchanged until you choose Use suggested price or type a new price. On a new dish it follows the suggestion while you edit costs, servings or percentages. Typing a price switches to manual. Use suggested price returns to automatic updates for the current edit. Half, large and combo prices are independent.
4. Save recipe only keeps the edited prices and rate without adding stock. Use Prepare batch only for newly cooked servings. Each saved dish keeps its own markup and rounding through backup and restore. Old recipes without those fields start from the grocery settings on the device until first saved. New recipes start from the last newly created dish's settings, or the grocery defaults if none exist. These starting preferences stay on the device. Saving a dish never changes grocery preferences.
5. At ₱455 for 35 servings, the cost is ₱13 each. A 15% markup gives ₱14.95 at centavo precision, or ₱15 with whole peso rounding. At ₱15, 31 sales recover the original ₱455 and selling all 35 yields ₱70 gross profit. The effective markup after rounding is 15.38%. A manual ₱35 price implies 169.23% markup, regardless of the suggested price. Projections describe this recipe if sold entirely as regular servings. They exclude other expenses, discounts and losses.

## Features from 1.0

1. Choose Sari-Sari Store, Carinderia or Mixed Store after naming a shop or from Settings → Business type. An existing 0.3 shop starts in grocery mode. Changing modes preserves inventory and history.
2. Quick sell shows six items per page, with filters for favorites, frequency by completed sale lines, product categories and today's menu. Set a category under More options. Product and dish images are optional.
3. In Today’s menu, list or hide dishes and repeat yesterday’s list. Recipes persist. Prepared quantities have the device date as their final sale date. Time and date are local. The date setting is an inventory rule and does not establish food safety.
4. Use either the total batch cost or a line per ingredient or overhead, for example Chicken = 400. The recipe sums the entries. Cooking creates finished stock at that cost. Ingredient entries do not consume raw inventory. Do not also record these costs as expenses or write off raw stock used in cooking. Use a separate supply ledger if required.
5. Set independent prices for half, regular and large. The default large uses 1.5 regular servings, adjustable in half steps. The dish tile adds regular, and Sizes selects alternatives. Enter extra rice as its own dish.
6. Build a combo with at least two items including other packaged products or dishes. Inventory and cost use the expanded components at checkout. Receipt quantities and prices use the combo itself. All held orders must be resolved before changing a combo.
7. Held orders reserve quantities and store the agreed prices. Resume loads a working copy. Hold again saves edits, Return order keeps the earlier version and Cancel order releases it. Checkout removes the hold in the same transaction as the sale. Resolve old orders before closing. Unsaved edits and active carts remain temporary.
8. Cash buttons replace the received amount. Use Exact or one of the six denominations. Review cash, wallets and any credit before completion.
9. Close day saves a dated report in History → Closings. Expected drawer cash equals starting cash plus cash from sales and credit collections less manually reported cash taken out. Record all cash out once including purchases and expenses paid from the drawer. This cash adjustment never changes profit. Saved closing snapshots are independent. A later correction requires another close. Best sellers use quantities in each product’s own selling unit.
10. Smart restock uses non-void sales in the last seven complete calendar days, including zeros. It splits combos into physical items. Three days of average demand are rounded up to the smallest inventory unit. At or below the low threshold the larger of that estimate and your target applies. Estimates include open reservations. Early estimates on sparse history are less reliable. Review cooked-food needs daily.
11. Record unsold, spoiled, damaged, personal or complimentary stock manually. Open a product or select Leftovers in the menu. Expired stock is excluded from sale. Choose the correct stock pool before confirming. Write-offs reduce profit once based on remaining cost. There is no undo for a confirmed write-off.

The app asks for no microphone permission and has no voice ordering. It supports a single local store without cloud sync.

## Cashier and reading comfort

Tap + or − on a cart row. Each tap adjusts a piece, one pack at its pack price, or one measured portion at its original price. For example, 100 g selected by a ₱10 amount becomes 200 g for ₱20 after one tap on +. Distinct portions stay on separate rows. The quantity between the buttons counts portions. Total weight or volume appears below them. Stock limits apply across all rows. Zero removes a row immediately. Use Undo before changing the cart or leaving Cashier. The item count in inventory changes when the sale is completed.

Select Settings → Use larger text to enlarge many labels, controls and names. Use dark mode changes the display colors. All four tabs use visible labels and a highlighted current tab.

## Name lookup

Open Inventory → Add item → Grocery product → Scan barcode. In Sari-Sari Store, skip the Grocery product selection. Choose **Use online names** on the first eligible lookup, or **Stay offline**. You can change this under Settings → Online product names. Type a barcode and tap **Find product name** for an explicit lookup. Without a barcode, enter the product name and unit directly.

The app searches saved products first. For a new eligible retail code, it asks Open Food Facts over HTTPS after opt-in. The provider receives the code, app identifier and ordinary connection information such as the IP address. Prices, photos, sales, customer records and store names are excluded. The app has no cloud backup or synchronization. No sign-in or API key is needed. The automatic search accepts numeric retail EAN, UPC or ITF-14 scans after validation. Code 39 and Code 128 scans stay local unless a user explicitly looks up a valid public code. Avoid online lookup for private labels.

The camera needs two matching decodes with the same format within 1.5 seconds. Move the package out of view for at least a second before scanning it again. This reduces single-read errors. It cannot guarantee that the right package was scanned.

Check the variant and size before saving. Tap **Name matches package** for an unchanged online suggestion, or correct the name manually. Codes are validated locally before lookup and both returned identifiers must match. For a second opinion after enabling online names, tap **Check with GS1 Philippines** and confirm **Copy and open**. This copies the code to the system clipboard and opens https://id.gs1ph.org/ in a browser. Paste into Enter GTIN and select Verify. This is a manual comparison. It does not submit the form automatically or replace the name. Use the package label when product data is missing.
 The public catalog mainly covers food, may change, and can miss products. Empty fields are filled automatically when a name is found. Existing typed names are preserved unless the user chooses **Use found name**. Type a name if the connection fails. Repeated searches can hit a rate limit. The app uses a one-second local interval and pauses after a server rate-limit response.

Product data from [Open Food Facts contributors](https://world.openfoodfacts.org/terms-of-use) under [ODbL 1.0](https://opendatacommons.org/licenses/odbl/1-0/). This includes the example product names in QA.

## Pricing

Choose pieces, kilograms or liters. Enter the amount on hand and total purchase cost for that amount. Add only the portion of extra charges attributable to this stock, once. Leave the extra cost blank if already included. Enter 0.5 kg for 500 g.

- Break-even per selling unit is combined cost divided by quantity, rounded up to the next centavo when necessary.
- The suggestion uses the exact unit cost multiplied by (1 + markup / 100), rounded up in steps of ₱0.01, ₱0.50 or ₱1. The initial markup is 25% with ₱1 rounding. Saved preferences carry forward. Markup is a percentage of cost. No market prices are fetched.
- Example with 48 pieces at ₱576 total and no extra fees gives ₱12 per piece and a suggestion of ₱15. At that price, 39 paid pieces cover the batch cost. Selling all 48 at that price gives ₱144 gross profit before other expenses. Credit, discounts, pack prices, shrinkage, expiry and separate expenses can affect actual results.
- A new product follows the recommendation until a price is entered manually. **Use suggested price** resumes automatic calculation. Zero-cost stock needs a manual price. A below-cost price triggers a warning.
- Restocking pools the value and quantity of remaining unexpired batches with the new batch. The old selling price stays until changed. The gross estimate assumes all available stock sells at a single unit price. The income report uses actual batch costs for recorded sales.

## Storage and limitations

Book.java uses integer centavos, grams, milliliters, pieces and half servings. Store edits write one replacement file with rollback on write errors. A sale takes the earliest expiring batches first. A batch remains usable through the stated expiry day. A full void restores the original batches, marks the sale void and removes its impact from the original sales period. Credit payments are account-level. A void that would create a negative debt is blocked. No partial returns, payment reversal, partial batch correction or accounting reconciliation reports are provided. This is a test register and its receipts are for internal trials.

Expenses are separate from purchases. The estimated profit is sales less cost of goods sold, write-offs and store expenses for the selected dates, including sales on credit. Opening quantities are recorded as purchases. Set total cost for the whole batch. A zero cost is treated as free stock. Fractional sale amounts by value use nearest gram or mL.

The single app-private store file is not separately encrypted. It has a 12 MiB serialized limit including photos. Small catalogs only. Writes and some listing work run on the UI thread. Backups use AES-GCM and PBKDF2-HMAC-SHA256. Only import your own known backups. Live file-provider restore has not been verified. The optional device credential prompt protects voids, restores and stock corrections. The app does not require it to view records. Clearing data or uninstalling can lose records. Unsaved forms and cart do not survive process death. Store names on historical receipt reprints reflect the current name.

Barcode recognition uses locally saved products. A continuous batch with an unknown or measured code is rejected as a whole. Review scans before sale. Reminders are shown inside the app. Camera orientation, Bluetooth Classic serial printer compatibility (plain text, ASCII), device authentication, shortcuts, photo providers, backup files and newer Android versions need physical testing. The app does not initiate or verify money transfers. Never enter wallet passwords or PINs.
