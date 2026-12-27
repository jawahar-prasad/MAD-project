const { onSchedule } = require("firebase-functions/v2/scheduler");
const { onDocumentWritten, onDocumentDeleted } = require("firebase-functions/v2/firestore");
const { logger } = require("firebase-functions");
const admin = require("firebase-admin");
const nodemailer = require("nodemailer");

if (admin.apps.length === 0) {
  admin.initializeApp();
}

const db = admin.firestore();
let rtdbUnavailableLogged = false;

/**
 * Escapes untrusted reminder fields before interpolating them into HTML email content.
 */
function escapeHtml(value) {
  if (value === null || value === undefined) {
    return "";
  }
  return String(value)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

/**
 * Formats an epoch millisecond due date for readable reminder emails in UTC.
 */
function formatDueDate(dueDate) {
  const numericDue = Number(dueDate);
  if (!Number.isFinite(numericDue) || numericDue <= 0) {
    return "Upcoming deadline";
  }
  return (
    new Date(numericDue).toLocaleString("en-US", {
      dateStyle: "medium",
      timeStyle: "short",
      timeZone: "UTC",
    }) + " UTC"
  );
}

/**
 * Resolves student email and name from the reminder document, falling back to `users/{studentId}`.
 */
async function resolveRecipient(data) {
  let studentEmail =
    typeof data.studentEmail === "string" ? data.studentEmail.trim() : "";
  let studentName =
    typeof data.studentName === "string" ? data.studentName.trim() : "";

  if ((!studentEmail || !studentName) && data.studentId) {
    const userDoc = await db
      .collection("users")
      .doc(String(data.studentId))
      .get();
    if (userDoc.exists) {
      const userData = userDoc.data() || {};
      if (!studentEmail && typeof userData.email === "string") {
        studentEmail = userData.email.trim();
      }
      if (!studentName && typeof userData.fullName === "string") {
        studentName = userData.fullName.trim();
      }
    }
  }

  return { studentEmail, studentName };
}

/**
 * Builds the subject, plain-text, and HTML bodies for a due assignment reminder email.
 */
function buildReminderEmail({ studentName, assignmentTitle, classroomName, dueDateText }) {
  const safeStudentName = escapeHtml(studentName);
  const safeTitle = escapeHtml(assignmentTitle);
  const safeClassroom = escapeHtml(classroomName);
  const safeDueDate = escapeHtml(dueDateText);

  const subject = `Assignment Reminder: ${assignmentTitle} (${classroomName})`;
  const text = [
    `Hi ${studentName},`,
    "",
    `This is your scheduled ClassConnect reminder for "${assignmentTitle}" in ${classroomName}.`,
    `Due Date: ${dueDateText}`,
    "",
    "Open ClassConnect to review the assignment details and submit your work on time.",
  ].join("\n");

  const html = [
    `<div style="font-family: Arial, sans-serif; color: #1f2937; line-height: 1.5;">`,
    `  <p>Hi ${safeStudentName},</p>`,
    `  <p>This is your scheduled ClassConnect reminder for <strong>${safeTitle}</strong> in <strong>${safeClassroom}</strong>.</p>`,
    `  <p><strong>Due Date:</strong> ${safeDueDate}</p>`,
    `  <p>Open ClassConnect to review the assignment details and submit your work on time.</p>`,
    `</div>`,
  ].join("\n");

  return { subject, text, html };
}

exports.sendDueAssignmentReminders = onSchedule("every 1 minutes", async () => {
  const smtpHost = process.env.SMTP_HOST;
  const smtpPort = Number(process.env.SMTP_PORT || 587);
  const smtpSecure =
    String(process.env.SMTP_SECURE || "false").toLowerCase() === "true";
  const smtpUser = process.env.SMTP_USER;
  const smtpPass = process.env.SMTP_PASS;
  const smtpFrom = process.env.SMTP_FROM || `ClassConnect Reminders <${smtpUser}>`;

  if (!smtpHost || !smtpUser || !smtpPass) {
    logger.error(
      "Missing required SMTP configuration (SMTP_HOST, SMTP_USER, SMTP_PASS). Skipping reminder run."
    );
    return;
  }

  const now = Date.now();
  const snapshot = await db
    .collection("reminders")
    .where("status", "==", "pending")
    .where("reminderTime", "<=", now)
    .orderBy("reminderTime", "asc")
    .limit(100)
    .get();

  if (snapshot.empty) {
    return;
  }

  const transporter = nodemailer.createTransport({
    host: smtpHost,
    port: Number.isFinite(smtpPort) ? smtpPort : 587,
    secure: smtpSecure,
    auth: {
      user: smtpUser,
      pass: smtpPass,
    },
  });

  for (const doc of snapshot.docs) {
    try {
      const data = doc.data() || {};
      const { studentEmail, studentName } = await resolveRecipient(data);

      if (!studentEmail) {
        logger.warn("Cancelling reminder because no recipient email could be resolved.", {
          reminderId: doc.id,
          studentId: data.studentId || null,
        });
        await doc.ref.update({ status: "cancelled" });
        continue;
      }

      const displayStudentName = studentName || "Student";
      const assignmentTitle =
        typeof data.assignmentTitle === "string" && data.assignmentTitle.trim()
          ? data.assignmentTitle.trim()
          : "Assignment";
      const classroomName =
        typeof data.classroomName === "string" && data.classroomName.trim()
          ? data.classroomName.trim()
          : "ClassConnect";
      const dueDateText = formatDueDate(data.dueDate);

      const emailPayload = buildReminderEmail({
        studentName: displayStudentName,
        assignmentTitle,
        classroomName,
        dueDateText,
      });

      await transporter.sendMail({
        from: smtpFrom,
        to: studentEmail,
        subject: emailPayload.subject,
        text: emailPayload.text,
        html: emailPayload.html,
      });

      // Store numeric epoch ms to match Reminder.java `long sentAt` (avoid Firestore Timestamp objects).
      await doc.ref.update({
        status: "sent",
        sentAt: Date.now(),
      });

      logger.info("Sent assignment reminder email.", {
        reminderId: doc.id,
        studentId: data.studentId || null,
      });
    } catch (error) {
      logger.error("Failed to process due assignment reminder.", {
        reminderId: doc.id,
        error: error && error.message ? error.message : String(error),
      });
    }
  }
});

// ======================== Teacher Presence Profiles & ACL Sync ========================

const FIRESTORE_IN_QUERY_LIMIT = 30;

/**
 * Returns the Admin Realtime Database instance when configured, or null if RTDB
 * has not been provisioned yet so Firestore projections still succeed.
 */
function tryGetRtdb() {
  const dbUrl =
    (admin.app().options && admin.app().options.databaseURL) ||
    process.env.FIREBASE_DATABASE_URL;
  if (!dbUrl) {
    if (!rtdbUnavailableLogged) {
      rtdbUnavailableLogged = true;
      logger.warn(
        "Realtime Database URL not configured; skipping RTDB mirror writes while keeping Firestore ACL projections active."
      );
    }
    return null;
  }
  try {
    return admin.database();
  } catch (error) {
    logger.warn("Unable to initialize Realtime Database client.", {
      error: error && error.message ? error.message : String(error),
    });
    return null;
  }
}

function chunkArray(items, size) {
  const chunks = [];
  for (let i = 0; i < items.length; i += size) {
    chunks.push(items.slice(i, i + size));
  }
  return chunks;
}

function isTeacherRole(data) {
  return Boolean(
    data &&
      typeof data.role === "string" &&
      data.role.trim().toLowerCase() === "teacher"
  );
}

async function hasActiveEnrollmentWithTeacher(
  studentId,
  teacherId,
  excludedClassroomId = null
) {
  const classroomsSnap = await db
    .collection("classrooms")
    .where("teacherId", "==", teacherId)
    .get();

  const classroomIds = [];
  for (const doc of classroomsSnap.docs) {
    if (excludedClassroomId && doc.id === excludedClassroomId) {
      continue;
    }
    classroomIds.push(doc.id);
  }

  if (classroomIds.length === 0) {
    return false;
  }

  for (const chunk of chunkArray(classroomIds, FIRESTORE_IN_QUERY_LIMIT)) {
    const activeSnap = await db
      .collection("classroom_members")
      .where("studentId", "==", studentId)
      .where("classroomId", "in", chunk)
      .where("status", "==", "active")
      .limit(1)
      .get();

    if (!activeSnap.empty) {
      return true;
    }
  }

  return false;
}

async function syncPairAcl(
  teacherId,
  studentId,
  shouldCheckRemaining,
  excludedClassroomId = null
) {
  const safeTeacherId = typeof teacherId === "string" ? teacherId.trim() : "";
  const safeStudentId = typeof studentId === "string" ? studentId.trim() : "";
  if (!safeTeacherId || !safeStudentId) {
    return;
  }

  const shouldGrant = shouldCheckRemaining
    ? await hasActiveEnrollmentWithTeacher(
        safeStudentId,
        safeTeacherId,
        excludedClassroomId
      )
    : true;

  const aclRef = db
    .collection("teacher_profiles")
    .doc(safeTeacherId)
    .collection("authorized_students")
    .doc(safeStudentId);
  const rtdb = tryGetRtdb();

  if (shouldGrant) {
    await aclRef.set({
      studentId: safeStudentId,
      teacherId: safeTeacherId,
      updatedAt: Date.now(),
    });
    if (rtdb) {
      await rtdb.ref(`teacher_students/${safeTeacherId}/${safeStudentId}`).set(true);
    }
  } else {
    await aclRef.delete();
    if (rtdb) {
      await rtdb.ref(`teacher_students/${safeTeacherId}/${safeStudentId}`).remove();
    }
  }
}

exports.syncTeacherProfileAndRole = onDocumentWritten(
  "users/{userId}",
  async (event) => {
    const userId = event.params.userId;
    const beforeData =
      event.data && event.data.before && event.data.before.exists
        ? event.data.before.data()
        : null;
    const afterData =
      event.data && event.data.after && event.data.after.exists
        ? event.data.after.data()
        : null;

    const wasTeacher = isTeacherRole(beforeData);
    const isTeacher = isTeacherRole(afterData);
    const profileRef = db.collection("teacher_profiles").doc(userId);
    const rtdb = tryGetRtdb();

    if (isTeacher) {
      const fullName =
        typeof afterData.fullName === "string" ? afterData.fullName.trim() : "";
      const profilePicUrl =
        typeof afterData.profilePicUrl === "string" &&
        afterData.profilePicUrl.trim()
          ? afterData.profilePicUrl.trim()
          : typeof afterData.profileImageUrl === "string"
            ? afterData.profileImageUrl.trim()
            : "";

      // Strictly non-PII projection: never copy email or private user fields.
      await profileRef.set({
        teacherId: userId,
        fullName,
        profilePicUrl,
        updatedAt: Date.now(),
      });
      if (rtdb) {
        await rtdb.ref(`teacher_roles/${userId}`).set(true);
      }
    } else if (wasTeacher) {
      await profileRef.delete();
      if (rtdb) {
        await rtdb.ref(`teacher_roles/${userId}`).remove();
        await rtdb.ref(`presence/${userId}`).set({
          online: false,
          lastSeen: admin.database.ServerValue.TIMESTAMP,
        });
      }
    }
  }
);

exports.syncTeacherStudentAcl = onDocumentWritten(
  "classroom_members/{membershipId}",
  async (event) => {
    const beforeData =
      event.data && event.data.before && event.data.before.exists
        ? event.data.before.data()
        : null;
    const afterData =
      event.data && event.data.after && event.data.after.exists
        ? event.data.after.data()
        : null;

    const teacherIdCache = new Map();
    const resolveTeacherId = async (classroomId) => {
      if (typeof classroomId !== "string" || !classroomId.trim()) {
        return null;
      }
      const normalizedClassroomId = classroomId.trim();
      if (teacherIdCache.has(normalizedClassroomId)) {
        return teacherIdCache.get(normalizedClassroomId);
      }
      const classroomSnap = await db
        .collection("classrooms")
        .doc(normalizedClassroomId)
        .get();
      const classroomData = classroomSnap.exists ? classroomSnap.data() : null;
      const teacherId =
        classroomData &&
        typeof classroomData.teacherId === "string" &&
        classroomData.teacherId.trim()
          ? classroomData.teacherId.trim()
          : null;
      teacherIdCache.set(normalizedClassroomId, teacherId);
      return teacherId;
    };

    const afterIsActive = Boolean(
      afterData &&
        typeof afterData.status === "string" &&
        afterData.status.trim().toLowerCase() === "active"
    );
    const afterTeacherId = afterData
      ? await resolveTeacherId(afterData.classroomId)
      : null;
    const afterStudentId =
      afterData && typeof afterData.studentId === "string"
        ? afterData.studentId.trim()
        : "";

    let grantedKey = null;
    if (afterData && afterIsActive && afterTeacherId && afterStudentId) {
      await syncPairAcl(afterTeacherId, afterStudentId, false);
      grantedKey = `${afterTeacherId}::${afterStudentId}`;
    }

    const pairsToCheck = new Map();
    const addPairToCheck = (teacherId, studentId) => {
      if (!teacherId || !studentId) {
        return;
      }
      const key = `${teacherId}::${studentId}`;
      if (key === grantedKey) {
        return;
      }
      pairsToCheck.set(key, { teacherId, studentId });
    };

    if (beforeData) {
      const beforeTeacherId = await resolveTeacherId(beforeData.classroomId);
      const beforeStudentId =
        typeof beforeData.studentId === "string"
          ? beforeData.studentId.trim()
          : "";
      addPairToCheck(beforeTeacherId, beforeStudentId);
    }

    if (afterData && !afterIsActive) {
      addPairToCheck(afterTeacherId, afterStudentId);
    }

    for (const pair of pairsToCheck.values()) {
      await syncPairAcl(pair.teacherId, pair.studentId, true);
    }
  }
);

exports.cleanupClassroomAcl = onDocumentDeleted(
  "classrooms/{classroomId}",
  async (event) => {
    const classroomId = event.params.classroomId;
    // v2 onDocumentDeleted passes a QueryDocumentSnapshot directly (no .exists check).
    const beforeData = event.data ? event.data.data() : null;
    if (
      !beforeData ||
      typeof beforeData.teacherId !== "string" ||
      !beforeData.teacherId.trim()
    ) {
      return;
    }

    const teacherId = beforeData.teacherId.trim();
    const studentIdSet = new Set();

    const membersSnap = await db
      .collection("classroom_members")
      .where("classroomId", "==", classroomId)
      .get();
    for (const doc of membersSnap.docs) {
      const memberData = doc.data() || {};
      if (typeof memberData.studentId === "string" && memberData.studentId.trim()) {
        studentIdSet.add(memberData.studentId.trim());
      }
    }

    if (Array.isArray(beforeData.studentIds)) {
      for (const sid of beforeData.studentIds) {
        if (typeof sid === "string" && sid.trim()) {
          studentIdSet.add(sid.trim());
        }
      }
    }

    const studentIds = Array.from(studentIdSet);
    const results = await Promise.allSettled(
      studentIds.map((studentId) =>
        syncPairAcl(teacherId, studentId, true, classroomId)
      )
    );

    results.forEach((result, index) => {
      if (result.status === "rejected") {
        logger.error("Failed to reconcile classroom ACL on delete.", {
          classroomId,
          teacherId,
          studentId: studentIds[index],
          error:
            result.reason && result.reason.message
              ? result.reason.message
              : String(result.reason),
        });
      }
    });
  }
);
