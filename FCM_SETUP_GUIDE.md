# FCM-Only Notification System Setup

## 🚀 Complete Setup Guide

### **Step 1: Install Node.js Dependencies**
```bash
cd notification-server
npm install
```

### **Step 2: Start FCM Server**
```bash
npm start
```

### **Step 3: Verify Server is Running**
- Open browser: `http://localhost:8080/health`
- Should see: `{"status":"ok","service":"fcm-server"}`

### **Step 4: Build and Run Android App**
- FCM is already integrated in the app
- Login to test FCM token registration

## 🔧 How It Works

### **FCM Server (Your Laptop)**
- **Listens to Firebase Realtime Database** for changes
- **Sends FCM notifications** directly to devices
- **No Cloud Functions needed**
- **Runs completely free**

### **Android App**
- **Receives FCM notifications** even when app is closed
- **Auto-registers FCM token** on login
- **Handles all notification types** (assignments, announcements, feedback, reminders)

## 📱 Supported Notification Types

✅ **New Assignment** - When faculty creates assignment  
✅ **New Announcement** - When faculty posts announcement  
✅ **Assignment Feedback** - When submission is reviewed  
✅ **Deadline Reminders** - 24 hours and 2 hours before deadline  

## 🧪 Testing Notifications

### **Method 1: Create Real Content**
1. Login as faculty and create assignment
2. Student device should receive notification immediately

### **Method 2: Manual Test**
```bash
curl -X POST http://localhost:8080/test \
  -H "Content-Type: application/json" \
  -d '{
    "username": "student_username",
    "title": "Test Notification",
    "message": "This is a test from FCM server",
    "type": "test"
  }'
```

## 🔒 Security & Reliability

- **Firebase Admin SDK** handles authentication
- **Token validation** and automatic cleanup
- **Error handling** for invalid tokens
- **Local server only** (no external dependencies)

## 📊 Server Logs

The FCM server provides detailed logs:
```
✅ FCM sent to student123: projects/eduflow-soft-eng/messages/0:1234567890
📊 Batch result: 5 successful, 0 failed
❌ Error sending FCM to student456: messaging/registration-token-not-registered
🗑️ Removed invalid token for student456
```

## 🛠️ Troubleshooting

### **No Notifications Received**
1. Check server is running: `http://localhost:8080/health`
2. Verify FCM token is saved in Firebase (`fcm_tokens/{username}`)
3. Check Android notification permissions
4. Look at server logs for errors

### **FCM Token Issues**
- Tokens refresh automatically
- Old tokens are cleaned up automatically
- Check Firebase console for FCM quota (should be unlimited)

### **Server Connection Issues**
- Make sure port 8080 is not blocked
- Check Firebase credentials in `google-services.json`
- Verify Firebase project settings

## 💰 Cost Analysis

| Component | Cost | Notes |
|-----------|-------|---------|
| **Node.js Server** | $0 | Runs on your laptop |
| **Firebase Admin SDK** | $0 | Free tier sufficient |
| **FCM Service** | $0 | Unlimited push notifications |
| **Firebase Database** | $0 | Free tier: 1GB storage |
| **Total Monthly Cost** | **$0** | Completely free |

## 🔄 Maintenance

- **Daily**: Check server is running
- **Weekly**: Review server logs
- **Monthly**: Update Node.js dependencies
- **As Needed**: Update notification logic

## 🎯 Key Advantages

✅ **Works when app is closed** (FCM push notifications)  
✅ **Completely free** (no Firebase Functions upgrade)  
✅ **Reliable delivery** (Google's FCM infrastructure)  
✅ **Easy to maintain** (simple Node.js server)  
✅ **Real-time processing** (Firebase listeners)  
✅ **Automatic token management** (built-in cleanup)  

---

## 🎉 Setup Complete!

Your EduFlow app now has a **completely free, FCM-only notification system** that works even when the app is closed!

**Next Steps:**
1. Start the FCM server on your laptop
2. Test with real user accounts
3. Monitor server logs for any issues

**Remember**: Keep the server running during university hours for best notification delivery.
