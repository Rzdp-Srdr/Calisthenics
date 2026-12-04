const { test, describe, before, after, beforeEach } = require('node:test');
const assert = require('node:assert');
const fs = require('node:fs');
const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds
} = require('/usr/local/lib/node_modules/@firebase/rules-unit-testing/dist/index.cjs.js');
const {
  doc,
  getDoc,
  setDoc,
  updateDoc,
  deleteDoc,
  collection,
  getDocs,
  serverTimestamp,
  Timestamp
} = require('/usr/local/lib/node_modules/@firebase/rules-unit-testing/node_modules/@firebase/firestore');

const PROJECT_ID = 'gen-lang-client-0990510936';

let testEnv;

describe('AI Calisthenics Firestore Security Rules', () => {
  before(async () => {
    const rules = fs.readFileSync('firestore.rules', 'utf8');
    testEnv = await initializeTestEnvironment({
      projectId: PROJECT_ID,
      firestore: {
        host: '127.0.0.1',
        port: 8085,
        rules
      }
    });
  });

  after(async () => {
    if (testEnv) await testEnv.cleanup();
  });

  beforeEach(async () => {
    await testEnv.clearFirestore();
  });

  function dbFor(uid, claims = undefined) {
    return uid
      ? testEnv.authenticatedContext(uid, claims).firestore()
      : testEnv.unauthenticatedContext().firestore();
  }

  test('denies all unauthenticated reads and writes', async () => {
    const unauth = dbFor(null);
    await assertFails(getDoc(doc(unauth, 'users/alice')));
    await assertFails(getDoc(doc(unauth, 'publicProfiles/alice')));
    await assertFails(getDoc(doc(unauth, 'usernames/alice_fit')));
    await assertFails(setDoc(doc(unauth, 'users/alice'), {
      userId: 'alice',
      nickname: 'Alice',
      level: 'BEGINNER',
      onboardingDone: true,
      updatedAtClientMs: 1000,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }));
  });

  test('allows owner user profile create, partial update, and read; denies cross-user and list', async () => {
    const alice = dbFor('alice');
    const bob = dbFor('bob');
    const profileRef = doc(alice, 'users/alice');

    await assertSucceeds(setDoc(profileRef, {
      userId: 'alice',
      shortUid: 'AL10293',
      nickname: 'Alice',
      username: '@alice_fit',
      usernameLower: 'alice_fit',
      gender: 'FEMALE',
      level: 'BEGINNER',
      onboardingDone: true,
      canPushUp: true,
      canSquat: true,
      canPullUp: false,
      canPlank: true,
      practicedHandstand: false,
      priorTraining: false,
      waterGoalMl: 2500,
      dietPreference: 'VEG',
      allergies: '',
      narrationLang: 'en',
      narrationVoice: 'MALE',
      narrationSpeed: 1.0,
      darkThemeEnabled: true,
      programStartDateIso: '2026-12-03',
      programPaused: false,
      xp: 250,
      weeklyXp: 120,
      streakDays: 3,
      adminRole: false,
      photoUrl: '',
      avatarId: 'phoenix',
      instagramHandle: '@alice.calis',
      facebookHandle: '',
      unlockedSkillsCsv: 'Handstand',
      equipmentCsv: 'BACKPACK',
      weeklyScheduleJson: '{"MON":"CHEST_PUSH","TUE":"ARMS"}',
      periodLastStartIso: '2026-11-28',
      cycleLengthDays: 28,
      periodLengthDays: 5,
      sosContactNumber: '181',
      lastActiveEpochMs: 1700000000000,
      updatedAtClientMs: 1000,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }));

    await assertSucceeds(getDoc(profileRef));
    await assertSucceeds(updateDoc(profileRef, {
      level: 'INTERMEDIATE',
      xp: 450,
      equipmentCsv: 'DUMBBELLS',
      updatedAtClientMs: 2000,
      updatedAt: serverTimestamp()
    }));

    // Cross-user denied
    await assertFails(getDoc(doc(bob, 'users/alice')));
    await assertFails(updateDoc(doc(bob, 'users/alice'), {
      nickname: 'Hacked',
      updatedAtClientMs: 3000,
      updatedAt: serverTimestamp()
    }));

    // Collection list on /users denied
    await assertFails(getDocs(collection(alice, 'users')));
  });

  test('protects Admin UID RAJ02347 via single-owner Google /adminClaim/primary and rejects raj023478', async () => {
    const guest = dbFor('guest_uid');
    const bob = dbFor('bob', { email: 'bob@example.com', email_verified: true });
    const rajAdmin = dbFor('raj_uid', { email: 'raj.owner@gmail.com', email_verified: true });

    // Guest without verified email cannot claim adminClaim/primary
    await assertFails(setDoc(doc(guest, 'adminClaim/primary'), {
      adminUid: 'guest_uid',
      claimedUsername: 'raj02347',
      createdAt: serverTimestamp()
    }));

    // Non-admin cannot spoof adminRole or RAJ02347 before claiming adminClaim/primary
    await assertFails(setDoc(doc(bob, 'publicProfiles/bob'), {
      userId: 'bob',
      shortUid: 'RAJ02347',
      nickname: 'Spoofer',
      username: '@bob_fit',
      usernameLower: 'bob_fit',
      level: 'ADVANCED',
      xp: 999,
      weeklyXp: 500,
      streakDays: 10,
      adminRole: true,
      updatedAtClientMs: 1000,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }));

    await assertFails(setDoc(doc(bob, 'usernames/raj02347'), {
      userId: 'bob',
      username: '@RAJ02347',
      shortUid: 'BOB1234',
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }));

    // Verified Google user claims exact RAJ02347 via /adminClaim/primary
    await assertSucceeds(setDoc(doc(rajAdmin, 'adminClaim/primary'), {
      adminUid: 'raj_uid',
      claimedUsername: 'raj02347',
      createdAt: serverTimestamp()
    }));

    // Second user cannot overwrite /adminClaim/primary or steal /usernames/raj02347
    await assertFails(setDoc(doc(bob, 'adminClaim/primary'), {
      adminUid: 'bob',
      claimedUsername: 'raj02347',
      createdAt: serverTimestamp()
    }));
    await assertFails(setDoc(doc(bob, 'usernames/raj02347'), {
      userId: 'bob',
      username: '@raj02347',
      shortUid: 'BOB1234',
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }));

    // Admin CAN claim usernames/raj02347 and adminRole: true
    await assertSucceeds(setDoc(doc(rajAdmin, 'usernames/raj02347'), {
      userId: 'raj_uid',
      username: '@raj02347',
      shortUid: 'RAJ02347',
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }));

    await assertSucceeds(setDoc(doc(rajAdmin, 'publicProfiles/raj_uid'), {
      userId: 'raj_uid',
      shortUid: 'RAJ02347',
      nickname: 'Raj',
      username: '@raj02347',
      usernameLower: 'raj02347',
      level: 'ADVANCED',
      xp: 5000,
      weeklyXp: 1200,
      streakDays: 30,
      adminRole: true,
      updatedAtClientMs: 1000,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }));

    // Someone with raj023478 CANNOT get adminRole: true
    await assertFails(setDoc(doc(bob, 'publicProfiles/bob'), {
      userId: 'bob',
      shortUid: 'BO77211',
      nickname: 'Bob',
      username: '@raj023478',
      usernameLower: 'raj023478',
      level: 'BEGINNER',
      xp: 10,
      weeklyXp: 10,
      streakDays: 1,
      adminRole: true,
      updatedAtClientMs: 1000,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }));

    await assertSucceeds(setDoc(doc(bob, 'publicProfiles/bob'), {
      userId: 'bob',
      shortUid: 'BO77211',
      nickname: 'Bob',
      username: '@raj023478',
      usernameLower: 'raj023478',
      level: 'BEGINNER',
      xp: 10,
      weeklyXp: 10,
      streakDays: 1,
      adminRole: false,
      updatedAtClientMs: 1000,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }));
  });

  test('enforces Admin-only user ban/unban and user-to-admin bug report workflow', async () => {
    const rajAdmin = dbFor('raj_uid', { email: 'raj.owner@gmail.com', email_verified: true });
    const alice = dbFor('alice', { email: 'alice@example.com', email_verified: true });
    const bob = dbFor('bob', { email: 'bob@example.com', email_verified: true });

    await assertSucceeds(setDoc(doc(rajAdmin, 'adminClaim/primary'), {
      adminUid: 'raj_uid',
      claimedUsername: 'raj02347',
      createdAt: serverTimestamp()
    }));

    await assertSucceeds(setDoc(doc(alice, 'publicProfiles/alice'), {
      userId: 'alice',
      shortUid: 'AL10293',
      nickname: 'Alice',
      username: '@alice_fit',
      usernameLower: 'alice_fit',
      level: 'BEGINNER',
      xp: 100,
      weeklyXp: 50,
      streakDays: 2,
      adminRole: false,
      banned: false,
      banReason: '',
      updatedAtClientMs: 1000,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }));

    // Non-admin cannot ban or mutate banned flag
    await assertFails(setDoc(doc(bob, 'bannedUsers/alice'), {
      userId: 'alice',
      banned: true,
      reason: 'Abuse',
      bannedByUid: 'bob',
      updatedAtClientMs: 1000,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }));
    await assertFails(updateDoc(doc(alice, 'publicProfiles/alice'), {
      banned: true,
      banReason: 'Self',
      updatedAtClientMs: 1500,
      updatedAt: serverTimestamp()
    }));

    // Admin bans Alice and mirrors onto publicProfiles/alice
    await assertSucceeds(setDoc(doc(rajAdmin, 'bannedUsers/alice'), {
      userId: 'alice',
      banned: true,
      reason: 'Violation of fair-play rules',
      targetNickname: 'Alice',
      targetUsername: '@alice_fit',
      bannedByUid: 'raj_uid',
      updatedAtClientMs: 2000,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }));
    await assertSucceeds(updateDoc(doc(rajAdmin, 'publicProfiles/alice'), {
      banned: true,
      banReason: 'Violation of fair-play rules',
      updatedAtClientMs: 2000,
      updatedAt: serverTimestamp()
    }));

    // Alice can read own ban doc; Bob cannot read Alice's ban doc; Alice cannot self-unban
    await assertSucceeds(getDoc(doc(alice, 'bannedUsers/alice')));
    await assertFails(getDoc(doc(bob, 'bannedUsers/alice')));
    await assertFails(deleteDoc(doc(alice, 'bannedUsers/alice')));

    // Admin unbans Alice
    await assertSucceeds(deleteDoc(doc(rajAdmin, 'bannedUsers/alice')));
    await assertSucceeds(updateDoc(doc(rajAdmin, 'publicProfiles/alice'), {
      banned: false,
      banReason: '',
      updatedAtClientMs: 3000,
      updatedAt: serverTimestamp()
    }));

    // Bug reports: Alice submits, Bob denied read/update, Admin reads & resolves
    const bugRef = doc(alice, 'bugReports/bug_1');
    await assertSucceeds(setDoc(bugRef, {
      reporterUid: 'alice',
      reporterName: 'Alice',
      reporterUsername: '@alice_fit',
      reporterShortUid: 'AL10293',
      category: 'Camera Tracking',
      description: 'Side view rep counter missed one squat.',
      status: 'OPEN',
      adminNote: '',
      updatedAtClientMs: 1000,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }));

    await assertFails(getDoc(doc(bob, 'bugReports/bug_1')));
    await assertFails(updateDoc(doc(alice, 'bugReports/bug_1'), {
      status: 'RESOLVED',
      updatedAtClientMs: 2000,
      updatedAt: serverTimestamp()
    }));

    await assertSucceeds(getDocs(collection(rajAdmin, 'bugReports')));
    await assertSucceeds(updateDoc(doc(rajAdmin, 'bugReports/bug_1'), {
      status: 'RESOLVED',
      adminNote: 'Fixed threshold in next update.',
      updatedAtClientMs: 2500,
      updatedAt: serverTimestamp()
    }));
  });

  test('validates publicProfiles, usernames, friendRequests, follows, and challengeRooms', async () => {
    const alice = dbFor('alice');
    const bob = dbFor('bob');

    // Public profiles & username uniqueness
    await assertSucceeds(setDoc(doc(alice, 'publicProfiles/alice'), {
      userId: 'alice',
      shortUid: 'AL10293',
      nickname: 'Alice',
      username: '@alice_fit',
      usernameLower: 'alice_fit',
      level: 'BEGINNER',
      xp: 300,
      weeklyXp: 150,
      streakDays: 4,
      adminRole: false,
      updatedAtClientMs: 1000,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }));
    await assertSucceeds(getDocs(collection(bob, 'publicProfiles')));
    await assertFails(updateDoc(doc(bob, 'publicProfiles/alice'), { xp: 0, updatedAtClientMs: 2000, updatedAt: serverTimestamp() }));

    await assertSucceeds(setDoc(doc(alice, 'usernames/alice_fit'), {
      userId: 'alice',
      username: '@alice_fit',
      shortUid: 'AL10293',
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }));
    await assertSucceeds(getDoc(doc(bob, 'usernames/alice_fit')));

    // Friend requests
    const reqRef = doc(alice, 'friendRequests/alice_bob');
    await assertSucceeds(setDoc(reqRef, {
      fromUid: 'alice',
      fromName: 'Alice',
      fromUsername: '@alice_fit',
      fromShortUid: 'AL10293',
      fromPhotoUrl: '',
      toUid: 'bob',
      toName: 'Bob',
      toUsername: '@bob_bar',
      toShortUid: 'BO88211',
      status: 'PENDING',
      note: 'Join pushup match!',
      updatedAtClientMs: 1000,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }));
    await assertSucceeds(updateDoc(doc(bob, 'friendRequests/alice_bob'), {
      status: 'ACCEPTED',
      updatedAtClientMs: 2000,
      updatedAt: serverTimestamp()
    }));

    // Follows
    await assertSucceeds(setDoc(doc(alice, 'follows/alice_bob'), {
      followerUid: 'alice',
      followerName: 'Alice',
      followerUsername: '@alice_fit',
      targetUid: 'bob',
      targetName: 'Bob',
      targetUsername: '@bob_bar',
      createdAt: serverTimestamp()
    }));
    await assertFails(setDoc(doc(bob, 'follows/alice_charlie'), {
      followerUid: 'alice',
      targetUid: 'charlie',
      createdAt: serverTimestamp()
    }));

    // Live challenge rooms
    const roomRef = doc(alice, 'challengeRooms/ROOM99');
    await assertSucceeds(setDoc(roomRef, {
      roomCode: 'ROOM99',
      hostUid: 'alice',
      hostName: 'Alice',
      hostUsername: '@alice_fit',
      hostPhotoUrl: '',
      hostReps: 0,
      guestUid: '',
      guestName: '',
      guestUsername: '',
      guestPhotoUrl: '',
      guestReps: 0,
      tier: 'BEGINNER',
      exerciseId: 'push_up',
      exerciseName: 'Standard Push-up',
      targetReps: 10,
      status: 'WAITING',
      aiMatch: false,
      updatedAtClientMs: 1000,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }));

    await assertSucceeds(updateDoc(doc(bob, 'challengeRooms/ROOM99'), {
      guestUid: 'bob',
      guestName: 'Bob',
      guestUsername: '@bob_bar',
      guestPhotoUrl: '',
      guestReps: 0,
      status: 'JOINED',
      updatedAtClientMs: 2000,
      updatedAt: serverTimestamp()
    }));

    await assertSucceeds(updateDoc(doc(bob, 'challengeRooms/ROOM99'), {
      guestReps: 5,
      updatedAtClientMs: 3000,
      updatedAt: serverTimestamp()
    }));
  });

  test('rejects @DocumentId id field, immutable createdAt change, and future timestamp', async () => {
    const alice = dbFor('alice');
    const profileRef = doc(alice, 'users/alice');

    await assertFails(setDoc(profileRef, {
      id: 'alice',
      userId: 'alice',
      nickname: 'Alice',
      level: 'BEGINNER',
      onboardingDone: true,
      updatedAtClientMs: 1000,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }));

    const futureTs = Timestamp.fromMillis(Date.now() + 3600_000);
    await assertFails(setDoc(profileRef, {
      userId: 'alice',
      nickname: 'Alice',
      level: 'BEGINNER',
      onboardingDone: true,
      updatedAtClientMs: 1000,
      createdAt: futureTs,
      updatedAt: futureTs
    }));

    await assertSucceeds(setDoc(profileRef, {
      userId: 'alice',
      nickname: 'Alice',
      level: 'BEGINNER',
      onboardingDone: true,
      updatedAtClientMs: 1000,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }));

    await assertFails(updateDoc(profileRef, {
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }));
  });

  test('validates all 8 subcollections matching CloudSyncRepository.kt', async () => {
    const alice = dbFor('alice');
    const bob = dbFor('bob');

    const subDocs = [
      [
        'workouts/w_2026_12_03_push_1',
        {
          userId: 'alice',
          dateIso: '2026-12-03',
          exerciseId: 'push_up',
          exerciseName: 'Standard Push-up',
          totalReps: 15,
          correctReps: 12,
          incompleteReps: 3,
          setsCompleted: 3,
          durationSeconds: 180,
          cameraVerified: true,
          updatedAtClientMs: 1000,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        },
        { totalReps: 20, correctReps: 18, updatedAtClientMs: 2000, updatedAt: serverTimestamp() }
      ],
      [
        'sleepLogs/sleep_2026-12-03',
        {
          userId: 'alice',
          dateIso: '2026-12-03',
          bedtimeLabel: '22:30',
          wakeTimeLabel: '06:30',
          durationMinutes: 480,
          qualityNote: 'Rested',
          updatedAtClientMs: 1000,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        },
        { durationMinutes: 495, updatedAtClientMs: 2000, updatedAt: serverTimestamp() }
      ],
      [
        'waterLogs/water_2026-12-03',
        {
          userId: 'alice',
          dateIso: '2026-12-03',
          amountMl: 1500,
          goalMl: 2500,
          entriesCount: 5,
          updatedAtClientMs: 1000,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        },
        { amountMl: 2000, entriesCount: 6, updatedAtClientMs: 2000, updatedAt: serverTimestamp() }
      ],
      [
        'studyLogs/study_2026-12-03_1',
        {
          userId: 'alice',
          dateIso: '2026-12-03',
          durationSeconds: 1500,
          mode: 'Pomodoro 25m',
          completedPomodoros: 1,
          updatedAtClientMs: 1000,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        },
        { durationSeconds: 3000, completedPomodoros: 2, updatedAtClientMs: 2000, updatedAt: serverTimestamp() }
      ],
      [
        'meditationLogs/med_2026-12-03_1',
        {
          userId: 'alice',
          dateIso: '2026-12-03',
          durationSeconds: 180,
          breathPattern: '4-4-6 Box Calm',
          updatedAtClientMs: 1000,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        },
        { durationSeconds: 240, updatedAtClientMs: 2000, updatedAt: serverTimestamp() }
      ],
      [
        'skills/skill_handstand',
        {
          userId: 'alice',
          skillName: 'Handstand',
          startStage: 'Wrist Conditioning',
          currentStageIndex: 0,
          totalStages: 5,
          stagesJson: '[]',
          completionPercent: 0,
          updatedAtClientMs: 1000,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        },
        { currentStageIndex: 1, completionPercent: 20, updatedAtClientMs: 2000, updatedAt: serverTimestamp() }
      ],
      [
        'dietCharts/diet_2026-12-03',
        {
          userId: 'alice',
          dateIso: '2026-12-03',
          preference: 'VEG',
          allergies: 'nuts',
          mealsJson: '[]',
          savedFlag: false,
          updatedAtClientMs: 1000,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        },
        { savedFlag: true, updatedAtClientMs: 2000, updatedAt: serverTimestamp() }
      ],
      [
        'calendarDays/day_2026-12-03',
        {
          userId: 'alice',
          dateIso: '2026-12-03',
          dayNumber: 1,
          status: 'UPCOMING',
          workoutSummary: 'Push Strength',
          updatedAtClientMs: 1000,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        },
        { status: 'COMPLETED', updatedAtClientMs: 2000, updatedAt: serverTimestamp() }
      ]
    ];

    for (const [subPath, createData, updateData] of subDocs) {
      const fullPath = `users/alice/${subPath}`;
      const ref = doc(alice, fullPath);
      await assertSucceeds(setDoc(ref, createData));
      await assertSucceeds(updateDoc(ref, updateData));
      await assertSucceeds(getDocs(collection(alice, `users/alice/${subPath.split('/')[0]}`)));
      await assertFails(getDoc(doc(bob, fullPath)));
      await assertFails(deleteDoc(doc(bob, fullPath)));
    }
  });
});
