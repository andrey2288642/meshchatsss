# Mesh Messenger - Android P2P Encrypted Chat

## Overview

Mesh Messenger is a production-ready Android application that provides secure, end-to-end encrypted messaging with hybrid network capabilities. The app seamlessly switches between server-based communication (when internet is available) and mesh networking (when offline), ensuring continuous communication in any environment.

## Architecture

### Tech Stack Selection

**Server Backend: Firebase**
- **Firebase Authentication**: Email/password authentication with email verification
- **Firestore Database**: Real-time message synchronization
- **Firebase Cloud Messaging (FCM)**: Push notifications
- **Firebase Storage**: Encrypted file storage

*Rationale*: Firebase provides excellent real-time sync, built-in auth, automatic scaling, and reduces server maintenance overhead compared to custom WebSocket solutions.

**Mesh Network: Google Nearby Connections API**
- **Strategy**: P2P_CLUSTER for multi-hop mesh topology
- **Fallback**: Automatic fallback to Bluetooth when Wi-Fi Direct unavailable
- **Payloads**: Supports both text and file transfers with resume capability

*Rationale*: Nearby Connections abstracts the complexity of Wi-Fi Direct/Bluetooth management, handles permissions automatically, and provides reliable payload transfer with built-in encryption.

**Encryption: Signal Protocol (libsignal-android)**
- Double Ratchet algorithm for forward secrecy
- X3DH key agreement for initial key exchange
- AES-256-GCM for message encryption
- Curve25519 for key derivation

### Clean Architecture Layers

```
app/                    # Application module (DI, themes, navigation)
├── data/              # Data layer implementations
├── domain/            # Business logic (use cases, models, interfaces)
└── ui/                # Presentation layer (ViewModels, Composables)

core-network/          # Firebase network abstraction
core-mesh/             # Nearby Connections mesh implementation
core-crypto/           # Signal Protocol encryption wrapper
core-database/         # Room database with SQLCipher
feature-auth/          # Authentication feature module
feature-chat/          # Chat UI and logic module
server/                # Optional custom server implementation
```

## Features

### 1. Hybrid Network Model
- **Online Mode**: Messages routed through Firebase Firestore
- **Offline Mode**: Automatic switch to mesh via Wi-Fi Direct/Bluetooth
- **Seamless Transition**: No user intervention required
- **Network Indicator**: Clear UI showing current connection mode

### 2. End-to-End Encryption
- Signal Protocol implementation
- Keys generated and stored on-device only
- Forward secrecy with Double Ratchet
- File encryption before transmission

### 3. File Transfer
- Photo sharing with compression
- Progress tracking with resume capability
- Chunked transfer for reliability
- Integrity verification via SHA-256

### 4. Full Chat Experience
- Email-based registration with verification
- Contact search by email
- Direct and group chats
- Message synchronization across network modes
- CRDT-based conflict resolution
- Encrypted local storage (Room + SQLCipher)
- Full-text search
- FCM push notifications

## Project Structure

```
MeshMessenger/
├── build.gradle.kts           # Root build configuration
├── settings.gradle.kts        # Module settings
├── gradle.properties          # Gradle properties
├── app/                       # Main application module
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/mesh/messenger/
│       │   ├── MeshMessengerApp.kt
│       │   ├── MainActivity.kt
│       │   ├── di/            # Hilt dependency injection
│       │   ├── data/          # Repository implementations
│       │   ├── domain/        # Use cases and models
│       │   └── ui/            # Compose UI
│       └── res/               # Resources
├── core-network/              # Firebase abstraction
├── core-mesh/                 # Nearby Connections
├── core-crypto/               # Signal Protocol wrapper
├── core-database/             # Room + SQLCipher
├── feature-auth/              # Auth screens and logic
├── feature-chat/              # Chat screens and logic
└── server/                    # Optional Node.js server
```

## Setup Instructions

### Prerequisites

