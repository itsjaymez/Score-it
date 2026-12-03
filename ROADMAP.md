# Score It roadmap

## Done
- Spin-to-score wheel with haptic ticks, undo, rounds and a score sheet
- Games home: new game, in progress, finished
- Nine per-game themes
- Dice tray: d4 to d20, flick or shake to roll, hold the dice button and shake
- Settings: sound, vibration, wheel and shake options
- Android phone app built by GitHub Actions
- Android tablets: full-screen layout, larger wheel, wider card grid, tablets can rotate

## Next
- **iPhone and iPad**: see "Other platforms" in the README.
- **Play Store release**: private upload key, store listing, screenshots, privacy policy.

## Future ideas

### Accounts and shared games
Everyone at the table can score the same game from their own phone, and it stays in sync.

- **Accounts**: sign in with Google or Apple. No passwords to manage.
- **Invite to a game**: share a link or show a QR code; friends tap it to join. Friends you've played with before appear in a list for next time.
- **Live sync**: every spin, round change and undo appears on everyone's phone within a second. Each person keeps the game in their own history.
- **Works offline**: scoring never waits on the network. Changes queue up and sync when the connection comes back.
- **Who did what**: the history shows who added each score, so disputes are easy to settle.

**How it fits the current app.** Each game is already stored as a list of events (a score change, a new round, an undo). Shared games sync that list instead of the totals. Events from different phones merge cleanly because each one is added, never edited. Totals are always rebuilt from the list.

**Likely building blocks**
- Sign-in and a database with live updates: Firebase (Authentication and Firestore) or Supabase. Both have free tiers that would cover early use.
- Invite links that open the app: Android App Links and iOS Universal Links.
- A small server rule set so only invited players can read or write a game.

**Things to decide first**
- Can a guest score without making an account?
- Who can end, reset or delete a shared game: only the host, or anyone?
- What happens if two people spin the same player's dot at the same moment? Both changes should count, but players should see that it happened.
- Privacy policy and account deletion, which both app stores require once there are accounts.
