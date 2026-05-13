const http = require('http');
const https = require('https');
const firebase = require('firebase-admin');

// Initialize Firebase with database URL only (no credentials needed for database access)
const googleServices = require('../app/google-services.json');

firebase.initializeApp({
  databaseURL: googleServices.project_info.firebase_url
});

const db = firebase.database();
const PORT = 3000;

// Get API key for FCM
const API_KEY = googleServices.client[0].api_key[0].current_key;
const PROJECT_ID = googleServices.project_info.project_id;

console.log(`🚀 FCM Notification Server starting on port ${PORT}`);
console.log(`📱 Using direct FCM API with API key`);
console.log(`🔑 Project ID: ${PROJECT_ID}`);

// Helper: send FCM notification using direct HTTP API
async function sendFCMToUser(username, title, body, type, data = {}) {
  try {
    // Get FCM token for user from database
    const tokenSnapshot = await db.ref(`fcm_tokens/${username}`).once('value');
    const token = tokenSnapshot.val();
    
    if (!token) {
      console.log(`❌ No FCM token found for user: ${username}`);
      return { success: false, error: 'No token found' };
    }

    const fcmMessage = {
      message: {
        token: token,
        notification: {
          title: title,
          body: body,
          sound: 'default'
        },
        data: {
          type: type,
          ...data
        },
        android: {
          priority: 'high',
          notification: {
            sound: 'default',
            click_action: 'FLUTTER_NOTIFICATION_CLICK'
          }
        }
      }
    };

    // Send to FCM API directly
    const response = await sendFCMRequest(fcmMessage);
    console.log(`✅ FCM sent to ${username}:`, response);
    return { success: true, response };
    
  } catch (error) {
    console.error(`❌ Error sending FCM to ${username}:`, error);
    return { success: false, error: error.message };
  }
}

// Helper: send HTTP request to FCM API
function sendFCMRequest(message) {
  return new Promise((resolve, reject) => {
    const postData = JSON.stringify(message);
    
    const options = {
      hostname: 'fcm.googleapis.com',
      port: 443,
      path: `/v1/projects/${PROJECT_ID}/messages:send`,
      method: 'POST',
      headers: {
        'Authorization': `Bearer ${API_KEY}`,
        'Content-Type': 'application/json',
        'Content-Length': Buffer.byteLength(postData)
      }
    };

    const req = https.request(options, (res) => {
      let data = '';
      
      res.on('data', (chunk) => {
        data += chunk;
      });
      
      res.on('end', () => {
        try {
          const response = JSON.parse(data);
          resolve(response);
        } catch (e) {
          resolve({ error: 'Invalid response', data });
        }
      });
    });

    req.on('error', (e) => {
      reject(e);
    });

    req.write(postData);
    req.end();
  });
}

// Helper: send FCM notification to multiple users
async function sendFCMToMultipleUsers(usernames, title, body, type, data = {}) {
  const promises = usernames.map(username => 
    sendFCMToUser(username, title, body, type, data)
  );
  
  const results = await Promise.allSettled(promises);
  const successful = results.filter(r => r.value?.success).length;
  const failed = results.length - successful;
  
  console.log(`📊 Batch result: ${successful} successful, ${failed} failed`);
  return { successful, failed, total: results.length };
}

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
      service: 'fcm-server-simple',
      timestamp: new Date().toISOString()
    }));
    return;
  }
  
  // Manual test endpoint
  if (req.url === '/test' && req.method === 'POST') {
    let body = '';
    req.on('data', chunk => body += chunk);
    req.on('end', async () => {
      try {
        const { username, title, message, type } = JSON.parse(body);
        const result = await sendFCMToUser(username, title, message, type);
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

// Firebase Realtime Database listeners for real-time notifications

// Listen for new assignments
db.ref('assignments_v2').on('child_added', async (snapshot) => {
  const assignment = snapshot.val();
  if (!assignment) return;
  
  try {
    // Get class students
    const classSnapshot = await db.ref(`classes/${assignment.classId}`).once('value');
    const classData = classSnapshot.val();
    
    if (classData && classData.studentIds) {
      const title = 'New Assignment';
      const body = `New assignment: ${assignment.title}`;
      const data = {
        assignmentId: snapshot.key,
        classId: assignment.classId,
        type: 'assignment'
      };
      
      // Send FCM to all students in class
      await sendFCMToMultipleUsers(classData.studentIds, title, body, 'assignment', data);
    }
  } catch (error) {
    console.error('❌ Error handling new assignment:', error);
  }
});

// Listen for new announcements
db.ref('announcements').on('child_added', async (snapshot) => {
  const announcement = snapshot.val();
  if (!announcement) return;
  
  try {
    // Get class students
    const classSnapshot = await db.ref(`classes/${announcement.classId}`).once('value');
    const classData = classSnapshot.val();
    
    if (classData && classData.studentIds) {
      const title = 'New Announcement';
      const body = announcement.title;
      const data = {
        announcementId: snapshot.key,
        classId: announcement.classId,
        type: 'announcement'
      };
      
      // Send FCM to all students in class
      await sendFCMToMultipleUsers(classData.studentIds, title, body, 'announcement', data);
    }
  } catch (error) {
    console.error('❌ Error handling new announcement:', error);
  }
});

// Listen for submission updates (feedback)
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
      
      // Send FCM to student who submitted
      await sendFCMToUser(submission.studentId, title, body, 'feedback', data);
    }
  } catch (error) {
    console.error('❌ Error handling submission update:', error);
  }
});

// Deadline reminder checker (runs every 5 minutes)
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
            // Get class students who haven't submitted
            const classSnapshot = await db.ref(`classes/${assignment.classId}`).once('value');
            const classData = classSnapshot.val();
            
            if (classData && classData.studentIds) {
              // Get submitted students
              const submissionsSnapshot = await db.ref('submissions_v2')
                .orderByChild('assignmentId')
                .equalTo(assignmentId)
                .once('value');
              
              const submittedIds = new Set();
              submissionsSnapshot.forEach(child => {
                const sub = child.val();
                if (sub && sub.studentId) submittedIds.add(sub.studentId);
              });
              
              const title = 'Deadline Reminder';
              const body = `${assignment.title} is due in ${reminderType}`;
              const data = {
                assignmentId: assignmentId,
                classId: assignment.classId,
                type: 'deadline_reminder'
              };
              
              // Send FCM to students who haven't submitted
              const unsubmittedStudents = classData.studentIds.filter(studentId => !submittedIds.has(studentId));
              if (unsubmittedStudents.length > 0) {
                await sendFCMToMultipleUsers(unsubmittedStudents, title, body, 'deadline_reminder', data);
              }
            }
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

// Start server
server.listen(PORT, '0.0.0.0', () => {
  console.log(`✅ FCM Notification server running on port ${PORT}`);
  console.log(`📡 Health check: http://localhost:${PORT}/health`);
  console.log(`🧪 Manual test: POST http://localhost:${PORT}/test`);
  console.log(`🔥 Using direct FCM API (no Firebase Admin SDK)`);
  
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
});

// Graceful shutdown
process.on('SIGINT', () => {
  console.log('\n🛑 Shutting down FCM notification server...');
  server.close(() => {
    console.log('✅ Server closed');
    process.exit(0);
  });
});
