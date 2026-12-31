# Tindahan

**An offline Android cashier and inventory app for sari-sari stores, carinderias and mixed stores in the Philippines.** Developed by Daryl Forones.

[Download Tindahan 1.3.1 for Android (ZIP)](downloads/Tindahan-Android-1.3.1.zip) · [User guide](docs/Guide.md) · [Build and test](docs/Development.md)

Tindahan lets you ring up a grocery item and a cooked meal in the same sale. Track remaining stock in pieces, weight, volume or servings. See daily sales, estimated profit and customer balances on one phone.

<p>
  <img src="docs/screenshots/Inventory.png" width="29%" alt="Inventory with stock alerts and draft controls">
  <img src="docs/screenshots/Dark.png" width="26%" alt="Add a grocery product, dish or combo meal">
  <img src="docs/screenshots/Cashier.png" width="29%" alt="Cashier with separate dish and grocery sections">
</p>

*Screens from version 1.3 using a fictional store. Version 1.3.1 updates the developer credit and version shown in Settings.*

## Try it on Android

1. Download the ZIP above and extract **Tindahan-1.3.1.apk**. Android 8 or later is required. Check the [file hashes](downloads/SHA256SUMS.txt) before installing.
2. Enter a store name. Choose **Sari-Sari Store**, **Carinderia** or **Mixed Store**.
3. Open **Inventory → Add item**. Add your first product or dish. In Mixed Store you can also create a combo from two or more items.
4. Try a sample sale in **Cashier** and review the result in **History**.

Already using Tindahan? Save a password-protected backup under **Settings → Backup and restore** before updating. Install over the existing app. Stop if Android asks you to uninstall first.

## What you can do

| Task | How Tindahan helps |
| --- | --- |
| Price a dish | Enter batch cost, servings and a markup. Review the suggested price or set your own. |
| Run the counter | Scan a barcode or tap an item. Adjust quantities, hold orders and record cash, digital payments or credit. |
| Correct an entry | Move unused batches to drafts or remove mistaken entries. Sales and waste protect used batches. |
| Check the day | Review sales, expenses, estimated profit, unpaid balances and stock alerts. |
| Make text easier to read | Choose larger text or dark mode in Settings. |

For example, ₱400 for 10 servings costs ₱40 per serving. A 40% markup suggests ₱56. Selling all 10 at that price gives ₱160 gross profit before other expenses.

## Data and limits

This is a single-device pilot for small stores. Use it for internal tracking. Keep your normal records while evaluating it. It does not process payments or issue official tax invoices.

Records stay in the app on your phone. There is no cloud sync or automatic recovery. The live store file has no separate app-level encryption. Keep backups and passwords safe. Online barcode lookup is optional. If enabled, Open Food Facts receives the product code and connection details. Check the product name and size before saving.

## Credits

- Tindahan was developed by **Daryl Forones**. No open-source license has been selected for the original application code.
- ZXing Core 3.5.3 is bundled under [Apache 2.0](lib/LICENSE-ZXing.txt). See [third-party notices](lib/NOTICE.txt).
- Optional catalog data comes from [Open Food Facts contributors](https://world.openfoodfacts.org/terms-of-use) under [ODbL 1.0](https://opendatacommons.org/licenses/odbl/1-0/).
