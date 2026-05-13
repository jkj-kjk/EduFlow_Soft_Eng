const functions = require('firebase-functions');
const admin = require('firebase-admin');
admin.initializeApp();

const db = admin.database();

// Helper: send FCM multicast
async function sendFCM(tokens, title, body, type, data = {}) {
  if (!tokens || tokens.length === 0) return;

  const validTokens = tokens.filter(t => t && typeof t === 'string');
  if (validTokens.length === 0) return;

  const message = {
    notification: { title, body },
    data: { type, ...data },
    tokens: validTokens,
  };

  try {
    const response = await admin.messaging().sendEachForMulticast(message);
    console.log(`FCM sent: ${response.successCount} success, ${response.failureCount} failure`);

    if (response.failureCount > 0) {
      response.responses.forEach((resp, idx) => {
        if (!resp.success) {
          console.error('FCM error for token:', validTokens[idx], resp.error);
        }
      });
    }
  } catch (error) {
    console.error('Error sending FCM:', error);
  }
}

// Helper: get FCM tokens for students in a class who have NOT submitted a given assignment
async function getTokensForUnsubmittedStudents(classId, assignmentId) {
  const classSnap = await db.ref(`classes/${classId}`).once('value');
  const cls = classSnap.val();
  if (!cls || !cls.studentIds) return [];

  // Find submitted students
  const submissionsSnap = await db.ref('submissions_v2')
    .orderByChild('assignmentId')
    .equalTo(assignmentId)
    .once('value');
  const submittedIds = new Set();
  submissionsSnap.forEach(child => {
    const sub = child.val();
    if (sub && sub.studentId) submittedIds.add(sub.studentId);
  });

  const tokens = [];
  for (const studentId of cls.studentIds) {
    if (submittedIds.has(studentId)) continue;
    const tokenSnap = await db.ref(`fcm_tokens/${studentId}`).once('value');
    const token = tokenSnap.val();
    if (token) tokens.push(token);
  }
  return tokens;
}

// Helper: get FCM tokens for all students in a class
async function getTokensForClass(classId) {
  const classSnap = await db.ref(`classes/${classId}`).once('value');
  const cls = classSnap.val();
  if (!cls || !cls.studentIds) return [];

  const tokens = [];
  for (const studentId of cls.studentIds) {
    const tokenSnap = await db.ref(`fcm_tokens/${studentId}`).once('value');
    const token = tokenSnap.val();
    if (token) tokens.push(token);
  }
  return tokens;
}

// 1. New Assignment Posted
exports.onAssignmentCreated = functions.database.ref('/assignments_v2/{assignmentId}')
  .onCreate(async (snapshot, context) => {
    const assignment = snapshot.val();
    if (!assignment) return;

    const tokens = await getTokensForClass(assignment.classId);
    await sendFCM(
      tokens,
      'New Assignment',
      `New assignment: ${assignment.title}`,
      'assignment',
      { assignmentId: context.params.assignmentId, classId: assignment.classId }
    );

    // Set up deadline reminder tracking
    const deadline = (assignment.dueDate || 0) + (assignment.dueTime || 0);
    if (deadline > 0) {
      await db.ref(`assignment_reminders/${context.params.assignmentId}`).set({
        deadline,
        classId: assignment.classId,
        createdAt: admin.database.ServerValue.TIMESTAMP
      });
    }
  });

// 2. Announcement Posted
exports.onAnnouncementCreated = functions.database.ref('/announcements/{announcementId}')
  .onCreate(async (snapshot, context) => {
    const announcement = snapshot.val();
    if (!announcement) return;

    const tokens = await getTokensForClass(announcement.classId);
    await sendFCM(
      tokens,
      'New Announcement',
      announcement.title,
      'announcement',
      { announcementId: context.params.announcementId, classId: announcement.classId }
    );
  });

// 3. Assignment Reviewed / Feedback Added
exports.onSubmissionUpdated = functions.database.ref('/submissions_v2/{submissionId}')
  .onUpdate(async (change, context) => {
    const before = change.before.val();
    const after = change.after.val();
    if (!after) return;

    const prevStatus = before ? before.submissionStatus : null;
    const newStatus = after.submissionStatus;

    if (prevStatus === newStatus) return;
    if (newStatus !== 'Reviewed' && newStatus !== 'Resubmission Requested') return;

    const tokenSnap = await db.ref(`fcm_tokens/${after.studentId}`).once('value');
    const token = tokenSnap.val();
    if (!token) return;

    const assignSnap = await db.ref(`assignments_v2/${after.assignmentId}`).once('value');
    const assignment = assignSnap.val();
    const assignmentTitle = assignment ? assignment.title : 'Your assignment';

    const title = 'Assignment Reviewed';
    const body = `${assignmentTitle} has been reviewed. Marks: ${after.marks >= 0 ? after.marks : 'Not graded'}`;

    await sendFCM(
      [token],
      title,
      body,
      'feedback',
      { assignmentId: after.assignmentId, submissionId: context.params.submissionId }
    );
  });

// 4. Deadline Reminders (24h and 2h before)
exports.sendDeadlineReminders = functions.pubsub.schedule('every 15 minutes')
  .onRun(async (context) => {
    const now = Date.now();

    const remindersSnap = await db.ref('assignment_reminders').once('value');
    const reminders = remindersSnap.val();
    if (!reminders) return;

    for (const [assignmentId, reminder] of Object.entries(reminders)) {
      const deadline = reminder.deadline;
      const classId = reminder.classId;
      if (!deadline || !classId) continue;

      // Skip if deadline has passed
      if (now >= deadline) continue;

      // Get tokens only for students who haven't submitted yet
      const tokens = await getTokensForUnsubmittedStudents(classId, assignmentId);
      if (tokens.length === 0) continue;

      const assignSnap = await db.ref(`assignments_v2/${assignmentId}`).once('value');
      const assign = assignSnap.val();
      if (!assign) continue;

      // 24h reminder
      const reminder24hAt = deadline - (24 * 60 * 60 * 1000);
      const reminder24hSent = reminder.reminder24hSent || false;
      if (!reminder24hSent && now >= reminder24hAt) {
        await sendFCM(
          tokens,
          'Deadline Reminder',
          `${assign.title} is due in 24 hours`,
          'deadline_reminder',
          { assignmentId, classId }
        );
        await db.ref(`assignment_reminders/${assignmentId}/reminder24hSent`).set(true);
      }

      // 2h reminder
      const reminder2hAt = deadline - (2 * 60 * 60 * 1000);
      const reminder2hSent = reminder.reminder2hSent || false;
      if (!reminder2hSent && now >= reminder2hAt) {
        await sendFCM(
          tokens,
          'Deadline Reminder',
          `${assign.title} is due in 2 hours`,
          'deadline_reminder',
          { assignmentId, classId }
        );
        await db.ref(`assignment_reminders/${assignmentId}/reminder2hSent`).set(true);
      }
    }
  });
