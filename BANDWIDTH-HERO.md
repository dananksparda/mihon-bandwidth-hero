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
* It is universal: every GET request is tried through the proxy, and
  the proxy response itself decides — a real image comes back
  compressed (their Content-Type starts with "image/") and is used,
  while anything else (API answers, pages, errors) is discarded and
  the original URL is loaded instead. No source or host is named
  anywhere, so images compress from every source, including ones
  whose URLs carry no file extension.
* If the proxy fails or returns an error, the request falls back to
  the original image URL instead of failing the page.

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
