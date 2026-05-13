# EduFlow Notification Server

Free local notification server for EduFlow app using WebSocket and Firebase Realtime Database.

## Setup

1. **Install Node.js** (if not already installed)
2. **Install dependencies**:
   ```bash
   cd notification-server
   npm install
   ```

3. **Start the server**:
   ```bash
   npm start
   ```

## How it Works

- **WebSocket Server**: Runs on port 8080
- **Firebase Integration**: Listens to your existing Firebase Realtime Database
- **Real-time Notifications**: Sends notifications when:
  - New assignments are created
  - New announcements are posted
  - Submissions are reviewed/graded
  - Assignment deadlines are approaching (24h & 2h reminders)

## Mobile App Connection

Update your mobile app to connect to:
```
ws://YOUR_LAPTOP_IP:8080
```

Find your laptop's IP address:
- **Windows**: Open Command Prompt and run `ipconfig`
- **Mac/Linux**: Open Terminal and run `ifconfig` or `ip addr`

## Features

✅ **Real-time notifications** when app is open
✅ **Offline notification storage** in Firebase
✅ **Deadline reminders** (24h & 2h before)
✅ **Multi-client support** (multiple devices per user)
✅ **Role-based notifications** (student/faculty/admin)
✅ **Health check endpoint** at `http://localhost:8080/health`

## Cost

**Completely FREE**:
- No Firebase Functions usage
- No FCM usage
- Runs on your laptop
- Uses existing Firebase Realtime Database

## Server Logs

The server provides detailed logs for:
- Client connections/disconnections
- Notification deliveries
- Firebase database events
- Error handling

## Security Notes

- Server runs on local network only
- Firebase credentials are required (from your app)
- WebSocket connections are authenticated via username/role
- No sensitive data is stored on the server
