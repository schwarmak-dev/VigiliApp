/**
 * Cloud Functions (2nd Gen) para notificaciones push reales via FCM.
 *
 * Usa la base nombrada de Vigilia:
 *   ai-studio-android-vigilia-ce36e0d7-8020-4de5-8821-45dab835ef33
 * y los tokens de dispositivo guardados bajo:
 *   users/{userId}/fcmTokens/{tokenId}
 *
 * Requiere plan Blaze en Firebase (cuota gratuita amplia) para desplegar:
 *   firebase deploy --only functions
 */

const { onDocumentCreated } = require("firebase-functions/v2/firestore");
const { getFirestore } = require("firebase-admin/firestore");
const admin = require("firebase-admin");

if (!admin.apps.length) {
  admin.initializeApp();
}

const DATABASE_ID =
  process.env.FIRESTORE_DATABASE_ID ||
  "ai-studio-android-vigilia-ce36e0d7-8020-4de5-8821-45dab835ef33";

const db = getFirestore(DATABASE_ID);
const messaging = admin.messaging();

async function isBlockedByRecipient(recipientId, actorId) {
  if (!recipientId || !actorId) return false;
  const snap = await db
    .collection("users")
    .doc(recipientId)
    .collection("blockedUsers")
    .doc(actorId)
    .get();
  return snap.exists;
}

async function sendToUserTokens(recipientId, notification, data) {
  const tokenSnap = await db
    .collection("users")
    .doc(recipientId)
    .collection("fcmTokens")
    .get();

  const entries = tokenSnap.docs
    .map((d) => ({ docId: d.id, token: (d.data() && d.data().token) || d.id }))
    .filter((entry) => Boolean(entry.token));

  if (entries.length === 0) return;

  const response = await messaging.sendEachForMulticast({
    tokens: entries.map((e) => e.token),
    notification,
    data,
    android: {
      priority: "high",
      notification: {
        channelId: data.channelId || "vigilia_direct_messages",
      },
    },
  });

  // Limpieza automática de tokens inválidos o expirados
  const cleanup = [];
  response.responses.forEach((res, idx) => {
    const code = res.error && res.error.code;
    if (
      code === "messaging/registration-token-not-registered" ||
      code === "messaging/invalid-registration-token"
    ) {
      cleanup.push(
        db
          .collection("users")
          .doc(recipientId)
          .collection("fcmTokens")
          .doc(entries[idx].docId)
          .delete()
      );
    }
  });
  await Promise.allSettled(cleanup);
}

exports.onDirectMessageCreated = onDocumentCreated(
  {
    database: DATABASE_ID,
    document: "direct_messages/{messageId}",
  },
  async (event) => {
    const msg = event.data && event.data.data();
    if (!msg || !msg.recipientId || msg.senderId === msg.recipientId) return;
    if (await isBlockedByRecipient(msg.recipientId, msg.senderId)) return;

    const preview = msg.content
      ? String(msg.content).replace(/\s+/g, " ").trim().slice(0, 120)
      : "Te envió una foto";

    await sendToUserTokens(
      msg.recipientId,
      {
        title: `Mensaje de @${msg.senderAlias || "usuario"}`,
        body: preview,
      },
      {
        channelId: "vigilia_direct_messages",
        targetRoute: `dm/${msg.senderId}`,
        type: "dm",
      }
    );
  }
);

exports.onGroupMessageCreated = onDocumentCreated(
  {
    database: DATABASE_ID,
    document: "groups/{groupId}/messages/{messageId}",
  },
  async (event) => {
    const msg = event.data && event.data.data();
    const { groupId } = event.params;
    if (!msg || !msg.senderId) return;

    const groupDoc = await db.collection("groups").doc(groupId).get();
    const groupName = (groupDoc.exists && groupDoc.data().name) || "Grupo";
    const membersSnap = await db
      .collection("groups")
      .doc(groupId)
      .collection("members")
      .where("status", "==", "active")
      .get();

    const preview = msg.content
      ? String(msg.content).replace(/\s+/g, " ").trim().slice(0, 120)
      : "Envió una foto";

    await Promise.allSettled(
      membersSnap.docs
        .map((d) => d.id)
        .filter((uid) => uid !== msg.senderId)
        .map(async (recipientId) => {
          if (await isBlockedByRecipient(recipientId, msg.senderId)) return;
          await sendToUserTokens(
            recipientId,
            {
              title: groupName,
              body: `@${msg.senderAlias || "usuario"}: ${preview}`,
            },
            {
              channelId: "vigilia_group_messages",
              targetRoute: `group/${groupId}`,
              type: "group_message",
            }
          );
        })
    );
  }
);

exports.onRitualRequestCreated = onDocumentCreated(
  {
    database: DATABASE_ID,
    document: "ritual_requests/{requestId}",
  },
  async (event) => {
    const req = event.data && event.data.data();
    if (!req || !req.practitionerId || req.clientId === req.practitionerId) return;
    if (await isBlockedByRecipient(req.practitionerId, req.clientId)) return;

    await sendToUserTokens(
      req.practitionerId,
      {
        title: "Nueva solicitud de servicio",
        body: `@${req.clientAlias || "usuario"} solicitó "${req.serviceTitle || "un servicio"}"`,
      },
      {
        channelId: "vigilia_ritual_requests",
        targetRoute: "provider_dashboard",
        type: "ritual_request",
      }
    );
  }
);
