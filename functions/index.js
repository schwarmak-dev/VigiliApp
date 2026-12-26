"use strict";

const crypto = require("crypto");
const { onRequest } = require("firebase-functions/v2/https");
const { defineSecret, defineString } = require("firebase-functions/params");
const admin = require("firebase-admin");
const { Resend } = require("resend");

if (!admin.apps.length) {
  admin.initializeApp();
}

const db = admin.firestore();

// Configura tus secretos en Firebase Secret Manager (nunca los pongas en el APK ni en Git):
//   firebase functions:secrets:set RESEND_API_KEY
//   (o si usas Brevo: firebase functions:secrets:set BREVO_API_KEY)
const RESEND_API_KEY = defineSecret("RESEND_API_KEY");
const BREVO_API_KEY = defineSecret("BREVO_API_KEY");

// Parámetros no secretos de despliegue:
const EMAIL_PROVIDER = defineString("EMAIL_PROVIDER", { default: "resend" }); // "resend" | "brevo"
const EMAIL_FROM = defineString("EMAIL_FROM", { default: "Vigilia <no-reply@tudominio.com>" });
const EMAIL_FROM_NAME = defineString("EMAIL_FROM_NAME", { default: "Vigilia" });

const CHALLENGES_COLLECTION = "password_reset_challenges";
const RATE_LIMITS_COLLECTION = "password_reset_rate_limits";

const OTP_TTL_SECONDS = 600; // 10 minutos
const RESEND_COOLDOWN_SECONDS = 60; // 60 segundos entre envíos
const MAX_FAILED_ATTEMPTS = 5;
const MAX_REQUESTS_PER_EMAIL_PER_HOUR = 5;
const MAX_REQUESTS_PER_IP_PER_HOUR = 20;
const MIN_RESPONSE_TIME_MS = 350;

const EMAIL_REGEX = /^[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}$/;
const OTP_REGEX = /^\d{6}$/;

function normalizeEmail(raw) {
  return typeof raw === "string" ? raw.trim().toLowerCase() : "";
}

function sha256Hex(value) {
  return crypto.createHash("sha256").update(value).digest("hex");
}

function hashOtp(code, saltHex) {
  return crypto.scryptSync(code, saltHex, 32).toString("hex");
}

function verifyOtpConstantTime(candidateCode, saltHex, expectedHashHex) {
  const candidateBuf = Buffer.from(hashOtp(candidateCode, saltHex), "hex");
  const expectedBuf = Buffer.from(expectedHashHex, "hex");
  if (candidateBuf.length !== expectedBuf.length) return false;
  return crypto.timingSafeEqual(candidateBuf, expectedBuf);
}

function generateSixDigitCode() {
  return String(crypto.randomInt(100000, 1000000));
}

