# Sonara

**Louder. Cleaner.**

Free Android volume boost for headphones and speakers — strong clean gain without crackle, optional tone shaping, and tips/donations.

## Features

- Clean **LoudnessEnhancer** path (single session-0 effect; no stacked EQ/bass that causes static)
- Continuous boost dial **100–200%** (up to about **+100 dB** target at 200%)
- Auto-pauses boost and tone during phone / VoIP calls so speakerphone stays clear
- Optional EQ / presets (leave Tone off for maximum clarity)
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
3. Leave **Tone** off  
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
