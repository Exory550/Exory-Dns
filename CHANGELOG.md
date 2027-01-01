# Changelog

## 1.1.0

### Added
- Pause protection for 5 or 15 minutes, then it turns itself back on
- Today's request and blocked counts on the home screen (Advanced Mode, stored only on the device)
- SociaBuzz link to support development
- Automatic on/off by network: only on mobile data or only on Wi-Fi
- Home screen widget
- Back up and restore settings

### Changed
- Targets Android 14 and asks for the notification permission on Android 13 and newer

### Fixed
- Running in the foreground and activating on boot now start a proper foreground service
- The Quick Settings tile is available to the system
- The app filter lists your installed apps on Android 11 and newer, and keeps boxes ticked directly
- The Settings button in the notification opens the settings screen again
- A pause ends on time while the phone is asleep

## 1.0.0

First stable release.

### Added
- Redesigned About page that follows the app language
- Saweria link to support development

## 1.0.0-beta.1

First test release, forked from Daedalus.

### Added
- New home screen with power button, latency and protocol picker
- One-tap ad blocking and fastest server search
- Log search and filters
- English or Indonesian language setting
- DNS test for DoH servers

### Changed
- Exory DNS name, icon and theme
- One choice per provider; the backup server is filled in automatically
- Back arrow navigation on every page except home

### Fixed
- DoT uses port 853 and verifies the server certificate
- Power button not updating after a theme or language change

### Removed
- Google DoH JSON (replaced by DoH RFC8484)
- Incomplete Chinese translations