1. **Android Studio Hedgehog (2023.1.1) or newer**
2. **JDK 17**
3. **Firebase Project** with:
   - Authentication enabled (Email/Password)
   - Firestore Database created
   - FCM configured
   - `google-services.json` downloaded

### Firebase Configuration

1. Create a new Firebase project at [console.firebase.google.com](https://console.firebase.google.com)
2. Register your Android app with package name `com.mesh.messenger`
3. Download `google-services.json` and place it in `app/src/main/`
4. Enable Email/Password authentication in Firebase Console
5. Create Firestore database in production mode
6. Set up Firestore security rules (see below)

### Firestore Security Rules

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    // Users can read/write their own profile
    match /users/{userId} {
      allow read, write: if request.auth != null && request.auth.uid == userId;
    }
    
    // Users can read/write messages in their conversations
    match /conversations/{convId}/messages/{msgId} {
      allow read, write: if request.auth != null && 
        exists(/databases/$(database)/documents/conversations/$(convId)/participants/$(request.auth.uid));
    }
    
    // Public keys directory for E2EE
    match /public_keys/{userId} {
      allow read: if request.auth != null;
      allow write: if request.auth != null && request.auth.uid == userId;
    }
  }
}
```

### Build & Run

```bash
# Clone repository
cd MeshMessenger

# Sync Gradle dependencies
./gradlew sync

# Build debug APK
./gradlew assembleDebug

# Install on device
./gradlew installDebug

# Run tests
./gradlew test
./gradlew connectedAndroidTest
```

### Testing Mesh Functionality

1. Install app on two Android devices (API 26+)
2. Grant location and nearby device permissions
3. Log in with different accounts on each device
4. Add each other as contacts using email
5. Disable Wi-Fi/mobile data on both devices
6. Start chat - messages should route via mesh
7. Re-enable internet - messages sync to Firebase

## Mesh Protocol Details

### Discovery & Connection

1. **Advertising**: Each device advertises service ID "mesh-messenger-p2p"
2. **Discovery**: Passive scanning with exponential backoff (5s → 30s → 120s)
3. **Connection**: P2P_CLUSTER strategy allows multi-hop routing
4. **Authentication**: Mutual verification via exchanged public key fingerprints

### Message Routing

```
Sender → [Encrypt] → [Chunk if large] → Nearby Payload → Receiver → [Decrypt] → Display
                      ↓
              Local DB (encrypted)
                      ↓
              Sync Queue (if offline)
                      ↓
              Firebase (when online)
```

### Conflict Resolution

Using Last-Writer-Wins with vector clocks:
- Each message has a logical timestamp
- Conflicts resolved by comparing timestamps
- Tie-breaker: lexicographically larger device ID wins

## Energy Optimization

- **Adaptive Scanning**: Reduce scan frequency when battery < 20%
- **Background Limits**: Respect Android Doze mode restrictions
- **Connection Pooling**: Maintain single mesh connection per nearby peer
- **WiFi Throttling**: Use WiFi lock only during active transfers

## Known Limitations

1. **Video Files**: Limited to 10MB over mesh due to bandwidth constraints
2. **Range**: Wi-Fi Direct ~100m, Bluetooth ~10m (line of sight)
3. **Background Restrictions**: Android 12+ requires foreground service for mesh
4. **Multi-hop**: Limited to 3 hops max to prevent latency explosion

## Security Considerations

- All local data encrypted with SQLCipher (AES-256)
- Keys stored in Android Keystore (hardware-backed when available)
- Perfect Forward Secrecy via Double Ratchet
- Certificate pinning for Firebase connections
- No message content ever touches Firebase servers unencrypted

## License

MIT License - See LICENSE file for details

## Contributing

1. Fork the repository
2. Create feature branch (`git checkout -b feature/amazing-feature`)
3. Commit changes (`git commit -m 'Add amazing feature'`)
4. Push to branch (`git push origin feature/amazing-feature`)
5. Open Pull Request

## Support

For issues and questions, please open a GitHub issue.
