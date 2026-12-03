# Publishing Aurophile on Google Play

Everything Play Console asks for, in order, with the answers filled in. Play Console's menus move around from time to time, so look for the section names below if a button isn't exactly where described.

## Files you'll upload

All of these are in the project folder on the Mac.

| What | File |
|---|---|
| App bundle | `Aurophile-1.1.aab` (made by `play.sh`) |
| App icon, 512 × 512 | `play/graphics/icon-512.png` |
| Feature graphic, 1024 × 500 | `play/graphics/feature-1024x500.png` |
| Phone screenshots | `play/screenshots/*.png` |
| Store text | `play/listing/en-US/` (title, short and full description) |

Privacy policy URL: **https://github.com/upendrku/aurophile/blob/main/PRIVACY.md**

## 1. Create the developer account

1. Go to https://play.google.com/console and sign up as a **personal** account.
2. Pay the one-time registration fee and verify your identity with a government ID.
3. Play Console may also ask you to confirm you have an Android device by signing in to the Play Console app on your phone.

The developer name you choose is shown publicly on the store listing.

## 2. Create the app

**Home → Create app**

| Field | Answer |
|---|---|
| App name | Aurophile: Aurora Forecast |
| Default language | English (United States) |
| App or game | App |
| Free or paid | Free |
| Declarations | Tick both (Developer Program Policies, US export laws) |

## 3. Set up your app (App content)

| Section | Answer |
|---|---|
| Privacy policy | https://github.com/upendrku/aurophile/blob/main/PRIVACY.md |
| App access | All functionality is available without special access |
| Ads | No, my app does not contain ads |
| Content rating | Category: All other app types (or Reference/News/Educational). Answer **No** to every question: violence, sexuality, language, controlled substances, gambling, user interaction, sharing location, digital purchases. Expected rating: Everyone / PEGI 3 |
| Target audience | 13–15, 16–17 and 18+. Don't tick any under-13 group. The app is not designed to appeal to children |
| Data safety | Does your app collect or share any of the required user data types? **No**. The app has no account, so no account-deletion URL is needed |
| Government app | No |
| Financial features | None |
| Health | None |
| News app | No |
| Full-screen intent (if asked) | The app shows a full-screen, alarm-style alert only for strong aurora, and only after the user enables it in settings. Users grant the permission themselves from the app's Settings screen, so it doesn't need to be granted by default |
| Foreground services (if asked) | None. Background checks use WorkManager jobs |

## 4. Store listing

**Grow → Store presence → Main store listing**

- **App name, short description, full description:** paste from `play/listing/en-US/`
- **App icon:** `icon-512.png`
- **Feature graphic:** `feature-1024x500.png`
- **Phone screenshots:** upload the files in `play/screenshots/` in numbered order
- **Category:** Weather
- **Contact email:** an address you're happy to show publicly

## 5. Closed test (required for new personal accounts)

1. **Test and release → Testing → Closed testing → Create track**, or use the default "Closed testing" track.
2. **Testers:** add at least **12** people by email, or create a Google Group and add that. Recruit 15–20 in case a few drop out.
3. **Create release:** upload `Aurophile-1.1.aab`. When Play offers **Play App Signing**, accept the default (Google manages the app signing key; your file in `signing/` is the upload key).
4. Release notes: `First test release of Aurophile.`
5. Pick countries (at least the ones your testers are in), then **Review and roll out**.
6. Once the test is approved, copy the **opt-in link** and send it to your testers (message below).
7. Testers must stay opted in for **14 days in a row**. Ask them to open the app a few times.

### Message for testers

> Hi! I've built an Android app called **Aurophile** that forecasts your chances of seeing the northern lights in Fairbanks, Alaska. Google requires 12 people to test it for 14 days before it can go public. Could you help?
>
> 1. On your Android phone, open this link and tap **Become a tester**: [opt-in link]
> 2. Install Aurophile from the Play Store link on that page.
> 3. Keep it installed for 2 weeks and open it a few times. Any feedback is welcome!

## 6. Go live

After 14 days:

1. **Dashboard → Apply for production access**, then answer the questions about your test.
2. When approved, go to **Production → Create release**, add the same (or a newer) bundle, and roll out.

## Updating the app later

1. In `app/build.gradle.kts`, raise `versionCode` by 1 and update `versionName`.
2. Run `bash play.sh` to build a new `.aab`.
3. Upload it as a new release.

The upload key in `signing/` must be the same every time, so keep it backed up.
