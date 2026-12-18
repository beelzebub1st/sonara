# Sonara

**Louder. Cleaner.**

Free Android volume boost for headphones and speakers — strong clean gain without crackle, optional tone shaping, and tips/donations.

## Features

- Clean **Dynamics engine** (Android 9+): one `DynamicsProcessing` effect on the global mix — input drive, 4-band compressor that protects the treble, and a stereo-linked limiter just under 0 dBFS, so top notes stay smooth instead of crackling
- Continuous boost dial **100–200%** mapped to a realistic **0 to +15 dB** drive (125% ≈ +5 dB, 150% ≈ +10 dB, 200% = +15 dB); extra loudness comes from compression, not clipping
- Optional tone / presets run inside the same effect (pre-EQ), so the chain is always a single effect
- Automatic fallback to a gentle `LoudnessEnhancer` (max +15 dB) on Android 8 or devices without DynamicsProcessing; a **Classic engine** switch in Settings forces it
- Auto-pauses boost and tone during phone / VoIP calls so speakerphone stays clear
- Side volume keys via Accessibility (optional)
- Free forever — Support tab for Ko-fi / PayPal tips

## Install (Samsung)

1. Turn **Auto blocker** off: Settings → Security and privacy → Auto blocker  
2. Install `Sonara-install.apk` from your computer  
3. Or build:

```powershell
.\sign-install-apk.ps1
```

## YouTube Music — best setup

1. Open YouTube Music, play a track, set media volume to **100%**
2. Open **Sonara** → turn **Master boost** on  
3. Tone is optional (it runs inside the same clean engine)  
4. Try **150%**, then **175%** or **200%** if you want more  
5. Settings → unrestricted battery + optional volume keys

## Donations

Edit before sharing:

`app/src/main/res/values/strings.xml`

- `donate_kofi_url` → your Ko-fi / Buy Me a Coffee link  
- `donate_paypal_url` → your PayPal.me link  

Users tip from the **Support** tab. No ads, no IAP required for sideload builds.

## Hearing safety

High gain can damage hearing and drivers. Start low. Media streams only — boost pauses automatically on calls.
