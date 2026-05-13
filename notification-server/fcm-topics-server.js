const http = require('http');
const https = require('https');
const admin = require("firebase-admin");

// Initialize Firebase with service account credentials
const serviceAccount = require('./service-account.json');

admin.initializeApp({
  credential: admin.credential.cert(serviceAccount),
  databaseURL: "https://eduflow-b830a-default-rtdb.asia-southeast1.firebasedatabase.app"
});

const db = admin.database();
const PORT = 3000;

// Get project ID from service account
const PROJECT_ID = serviceAccount.project_id;

console.log(`🚀 FCM Topics Notification Server starting on port ${PORT}`);
console.log(`📱 Using FCM Topics for scalable notifications`);
console.log(`🔑 Project ID: ${PROJECT_ID}`);

// Helper: send FCM notification to topic
async function sendToTopic(topic, title, body, data = {}) {
  try {
    const fcmMessage = {
      topic: topic,
      notification: {
        title: title,
        body: body
      },
      data: {
        type: data.type || 'general',
        ...data
      },
      android: {
        priority: 'high',
        notification: {
          click_action: 'FLUTTER_NOTIFICATION_CLICK'
        }
      }
    };

    // Send to FCM API directly
    const response = await sendFCMRequest(fcmMessage);
    console.log(`✅ FCM sent to topic "${topic}":`, response);
    return { success: true, response };
    
  } catch (error) {
    console.error(`❌ Error sending FCM to topic "${topic}":`, error);
    return { success: false, error: error.message };
  }
}

// Helper: send FCM message using Firebase Admin SDK
async function sendFCMRequest(message) {
  try {
    const response = await admin.messaging().send(message);
    return response;
  } catch (error) {
    throw error;
  }
}

// Firebase Realtime Database listeners for real-time notifications

// Listen for new assignments - send to students topic
db.ref('assignments_v2').on('child_added', async (snapshot) => {
  const assignment = snapshot.val();
  if (!assignment) return;
  
  try {
    const title = 'New Assignment';
    const body = `New assignment: ${assignment.title}`;
    const data = {
      assignmentId: snapshot.key,
      classId: assignment.classId,
      type: 'assignment'
    };
    
    // Send to all students
    await sendToTopic('students', title, body, data);
    
    // Also send to faculty for awareness
    await sendToTopic('faculty', `New Assignment Posted`, `${assignment.title} assigned to students`, {
      ...data,
      type: 'faculty_announcement'
    });
    
  } catch (error) {
    console.error('❌ Error handling new assignment:', error);
  }
});

// Listen for new announcements - send to all users
db.ref('announcements').on('child_added', async (snapshot) => {
  const announcement = snapshot.val();
  if (!announcement) return;
  
  try {
    const title = 'New Announcement';
    const body = announcement.title;
    const data = {
      announcementId: snapshot.key,
      classId: announcement.classId,
      type: 'announcement'
    };
    
    // Send to all users
    await sendToTopic('all_users', title, body, data);
    
  } catch (error) {
    console.error('❌ Error handling new announcement:', error);
  }
});

// Listen for submission updates - send to specific student
db.ref('submissions_v2').on('child_changed', async (snapshot) => {
  const submission = snapshot.val();
  if (!submission) return;
  
  try {
    if (submission.submissionStatus === 'Reviewed' || submission.submissionStatus === 'Resubmission Requested') {
      // Get assignment details
      const assignmentSnapshot = await db.ref(`assignments_v2/${submission.assignmentId}`).once('value');
      const assignment = assignmentSnapshot.val();
      
      const title = 'Assignment Reviewed';
      const body = `${assignment ? assignment.title : 'Your assignment'} has been reviewed. Marks: ${submission.marks >= 0 ? submission.marks : 'Not graded'}`;
      const data = {
        assignmentId: submission.assignmentId,
        submissionId: snapshot.key,
        type: 'feedback'
      };
      
      // Send to specific student (create custom topic)
      const studentTopic = `student_${submission.studentId}`;
      await sendToTopic(studentTopic, title, body, data);
    }
  } catch (error) {
    console.error('❌ Error handling submission update:', error);
  }
});

