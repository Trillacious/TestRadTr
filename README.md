# Trill Safe Hood (React Web App)

Cleveland, Tennessee public safety companion rewritten from Android (Kotlin/Compose) to **React 18 + Vite + TypeScript + Tailwind CSS v4**.

## Features

- **Brand Intro & Truck Gate**: 3-scene 3D perspective canvas intro (`Great Vibes` / `Orbitron`), bouncing handcuffs background, animated truck loading bar with rotating wheels and strobe lightbar, and Terms acceptance gate.
- **Live Console & Radio Decoder**:
  - Manual HLS (`.m3u8`) and public audio stream playback via `hls.js` with Web Audio DSP (bandpass filter, dynamics compressor, gain, and 22-bar RMS signal meter).
  - Live browser transcription via Web Speech API, manual dispatch line decoding, or optional Custom Whisper API file transcription.
  - Spoken-digit normalization, APCO 10-code/signal extraction, plain-English breakdowns, matter grouping, learned correction rules, keyword trigger alerts with audio tones & toast banner, incident mention log, and Cleveland quick-pinning.
  - Recording & clip saving via `MediaRecorder`.
- **Channels**: Category filters, search, favorites, scan mode, and add/edit/delete stream management. Fresh installs intentionally start blank.
- **Cleveland & Bradley Map**: Live **OpenFreeMap** (MapLibre GL) map with official Tennessee ArcGIS boundary polygons, 11 curated Cleveland public places, **RainViewer** animated radar, **NWS** Tennessee weather alerts, custom GeoJSON overlay support, click-to-drop custom pins, and community GPS safety reports with optional photo thumbnails.
- **Speed HUD**: High-contrast GPS speedometer over a faint 2D map with MPH/KM/H toggle, HUD mirror mode, compass rose, and expandable telemetry.
- **Bradley County Just Busted**: Date navigator, search, local archive cache, text-paste report parser (`Offender's Name:` format), full-color cards, detail modal, and PNG Share Card generator.
- **Community Mini Forum & Moderation**: Local account/role profiles (`user`, `moderator`, `admin`), pending approval queue, 1–10 ratings, comments, L1–L3 urgency banner broadcast, moderator write-ups, ban manager, and global radio source publisher.
- **Tools & Settings**: Trigger manager, speech engine selector, searchable 10-code guide, 7 themes (default `Trill Dark`), `BroadcastChannel` transcript casting, and JSON export.

## Local Development

```bash
npm install
npm run dev
```

Runs on `http://0.0.0.0:3000`.

## Production Build & Type Check

```bash
npm run lint
npm run build
```

## Browser Adaptations & Limitations

- **Persistence & Accounts**: Device-local `localStorage` replaces Android Room/Firestore so every screen works offline out of the box without requiring cloud credentials.
- **Audio / PDF CORS**: Some third-party HLS streams and direct county jail PDF CDN downloads are restricted by browser CORS policies; `JailScreen` includes a direct Source PDF link plus a Paste & Parse importer.
- **Permissions**: Live microphone transcription, clip recording, and Speed HUD require browser microphone/location permissions.
