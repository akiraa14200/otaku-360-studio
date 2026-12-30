# OTAKU 360 — Poster Studio

A mobile-first, browser-based editorial poster maker. Built for OTAKU 360 news graphics.

## Features
- Upload local JPG, PNG or WebP artwork
- 4:5, 1:1 and 9:16 poster formats
- Editable category, headline, description and issue label
- Accent colour presets and custom colour
- Image fill/fit and vertical positioning
- High-resolution 1080px-wide PNG export
- No AI generation credits or backend required

## Run locally
Open `index.html` in a modern browser. For local development, any static server works.

## Deploy
Import this GitHub repository into Vercel. No build command or environment variables are required; use the repository root as the output directory.

## Privacy
Artwork is processed in the browser and is not uploaded to a server.

Mobile 4:5 layout overflow fix included.

Daily poster mode and draggable image framing are now included.


## SOURCE newsroom
The SOURCE workspace aggregates four provider integrations: AniNewsAPI (JSON), AniNews Hub (combined RSS), Anime Feeds (RSS feeds documented by that project), and AniNews (its published JSON snapshot). The Vercel serverless route is `/api/source/news`. Provider failures are isolated so one unavailable feed does not stop the others. Stories are normalized and deduplicated before display. The editor handoff fills Daily or Weekly fields; review all facts and images before publishing. Original publishers retain ownership of their articles and artwork.
