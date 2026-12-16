const { onSchedule } = require("firebase-functions/v2/scheduler");
const { logger } = require("firebase-functions");
const admin = require("firebase-admin");
const nodemailer = require("nodemailer");

if (admin.apps.length === 0) {
  admin.initializeApp();
}

const db = admin.firestore();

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
