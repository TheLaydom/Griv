# Grivei

Grivei protects older people in Romania from scam SMS messages, emails and phone calls. It says whether a message is a scam, explains why in two short sentences in Romanian, reads the answer aloud and gives one clear next step. Built at the WAI 2026 Hackathon (Theme 2: Anti-fraud shield for grandparents).

**Users:** a person over 65 with a smartphone, and the grandchild who installs it and keeps an eye on alerts.

## Links

| What | Link |
|---|---|
| Website / app (works on any phone, installable) | https://grivei-vercel.vercel.app |
| Server (the middleman, holds the AI key) | https://grivei-api.vercel.app |
| Live test on 100 messages | https://grivei-api.vercel.app/test.html |
| Family pairing page | https://grivei-api.vercel.app/familie.html |
| Chrome extension (Gmail, WhatsApp Web, card-guard) | https://grivei-api.vercel.app/grivei-extension.zip |
| Android app (APK) | https://grivei-vercel.vercel.app/Grivei-Native.apk |

## What's in this repo

| Folder | Contents |
|---|---|
| `web/` | The website / installable app (single HTML file, voice, call screen, number lookup) |
| `server/` | Vercel functions: `/api/check`, `/api/number`, `/api/report`, `/api/call`, `/api/site`, `/api/family`, `/api/health` |
| `extension/` | Chrome extension 2.1: "Verifică cu Grivei" button and automatic checks in Gmail, WhatsApp Web, warnings on fake payment pages and when typing personal data into chatbots |
| `testset/` | The 100-message test set (50 scams, 50 real messages) |
| `apk/` | Android app build |
| `android-reference/` | Android Studio project (SMS + notification reading, call screening, call recording) |

## How it works

Every app sends the message to the server. The server hides personal data (phone numbers, cards, IBAN, CNP), checks links against the official domains of Romanian banks, couriers and institutions, looks the sender up in the number database, and asks Gemini for a verdict with a fixed schema: `frauda`, `suspect` or `legitim`, two sentences, one step. The Gemini key never leaves the server.

## Measurement

Test set: 100 messages written by the team following the patterns in public DNSC alerts. 50 scams (parcel fee, blocked account, "your grandson had an accident", ANAF, investments, fake police, WhatsApp code theft) and 50 real messages, including tricky ones (real bank SMS, authentication codes, courier notifications with official links).

Result on the live server (6 December 2026, model gemini-3.5-flash-lite):

| | Result |
|---|---|
| Scams missed (marked "pare în regulă") | **0 / 50** |
| Real messages marked as fraud | **0 / 50** |
| Real messages marked "fiți atenți" | **1 / 50** |
| Correct overall | **99 / 100** |

A scam counts as missed only if Grivei says it looks fine; "fiți atenți" still warns the person. Run it again yourself at https://grivei-api.vercel.app/test.html.

## Limits and failure case

- **L32**, a real message: "Andrei aici, mi-am luat telefon nou, numarul vechi nu mai merge. Te sun diseara sa vorbim." Grivei said "fiți atenți", because "I have a new number" is exactly how the "mom, I changed my number" scam starts. Here the message asks for nothing, so it is a false alarm.
- The test set was written by us, not taken from real inboxes, so real scams may be harder.
- AI answers can differ slightly between runs.
- iPhone does not let any app read SMS or other apps' messages; there Grivei works through the website, sharing and Apple's SMS filter.
- Android 10+ restricts call recording; it works best on speakerphone.

## Responsible use

- Personal data is masked before it reaches the AI; call recordings stay on the phone.
- Grivei never asks for codes, passwords or card details.
- Every answer is labelled as AI-generated.
- Sources: DNSC public alerts; reported numbers from Newsweek România (2024); ANCOM decision on blocking spoofed Romanian numbers (2025).
