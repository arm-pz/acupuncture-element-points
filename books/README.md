# Shu Atlas Books (preview)

A one-page bookshop for the institute's Malayalam acupuncture books, meant for `books.shuatlas.com`.
It is a single self-contained `index.html`: Malayalam first with an English switch, a book list,
a cart, a choice between pickup at a Kerala stockist and tracked India Post, UPI payment
(deep link plus QR code), and the order sent as a prefilled WhatsApp message.

Nothing here is live. This folder is not part of the `shu-atlas` Worker build
(`tools/build-site.py` only serves the pages listed in `shu-serve.js`), and `wrangler.jsonc`
has no `books.shuatlas.com` route.

## Fill in before going live

Everything to change sits in the `CONFIG` block at the top of the script in `index.html`.

| Setting | What goes there |
| --- | --- |
| `payeeName` | The institute's name as it should show in the UPI app |
| `upiId` | The institute's UPI ID (`name@bank`) |
| `whatsapp` | The institute's WhatsApp number, country code first, digits only |
| `books` | Real Malayalam and English titles, prices, and weight per copy in grams |
| `stockists` | Alumni institutes in Kerala that hold stock for pickup |
| `setDiscount` | Rupees off for a full set (currently a sample value) |
| `postSlabs`, `postTax` | Postage table. The defaults are India Post Gyan Post slabs from 1 May 2025; use them only if the books qualify, otherwise put in parcel rates |
| `razorpayLink` | Optional Razorpay payment page link, for card and net banking |
| `sheetWebhook` | Optional Google Apps Script web app URL; each order is posted to it as JSON |

Covers are drawn placeholders. Replace `cover()` with real cover images when they exist.

The Malayalam wording needs a check by a native reader.

## How orders work

1. The reader adds books, picks pickup or post, and fills in name, phone and address.
2. They pay with the UPI button (opens their UPI app with the amount filled in) or scan the QR code.
3. They press "Send order on WhatsApp", which opens a chat with the institute holding the full
   order text and an order number. The order is also saved on their phone, and posted to the
   sheet if `sheetWebhook` is set.
4. The institute matches the UPI reference to the order and books the parcel or tells the stockist.

## Serving it on books.shuatlas.com (not done)

Either add a small second Worker or a Cloudflare Pages project for this folder with
`books.shuatlas.com` as its custom domain, or add the subdomain as a route on the existing
Worker and serve `books/index.html` for it. Both change DNS and deployments, so they wait
for the owner.

Local preview: `npx serve books` or open `books/index.html` in a browser.