function escapeHtml(text) {
  return String(text)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function getClientIp(req) {
  const forwarded = req.headers["x-forwarded-for"];
  if (typeof forwarded === "string" && forwarded.trim().length > 0) {
    return forwarded.split(",")[0].trim();
  }
  return req.ip || "unknown";
}

async function ensureMinDuration(startMs) {
  const elapsed = Date.now() - startMs;
  if (elapsed < MIN_RESPONSE_TIME_MS) {
    await new Promise((resolve) => setTimeout(resolve, MIN_RESPONSE_TIME_MS - elapsed));
  }
}

function buildResetEmailContent(code) {
  const safeCode = escapeHtml(code);
  const subject = "Tu código de verificación de Vigilia";
  const text = [
    "Hola,",
    "",
    "Recibimos una solicitud para restablecer tu contraseña en Vigilia.",
    `Tu código de verificación es: ${code}`,
    "",
    "Este código vence en 10 minutos y es de un solo uso.",
    "Si no solicitaste este cambio, puedes ignorar este correo de forma segura.",
    "",
    "— Equipo Vigilia",
  ].join("\n");

  const html = `<!doctype html>
<html lang="es">
  <body style="margin:0;padding:24px;background:#f4f2ee;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif;color:#1e1c1a;">
    <table role="presentation" width="100%" cellspacing="0" cellpadding="0" style="max-width:480px;margin:0 auto;background:#ffffff;border:1px solid #e2ddd4;border-radius:16px;padding:28px;">
      <tr>
        <td>
          <h1 style="margin:0 0 8px;font-size:20px;font-weight:700;letter-spacing:-0.01em;">Vigilia</h1>
          <p style="margin:0 0 18px;font-size:14px;line-height:1.5;color:#5a544c;">
            Recibimos una solicitud para restablecer tu contraseña. Usa el siguiente código de verificación en la aplicación:
          </p>
          <div style="margin:0 0 18px;padding:16px;background:#f4f2ee;border:1px solid #ddd6ca;border-radius:12px;text-align:center;">
            <span style="font-size:32px;font-weight:700;letter-spacing:0.22em;color:#1e1c1a;">${safeCode}</span>
          </div>
          <p style="margin:0 0 8px;font-size:13px;line-height:1.5;color:#5a544c;">
            Este código <strong>vence en 10 minutos</strong> y solo puede utilizarse una vez.
          </p>
          <p style="margin:0;font-size:12px;line-height:1.5;color:#827a6f;">
            Si tú no solicitaste este cambio, puedes ignorar este correo de forma segura. Tu contraseña actual seguirá funcionando.
          </p>
        </td>
      </tr>
    </table>
  </body>
</html>`;

  return { subject, text, html };
}

async function sendEmailWithResend({ to, subject, text, html }) {
  const apiKey = RESEND_API_KEY.value();
  if (!apiKey) {
    throw new Error("RESEND_API_KEY no está configurada.");
  }

  const resend = new Resend(apiKey);
  const { error } = await resend.emails.send({
    from: EMAIL_FROM.value(),
    to: [to],
    subject,
    text,
    html,
  });

  if (error) {
    throw new Error(`Resend error: ${error.message || JSON.stringify(error)}`);
  }
}

async function sendEmailWithBrevo({ to, subject, text, html }) {
  const apiKey = BREVO_API_KEY.value();
  if (!apiKey) {
    throw new Error("BREVO_API_KEY no está configurada.");
  }

  const rawFrom = EMAIL_FROM.value().trim();
  const angleMatch = rawFrom.match(/^(.*)<([^>]+)>$/);
  const senderEmail = angleMatch ? angleMatch[2].trim() : rawFrom;
  const senderName = angleMatch ? angleMatch[1].trim() || EMAIL_FROM_NAME.value() : EMAIL_FROM_NAME.value();

  const response = await fetch("https://api.brevo.com/v3/smtp/email", {
    method: "POST",
    signal: AbortSignal.timeout(10000),
    headers: {
      "api-key": apiKey,
      "Content-Type": "application/json",
      Accept: "application/json",
    },
    body: JSON.stringify({
      sender: { name: senderName, email: senderEmail },
      to: [{ email: to }],
      subject,
      textContent: text,
      htmlContent: html,
    }),
  });

  if (!response.ok) {
    const detail = await response.text().catch(() => "");
    throw new Error(`Brevo HTTP ${response.status}: ${detail}`);
  }
}

async function dispatchResetEmail(email, code) {
  const content = buildResetEmailContent(code);
  const provider = EMAIL_PROVIDER.value().trim().toLowerCase();
  if (provider === "brevo") {
    await sendEmailWithBrevo({ to: email, ...content });
  } else {
    await sendEmailWithResend({ to: email, ...content });
  }
}

exports.requestPasswordReset = onRequest(
  {
    region: "us-central1",
    cors: false,
    // Si usas Brevo en lugar de Resend, cambia esto a: secrets: [BREVO_API_KEY]
    secrets: [RESEND_API_KEY],
  },
  async (req, res) => {
    const startMs = Date.now();
    if (req.method !== "POST") {
      res.set("Allow", "POST").status(405).json({ message: "Método no permitido." });
      return;
    }

    const email = normalizeEmail(req.body?.email);
    if (!EMAIL_REGEX.test(email) || email.length > 254) {
      res.status(400).json({ message: "Ingresa un correo electrónico válido." });
      return;
    }

    const nowMs = Date.now();
    const hourWindowMs = 60 * 60 * 1000;
    const emailHash = sha256Hex(email);
    const ipHash = sha256Hex(getClientIp(req));

    const emailLimitRef = db.collection(RATE_LIMITS_COLLECTION).doc(`email_${emailHash}`);
    const ipLimitRef = db.collection(RATE_LIMITS_COLLECTION).doc(`ip_${ipHash}`);
    const challengeRef = db.collection(CHALLENGES_COLLECTION).doc(emailHash);

    let limitResult = { allowed: true, retryAfterSeconds: 0 };
    try {
      await db.runTransaction(async (tx) => {
        const [emailSnap, ipSnap] = await Promise.all([
          tx.get(emailLimitRef),
          tx.get(ipLimitRef),
        ]);

        const ipData = ipSnap.exists ? ipSnap.data() : {};
        const ipWindowStart = ipData.windowStartMs || nowMs;
        const ipInWindow = nowMs - ipWindowStart < hourWindowMs;
        const ipCount = ipInWindow ? ipData.count || 0 : 0;

        if (ipCount >= MAX_REQUESTS_PER_IP_PER_HOUR) {
          const retryAfter = Math.max(60, Math.ceil((hourWindowMs - (nowMs - ipWindowStart)) / 1000));
          limitResult = { allowed: false, retryAfterSeconds: retryAfter };
          return;
        }

        const emailData = emailSnap.exists ? emailSnap.data() : {};
        const lastSentMs = emailData.lastSentMs || 0;
        const elapsedSinceLast = Math.floor((nowMs - lastSentMs) / 1000);
        if (lastSentMs > 0 && elapsedSinceLast < RESEND_COOLDOWN_SECONDS) {
          limitResult = {
            allowed: false,
            retryAfterSeconds: Math.max(1, RESEND_COOLDOWN_SECONDS - elapsedSinceLast),
          };
          return;
        }

        const emailWindowStart = emailData.windowStartMs || nowMs;
        const emailInWindow = nowMs - emailWindowStart < hourWindowMs;
        const emailCount = emailInWindow ? emailData.count || 0 : 0;

        if (emailCount >= MAX_REQUESTS_PER_EMAIL_PER_HOUR) {
          const retryAfter = Math.max(60, Math.ceil((hourWindowMs - (nowMs - emailWindowStart)) / 1000));
          limitResult = { allowed: false, retryAfterSeconds: retryAfter };
          return;
        }

        tx.set(ipLimitRef, {
          windowStartMs: ipInWindow ? ipWindowStart : nowMs,
          count: ipCount + 1,
          updatedAtMs: nowMs,
        });

        tx.set(emailLimitRef, {
          windowStartMs: emailInWindow ? emailWindowStart : nowMs,
          count: emailCount + 1,
          lastSentMs: nowMs,
          updatedAtMs: nowMs,
        });
      });
    } catch (err) {
      console.error("Rate limit check error", err);
      await ensureMinDuration(startMs);
      res.status(500).json({ message: "No pudimos procesar la solicitud en este momento." });
      return;
    }

    if (!limitResult.allowed) {
      await ensureMinDuration(startMs);
      res
        .set("Retry-After", String(limitResult.retryAfterSeconds))
        .status(429)
        .json({
          message: `Espera ${limitResult.retryAfterSeconds} s antes de solicitar otro código.`,
          retryAfterSeconds: limitResult.retryAfterSeconds,
        });
      return;
    }

    const neutralResponse = {
      message: `Si hay una cuenta asociada a ${email}, enviamos un código de 6 dígitos. Revisa también tu carpeta de spam.`,
      cooldownSeconds: RESEND_COOLDOWN_SECONDS,
      expiresInSeconds: OTP_TTL_SECONDS,
    };

    try {
      // Verifica si el correo existe en Firebase Auth sin exponerlo en la respuesta HTTP.
      let userExists = false;
      try {
        await admin.auth().getUserByEmail(email);
        userExists = true;
      } catch (authErr) {
        if (authErr && authErr.code === "auth/user-not-found") {
          userExists = false;
        } else {
          throw authErr;
        }
      }

      if (userExists) {
        const code = generateSixDigitCode();
        const saltHex = crypto.randomBytes(16).toString("hex");
        const codeHash = hashOtp(code, saltHex);

        await challengeRef.set({
          saltHex,
          codeHash,
          createdAtMs: nowMs,
          expiresAtMs: nowMs + OTP_TTL_SECONDS * 1000,
          failedAttempts: 0,
          consumed: false,
        });

        try {
          await dispatchResetEmail(email, code);
        } catch (sendErr) {
          // Si falla el proveedor de correo, no dejamos un reto huérfano activo.
          await challengeRef.delete().catch(() => {});
          throw sendErr;
        }
      }

      await ensureMinDuration(startMs);
      res.status(200).json(neutralResponse);
    } catch (err) {
      console.error("requestPasswordReset error", err);
      await ensureMinDuration(startMs);
      res.status(500).json({ message: "El servicio de correo no está disponible en este momento." });
    }
  }
);

exports.confirmPasswordReset = onRequest(
  {
    region: "us-central1",
    cors: false,
  },
  async (req, res) => {
    const startMs = Date.now();
    if (req.method !== "POST") {
      res.set("Allow", "POST").status(405).json({ message: "Método no permitido." });
      return;
    }

    const email = normalizeEmail(req.body?.email);
    const code = typeof req.body?.code === "string" ? req.body.code.trim() : "";
    const newPassword = typeof req.body?.newPassword === "string" ? req.body.newPassword : "";

    if (!EMAIL_REGEX.test(email) || email.length > 254) {
      res.status(400).json({ message: "Ingresa un correo electrónico válido." });
      return;
    }
    if (!OTP_REGEX.test(code)) {
      res.status(400).json({ message: "Ingresa el código exacto de 6 dígitos." });
      return;
    }
    if (newPassword.length < 6) {
      res.status(400).json({ message: "La nueva contraseña debe tener al menos 6 caracteres." });
      return;
    }

    const nowMs = Date.now();
    const challengeRef = db.collection(CHALLENGES_COLLECTION).doc(sha256Hex(email));

    let outcome = { status: 400, message: "El código es incorrecto o ya venció. Solicita uno nuevo." };

    try {
      await db.runTransaction(async (tx) => {
        const snap = await tx.get(challengeRef);
        if (!snap.exists) {
          outcome = { status: 400, message: "El código es incorrecto o ya venció. Solicita uno nuevo." };
          return;
        }

        const data = snap.data();
        if (data.consumed) {
          outcome = { status: 410, message: "Este código ya fue utilizado. Solicita uno nuevo." };
          return;
        }
        if ((data.failedAttempts || 0) >= MAX_FAILED_ATTEMPTS) {
          outcome = {
            status: 429,
            message: "Superaste el máximo de intentos permitidos. Solicita un nuevo código.",
          };
          return;
        }
        if (!data.expiresAtMs || nowMs > data.expiresAtMs) {
          outcome = { status: 410, message: "El código venció (10 minutos). Solicita uno nuevo." };
          return;
        }

        const valid = verifyOtpConstantTime(code, data.saltHex, data.codeHash);
        if (!valid) {
          const nextAttempts = (data.failedAttempts || 0) + 1;
          tx.update(challengeRef, {
            failedAttempts: nextAttempts,
            updatedAtMs: nowMs,
          });
          outcome =
            nextAttempts >= MAX_FAILED_ATTEMPTS
              ? {
                  status: 429,
                  message: "Superaste el máximo de intentos permitidos. Solicita un nuevo código.",
                }
              : {
                  status: 400,
                  message: "El código es incorrecto o ya venció. Revisa tu correo e inténtalo de nuevo.",
                };
          return;
        }

        tx.update(challengeRef, {
          consumed: true,
          consumedAtMs: nowMs,
        });
        outcome = { status: 200, message: "Contraseña actualizada. Ya puedes iniciar sesión." };
      });

      if (outcome.status === 200) {
        try {
          const userRecord = await admin.auth().getUserByEmail(email);
          await admin.auth().updateUser(userRecord.uid, { password: newPassword });
        } catch (authUpdateErr) {
          // Revierte el consumo del código si la actualización de contraseña no se completó.
          await challengeRef.update({ consumed: false }).catch(() => {});
          if (authUpdateErr && authUpdateErr.code === "auth/weak-password") {
            await ensureMinDuration(startMs);
            res.status(400).json({ message: "La nueva contraseña es demasiado débil. Usa una más segura." });
            return;
          }
          throw authUpdateErr;
        }
      }

      await ensureMinDuration(startMs);
      res.status(outcome.status).json({ message: outcome.message });
    } catch (err) {
      console.error("confirmPasswordReset error", err);
      await ensureMinDuration(startMs);
      res.status(500).json({ message: "No pudimos actualizar la contraseña en este momento." });
    }
  }
);

// Push notifications reales via FCM (Firestore triggers)
const pushTriggers = require("./pushNotifications");
exports.onDirectMessageCreated = pushTriggers.onDirectMessageCreated;
exports.onGroupMessageCreated = pushTriggers.onGroupMessageCreated;
exports.onRitualRequestCreated = pushTriggers.onRitualRequestCreated;

