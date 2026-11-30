# Mihon + Bandwidth Hero

This fork adds Bandwidth Hero image compression to Mihon, on top of
upstream Mihon 0.21.3.

## What it does

An OkHttp interceptor
(`core/common/.../network/interceptor/BandwidthHeroInterceptor.kt`,
registered in `NetworkHelper`) rewrites image requests — manga pages,
downloads and covers — through the proxy at
`bandwidth-hero-proxy-jitdk05hg-rokagaminegmailcoms-projects.vercel.app/api/index`
as `?url=<original>&jpeg=0&bw=0&l=60`.

* Quality is **60**, not the proxy default of 10: manga pages are line
  art and text, and quality 10 blurs them.
* Only URLs ending in an image extension (jpg, jpeg, png, webp, gif,
  avif, jxl) are rewritten. API calls, chapter lists and other
  requests pass through untouched.
* If the proxy fails or returns an error, the request falls back to
  the original image URL instead of failing the page.

## v2 — Compression settings (Settings > Advanced)

A new **Compression settings** screen (Settings > Advanced >
Compression settings, `SettingsCompressionScreen.kt`) mirrors the
Bandwidth Hero browser extension, backed by four new preferences in
`NetworkPreferences`:

* **Enable image compression** (on by default)
* **Proxy URL** — the proxy base URL, with or without `/api/index`;
  an invalid URL is rejected with a toast. It is **empty by
  default on purpose**, so nobody else's install can use the
  owner's proxy: fill it in once after installing, otherwise
  images load from the original source uncompressed.
* **Compression** — Low (WEBP 80), Medium (WEBP 60, default), High
  (WEBP 40), Extreme (WEBP 20)
* **Convert to black & white**

The interceptor reads these on every request, so a change applies
immediately without restarting the app.

## Limits to know

* Sources behind Cloudflare, login walls or strict referer checks can
  fail through the proxy, because the image is fetched by the Vercel
  server, not by the phone. The fallback only helps when the proxy
  itself errors, not when the source rejects the proxy.
* The proxy is on Vercel Hobby: 100 GB/month and 1M function
  invocations/month. Every manga page is one invocation.

## Build

Pushing to the `bandwidth-hero` branch (or running the workflow by
hand) builds the APK in GitHub Actions
(`.github/workflows/bandwidth-hero.yml`, `./gradlew assembleRelease -Pdist=ci`).
Download the `mihon-bandwidth-hero` artifact — use the arm64 APK on
most phones, universal if unsure.

## Install

This build is signed with a debug key, not Mihon's official key, and
has the same package name (`app.mihon`). Back up Mihon first
(Settings > Data and storage > Create backup), uninstall the official
Mihon, then install this APK. Restoring the backup brings the library
back.
