# WeatherWall

Android live wallpaper that displays a cozy illustrated room scene whose lighting and weather effects match the real conditions outside (sunny, rainy, snowy, cloudy, night, etc.).

Inspired by the dynamic MacBook wallpaper demo.

## Download the APK

1. Go to the **Actions** tab of this repository.
2. Select the latest successful **Build APK** workflow run.
3. Download the **WeatherWall-APK** artifact (it is a ZIP containing the APK).
4. On your Android phone, install the APK (you may need to allow unknown sources).
5. Long-press the home screen → Wallpapers → Live wallpapers → select WeatherWall.

## Features
- Real weather from Open-Meteo (no API key needed)
- Automatic day / evening / night lighting
- Rain, snow, and clear conditions with particle effects
- Cozy room + window view theme
- City selection or device location

## Building yourself
The GitHub Actions workflow builds a debug APK automatically on every push to main.
