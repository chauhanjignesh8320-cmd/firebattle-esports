import {
  fsGetDoc,
  getFirestoreAdminToken,
  isFirebaseAdminConfigured,
  sendFcmRoomReadyAlert,
  verifyFirebaseIdToken,
} from './_lib/firebaseAdminRest.mjs';

const DOC_ID_REGEX = /^[a-zA-Z0-9_-]{4,128}$/;
const OWNER_ADMIN_EMAIL = 'chauhanjignesh8320@gmail.com';

export default async function handler(req, res) {
  res.setHeader('Cache-Control', 'no-store');
  if (req.method !== 'POST') {
    return res.status(405).json({ ok: false, message: 'Method not allowed' });
  }

  if (!isFirebaseAdminConfigured()) {
    return res.status(200).json({ ok: false, skipped: true, reason: 'service_account_missing' });
  }

  try {
    const authHeader = req.headers.authorization || '';
    const token = authHeader.startsWith('Bearer ') ? authHeader.slice(7).trim() : '';
    const authUser = await verifyFirebaseIdToken(token);

    const body = typeof req.body === 'string' ? JSON.parse(req.body || '{}') : req.body || {};
    const matchId = String(body.matchId || '').trim();
    if (!DOC_ID_REGEX.test(matchId)) {
      return res.status(400).json({ ok: false, message: 'Invalid match ID.' });
    }

    const adminToken = await getFirestoreAdminToken();
    const isOwnerAdmin =
      authUser.emailVerified &&
      authUser.email.trim().toLowerCase() === OWNER_ADMIN_EMAIL;
    if (!isOwnerAdmin) {
      const adminDoc = await fsGetDoc(`admins/${authUser.uid}`, adminToken);
      if (!adminDoc.exists) {
        return res.status(403).json({ ok: false, message: 'Admin privileges required.' });
      }
    }

    const matchDoc = await fsGetDoc(`matches/${matchId}`, adminToken);
    if (!matchDoc.exists || !matchDoc.data) {
      return res.status(404).json({ ok: false, message: 'Tournament match not found.' });
    }

    const roomId = String(matchDoc.data.roomId || '').trim();
    const roomPass = String(matchDoc.data.roomPass || '').trim();
    if (!roomId) {
      return res.status(200).json({ ok: true, skipped: true, reason: 'room_id_empty' });
    }

    await sendFcmRoomReadyAlert({
      matchId,
      title: matchDoc.data.title,
      game: matchDoc.data.game,
      matchTime: matchDoc.data.matchTime,
      roomId,
      roomPass,
    });

    return res.status(200).json({ ok: true });
  } catch (err) {
    const msg = err?.message || 'Room notification dispatch failed.';
    const isAuthErr = /token|signature|expired|audience|issuer|subject/i.test(msg);
    return res.status(isAuthErr ? 401 : 500).json({ ok: false, message: msg });
  }
}