// Deadline reminder checker - send to students
setInterval(async () => {
  try {
    const now = Date.now();
    const assignmentsSnapshot = await db.ref('assignments_v2').once('value');
    const assignments = assignmentsSnapshot.val();
    
    if (!assignments) return;
    
    for (const [assignmentId, assignment] of Object.entries(assignments)) {
      const deadline = (assignment.dueDate || 0) + (assignment.dueTime || 0);
      
      if (deadline > now) {
        const timeUntilDeadline = deadline - now;
        
        // Check if we should send a reminder (24h or 2h before)
        const shouldSend24h = timeUntilDeadline <= (24 * 60 * 60 * 1000) && timeUntilDeadline > ((24 * 60 * 60 * 1000) - (5 * 60 * 1000));
        const shouldSend2h = timeUntilDeadline <= (2 * 60 * 60 * 1000) && timeUntilDeadline > ((2 * 60 * 60 * 1000) - (5 * 60 * 1000));
        
        if (shouldSend24h || shouldSend2h) {
          const reminderType = shouldSend24h ? '24 hours' : '2 hours';
          
          try {
            const title = 'Deadline Reminder';
            const body = `${assignment.title} is due in ${reminderType}`;
            const data = {
              assignmentId: assignmentId,
              classId: assignment.classId,
              type: 'deadline_reminder'
            };
            
            // Send to all students
            await sendToTopic('students', title, body, data);
            
          } catch (error) {
            console.error('❌ Error sending deadline reminder:', error);
          }
        }
      }
    }
  } catch (error) {
    console.error('❌ Error in deadline reminder checker:', error);
  }
}, 5 * 60 * 1000); // Run every 5 minutes

// Create HTTP server for health checks and manual testing
const server = http.createServer((req, res) => {
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Access-Control-Allow-Methods', 'GET, POST, PUT, DELETE');
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type, Authorization');
  
  if (req.method === 'OPTIONS') {
    res.writeHead(200);
    res.end();
    return;
  }
  
  // Simple health check endpoint
  if (req.url === '/health') {
    res.writeHead(200, { 'Content-Type': 'application/json' });
    res.end(JSON.stringify({ 
      status: 'ok', 
      service: 'fcm-topics-server',
      timestamp: new Date().toISOString(),
      features: ['topics', 'scalable', 'no-token-management']
    }));
    return;
  }
  
  // Manual test endpoint
  if (req.url === '/test' && req.method === 'POST') {
    let body = '';
    req.on('data', chunk => body += chunk);
    req.on('end', async () => {
      try {
        const { topic, title, message, type } = JSON.parse(body);
        const result = await sendToTopic(topic, title, message, { type });
        res.writeHead(200, { 'Content-Type': 'application/json' });
        res.end(JSON.stringify(result));
      } catch (error) {
        res.writeHead(400, { 'Content-Type': 'application/json' });
        res.end(JSON.stringify({ error: error.message }));
      }
    });
    return;
  }
  
  res.writeHead(404);
  res.end('Not Found');
});

// Start server
server.listen(PORT, '0.0.0.0', () => {
  console.log(`✅ FCM Topics Notification server running on port ${PORT}`);
  console.log(`📡 Health check: http://localhost:${PORT}/health`);
  console.log(`🧪 Manual test: POST http://localhost:${PORT}/test`);
  console.log(`🔥 Using FCM Topics (scalable, no token management)`);
  
  // Get local IP address for mobile clients
  const { networkInterfaces } = require('os');
  const nets = networkInterfaces();
  const results = Object.create(null);
  
  for (const name of Object.keys(nets)) {
    for (const net of nets[name]) {
      if (net.family === 'IPv4' && !net.internal) {
        if (!results[name]) {
          results[name] = [];
        }
        results[name].push(net.address);
      }
    }
  }
  
  console.log(`📱 Server accessible on:`);
  Object.keys(results).forEach(name => {
    results[name].forEach(address => {
      console.log(`   http://${address}:${PORT}`);
    });
  });
  
  console.log(`\n🎯 Topics Available:`);
  console.log(`   • students - All student users`);
  console.log(`   • faculty - All faculty/admin users`);
  console.log(`   • all_users - Every user (general announcements)`);
  console.log(`   • student_{username} - Individual student (for feedback)`);
});

// Graceful shutdown
process.on('SIGINT', () => {
  console.log('\n🛑 Shutting down FCM Topics notification server...');
  server.close(() => {
    console.log('✅ Server closed');
    process.exit(0);
  });
});
