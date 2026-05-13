# EduFlow Free Notification System Setup

## 🚀 Complete Setup Guide

### **Step 1: Install Node.js on Your Laptop**
1. Download Node.js from https://nodejs.org/
2. Install with default settings
3. Verify installation: Open Command Prompt and run `node --version`

### **Step 2: Setup Notification Server**
1. Open Command Prompt
2. Navigate to notification server folder:
   ```bash
   cd "c:\JK\APP_CREATION\EduFlow_Soft_Eng\notification-server"
   ```
3. Install dependencies:
   ```bash
   npm install
   ```
4. Start the server:
   ```bash
   npm start
   ```

### **Step 3: Find Your Laptop's IP Address**
1. Open Command Prompt
2. Run: `ipconfig`
3. Look for "IPv4 Address" under your WiFi adapter (usually 192.168.x.x)
4. Note this IP address

### **Step 4: Configure Android App**
1. Build and run the EduFlow app
2. Login to the app
3. Go to Settings → Notification Settings (or access from navigation drawer)
4. Enter your laptop's IP address
5. Click "Test Connection" - you should see ✅ Connection successful
6. Click "Save Settings"

### **Step 5: Test Notifications**
1. Create a new assignment from faculty account
2. You should receive notification on student device
3. Create an announcement
4. You should receive notification immediately

## 🔧 How It Works

### **Real-time Notifications (Primary)**
- **WebSocket Connection**: App connects to your laptop's WebSocket server
- **Instant Delivery**: Notifications arrive immediately when events happen
- **Low Latency**: Direct connection between app and server

### **Fallback System (Backup)**
- **Firebase Polling**: App checks Firebase every 30 seconds when WebSocket disconnects
- **Offline Storage**: Notifications stored in Firebase for offline users
- **Automatic Recovery**: App reconnects to WebSocket when available

## 📱 Supported Notification Types

✅ **New Assignment** - When faculty creates assignment  
✅ **New Announcement** - When faculty posts announcement  
✅ **Assignment Feedback** - When submission is reviewed  
✅ **Deadline Reminders** - 24 hours and 2 hours before deadline  
✅ **Connection Status** - When WebSocket connects/disconnects  

## 🔒 Security Features

- **Local Network Only**: Server runs on your laptop, not exposed to internet
- **Authentication**: Each user authenticates with username and role
- **Role-based Access**: Users only receive notifications meant for them
- **No External Dependencies**: Everything runs locally

## 🛠️ Troubleshooting

### **Connection Issues**
- Make sure phone and laptop are on same WiFi network
- Check firewall settings on laptop (port 8080 must be open)
- Verify IP address is correct
- Restart both server and app

### **Notifications Not Working**
- Check server logs for errors
- Verify Firebase database rules allow read/write access
- Make sure notification permissions are enabled on phone
- Test with different notification types

### **Performance Tips**
- Keep server running for best performance
- Close other heavy applications on laptop
- Use strong WiFi connection
- Restart server daily if running 24/7

## 💡 Advanced Features

### **Multiple Devices**
- Same user can connect from multiple devices
- Each device receives notifications independently
- Sync across devices via Firebase

### **Server Monitoring**
- Health check endpoint: `http://localhost:8080/health`
- Real-time connection logs
- Error tracking and debugging

### **Customization**
- Adjust notification channels in Android settings
- Modify notification sounds and vibration
- Customize notification content in server code

## 📊 Cost Comparison

| Solution | Monthly Cost | Setup Complexity | Reliability |
|----------|-------------|------------------|-------------|
| **Firebase Functions + FCM** | $5-20 | Medium | High |
| **WebSocket + Local Server** | **$0** | Low | High |
| **Email Notifications** | $0 | Low | Medium |

## 🎯 Best Practices

1. **Always On**: Keep notification server running during university hours
2. **Backup Plan**: Polling system ensures notifications even if WebSocket fails
3. **Regular Updates**: Update server code when adding new features
4. **Monitoring**: Check server logs regularly for issues
5. **Testing**: Test notification system before important deadlines

## 🔄 Maintenance

- **Daily**: Check server is running
- **Weekly**: Review server logs for errors
- **Monthly**: Update Node.js dependencies
- **As Needed**: Update notification logic or add new features

---

**🎉 Congratulations! You now have a completely free, real-time notification system for EduFlow!**
