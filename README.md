# Device Discovery App

An Android application that implements OAuth 2.0 authentication, mDNS network device discovery, and public IP information retrieval.

## Features

### Part 1: Login
- OAuth 2.0 authentication using Google Sign-In (via AppAuth library)
- Token caching for silent authentication on subsequent launches
- Force logout when network is unavailable during silent authentication

### Part 2: Home Screen - Discovery
- mDNS/NSD protocol-based network device discovery
- Discovers various device types: AirPlay, Chromecast, Printers, Scanners, Smart Home devices, etc.
- Displays discovered devices in a RecyclerView with:
  - Device name
  - IP address
  - Online/Offline status
- SQLite database storage for discovered devices
- On app relaunch, loads cached devices from SQLite and updates their status based on new discovery

### Part 3: Detail Screen
- Navigate to detail screen by tapping any device
- Fetches current public IP address using https://api.ipify.org
- Retrieves geographical and organization info from https://ipinfo.io
- **No third-party libraries used for API calls** - uses native `HttpURLConnection`
- Displays:
  - Device information (name, local IP, service type, port, status)
  - Public IP information (IP, city, region, country, location, company, carrier, postal code, timezone)

## Technical Stack

- **Language**: Java
- **UI**: XML layouts
- **Authentication**: AppAuth for Android (OAuth 2.0)
- **Database**: SQLite (native Android)
- **Network Discovery**: Android NsdManager (mDNS/DNS-SD)
- **HTTP Client**: Native Java HttpURLConnection (no third-party libraries)
- **Architecture**: Activity-based with separation of concerns

## Project Structure

```
app/src/main/java/com/example/usttest/
├── USTTestApplication.java        # Application class
├── data/
│   ├── local/
│   │   ├── DeviceDatabase.java    # SQLite database helper
│   │   └── TokenManager.java      # SharedPreferences for tokens
│   └── model/
│       ├── Device.java            # Device data model
│       └── IpInfo.java            # IP info data model
├── discovery/
│   └── MdnsDiscoveryService.java  # mDNS discovery service
├── ui/
│   ├── login/
│   │   └── LoginActivity.java     # OAuth login screen
│   ├── home/
│   │   ├── HomeActivity.java      # Device list screen
│   │   └── DeviceAdapter.java     # RecyclerView adapter
│   └── detail/
│       └── DetailActivity.java    # Device details screen
└── util/
    └── NetworkUtils.java          # Network utilities & HTTP client
```

## Setup Instructions

### Prerequisites
1. Android Studio Arctic Fox or later
2. Android SDK 24+ (minimum)
3. JDK 8+

### Google OAuth Setup

1. Go to [Google Cloud Console](https://console.cloud.google.com/)
2. Create a new project or select an existing one
3. Navigate to "APIs & Services" > "Credentials"
4. Create an OAuth 2.0 Client ID for Android
5. Configure the OAuth consent screen
6. Copy the Client ID and update it in `LoginActivity.java`:
   ```java
   private static final String CLIENT_ID = "YOUR_CLIENT_ID.apps.googleusercontent.com";
   ```

### Building the App

1. Clone the repository
2. Open the project in Android Studio
3. Update the OAuth Client ID in `LoginActivity.java`
4. Sync Gradle files
5. Run on a device or emulator

## Testing mDNS Discovery

### If no mDNS devices are available:

**Windows:**
- Install [ApowerMirror](https://www.apowersoft.com/phone-mirror)
- This creates an AirPlay-compatible receiver that the app can discover

**Mac:**
- Enable AirPlay (System Preferences > General > AirDrop & Handoff)
- The app will discover your Mac as an AirPlay device

### Discoverable Service Types
The app searches for these mDNS service types:
- `_airplay._tcp.` - AirPlay devices
- `_googlecast._tcp.` - Chromecast devices
- `_http._tcp.` - HTTP servers
- `_ipp._tcp.` / `_printer._tcp.` - Printers
- `_scanner._tcp.` - Scanners
- `_homekit._tcp.` / `_hap._tcp.` - HomeKit devices
- `_matter._tcp.` - Matter smart home devices
- And more...

## Permissions Required

- `INTERNET` - For OAuth and IP info API calls
- `ACCESS_NETWORK_STATE` - To check network connectivity
- `ACCESS_WIFI_STATE` - For mDNS discovery
- `CHANGE_WIFI_MULTICAST_STATE` - For mDNS multicast

## Notes

- The app uses **no third-party HTTP libraries** for API calls as per requirements
- Native `HttpURLConnection` is used for all network requests
- Token caching uses `SharedPreferences` for simplicity
- For production, consider using `EncryptedSharedPreferences` for enhanced security

## License

This project is created for assessment purposes.
