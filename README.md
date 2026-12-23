# Exploratu

Thesis Project for the senior year of the Degree in Multimedia Engineering (2019). Exploratu is a fully native app for Android written in Kotlin using ML Kit, Material Design, Google Jetpack among other libraries. It got the maximum score (10/10) and the mention of Honors by a tribunal composed of multiple professors of the Polytechnic School of the University of Alicante.

Additionally, it also got the 3rd award in the "Premios TFG/TFM de la Cátedra de Estudios Turísticos「Pedro Zaragoza Orts」de la Universidad de Alicante", being chosen as one of the most interesting and promising thesis of the year 2018/2019 in the area of tourism.

## Summary

Just point at the prices and watch the exchange besides the original currency 📸💲. It uses your camera and OCR (Optical Character Recognition) technology to extract the original price, it converts into your desired foreign money and shows the resulting price using AR (Augmented Reality) next to the original amount.

Exploratu provides rates for 147 currencies, updated daily, for updated and accurate exchange rates. Nevertheless, it still allows going offline and being able to use it on those well-deserved vacations! ✈☀🏖😎✌

The different currency and foreign exchanges can be easily searched using their name, the country where they are used, symbol and others. It even includes an automatic detector for making this step even easier!

- [PlayStore](https://play.google.com/store/apps/details?id=xyz.izadi.exploratu)
- [Product Hunt](https://www.producthunt.com/posts/exploratu)

## Paper
Exploratu has been the end-of-degree thesis project for my Multimedia Engineering Degree. As such, I wrote a paper following all the process behind it: from where the idea came to the whole development process, methodologies followed etc. You can find it in the University of Alicante's repository (in Spanish):
http://hdl.handle.net/10045/97010

Besides, feel free to go over the [slides](https://docs.google.com/presentation/d/16JE8mCtjxFI5zZUyICWzgy36GmkqI4g9stE5gfsrgyQ/edit?usp=sharing) used in while deffending the paper against the tribunal.

## Trying Exploratu

[![Video of users trying the app](https://i.imgur.com/VYSEMTL.png)](https://www.youtube.com/watch?v=iaSOO_2YuSQ)

## Architecture
<img src="https://i.imgur.com/bfaEYej.png" alt="Architecture Scheme" height="512">

## Releases

Every push to `main` builds a signed release APK and puts it on the [Releases](https://github.com/swarfte/price-hover/releases) page, named after the day of the build: `2026.12.23 (build1)`, then `(build2)` for the next build of that day, and so on.

The APK is signed with a keystore kept in the repository's secrets (Settings → Secrets and variables → Actions):

| Secret | Content |
| --- | --- |
| `KEYSTORE_BASE64` | the keystore file (`.jks` or `.keystore`), Base64-encoded |
| `KEYSTORE_PASSWORD` | the password of the keystore |
| `KEY_ALIAS` | the name of the key inside it |
| `KEY_PASSWORD` | the password of that key; the same as the keystore's for the debug keystore and for keystores made by today's `keytool` (PKCS12) |

Any keystore works. The Android Studio debug keystore (`~/.android/debug.keystore`, password `android`, alias `androiddebugkey`) is the convenient one for a phone that also gets builds from Android Studio: releases and Android Studio builds then replace each other without uninstalling the app. A keystore of its own keeps the release key apart from the debug one; the app has to be uninstalled once before the first release fits.

To put the Base64 text of the debug keystore on the clipboard:

```sh
# Git Bash
base64 -w 0 ~/.android/debug.keystore | clip
```

```powershell
# PowerShell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("$env:USERPROFILE\.android\debug.keystore")) | Set-Clipboard
```



