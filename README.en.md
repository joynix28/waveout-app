<div align="center">
  <img src="docs/images/icone.png" width="96" alt="WaveOut icon">
  <h1>WaveOut</h1>
  <p><b>Pushes water and dust out of your speakers.</b><br>A free, open source Android app. No ads, no account, no internet.</p>
  <p>
    <a href="https://github.com/joynix28/waveout-app/releases/latest"><img src="https://img.shields.io/github/v/release/joynix28/waveout-app?label=version&color=0A7FB0" alt="Version"></a>
    <img src="https://img.shields.io/badge/Android-9%2B-3DDC84?logo=android&logoColor=white" alt="Android 9+">
    <img src="https://img.shields.io/badge/languages-7-8A44D6" alt="7">
    <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-FFBE00" alt="MIT"></a>
    <a href="https://github.com/joynix28/waveout-app/releases"><img src="https://img.shields.io/github/downloads/joynix28/waveout-app/total?label=downloads&color=19B5D8" alt="Downloads"></a>
  </p>
  <p><a href="https://github.com/joynix28/waveout-app/releases/latest"><b>Download the APK</b></a> · <a href="#install">Install</a> · <a href="docs/science.md">The science (French)</a> · <a href="CHANGELOG.md">What's new (French)</a> · <a href="README.md">Français</a></p>
</div>

<img src="docs/images/en/accueil.webp" alt="Three WaveOut screens: home with its water droplet, a session with its timer, and the lab">

## Speaker down, press start

- **16 programs**: water, splash, deep water, fine droplets, dust, clogged grille, drying, vibration only… Each one shows its curve and says why.
- **The speaker you want**: bottom, top, call earpiece, alternating, or everywhere at once. The screen shows where the sound *actually* comes out.
- **Any duration**, from 5 seconds to 30 minutes, with a **timer** in the app, the notification and the widgets.
- **Fine volume control**: from a whisper to the maximum, even with the phone at full volume. WaveOut raises the volume for the session, then puts it back.
- **Your ears come first**: headphones connected? The sound stops before it gets loud.

<img src="docs/images/en/reglages.webp" alt="Speaker choice, duration, volume, and the lab">

## The lab

From **20 to 20,000 Hz** on a dial, and the sound changes as you turn it. Five waveforms, beats, sweeps, 16, 24 or 32-bit PCM up to 192 kHz. Keep your sound as a program, or export it as WAV.

**How big is the droplet?** Every droplet wobbles at its own frequency. Give its size and WaveOut works out the note.

## Is it clean?

<img src="docs/images/en/verifier.webp" alt="The program list, the microphone measurement and the listening test">

The phone plays twelve notes and listens with its own mic. Measure once when it's dry: later ones are compared with it, and the app tells you if something is still there. Nothing is recorded.

## 15 widgets

<img src="docs/images/en/widgets.webp" alt="WaveOut widgets on the home screen">

Quick water, timer, programs, speakers, power, duration, frequency, week, tip, dashboard… Plus two quick settings tiles and four shortcuts.

## With Shizuku, if you like

Everything works without it. With [Shizuku](https://shizuku.rikka.app), WaveOut can also vibrate when vibrations are off, turn on Do not disturb during the session, and switch off the mono setting that mixes top and bottom. Everything is put back afterwards.

## Does it work?

Sound helps water leave the space in front of the speaker. It doesn't dry the inside, and no study proves that one frequency is magic. We explain [where our settings come from](docs/science.md) (in French), and what we couldn't find.

> [!WARNING]
> Keep the phone away from your ears, children and animals. Salty, sugary or soapy water, or a phone that heats up: turn it off and take it to a repair shop.

## Install

1. [Download the APK](https://github.com/joynix28/waveout-app/releases/latest) to your phone.
2. Open it, and allow the installation if Android asks.
3. Had 1.0.0? Uninstall it first: the signature has changed.

## Permissions

| | |
|---|---|
| Vibration, sound, background session | The heart of the app |
| Notifications | The timer. Optional |
| Microphone | Only for the measurement. Optional |
| Internet | **Never requested. GitHub checks it on every build** |

## Build

```bash
git clone https://github.com/joynix28/waveout-app.git && cd waveout-app
./gradlew :app:assembleDebug
```

GitHub builds, tests and photographs every push on simulated phones, from Android 9 to 16. Kotlin, Jetpack Compose and Material 3; texts live in `tools/langues`, widgets in `tools/widgets.py`. A translation to fix? One line is enough.

## Licence

[MIT](LICENSE). Icons : [Phosphor](https://phosphoricons.com) (MIT).
