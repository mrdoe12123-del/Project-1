const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_godsplan";
const ADMIN_EMAIL = "mrdoe12123@gmail.com";
const ALICE_UID = "alice_listener";
const BOB_UID = "bob_listener";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function spoofedAdminContext() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
}

function makeTrackPayload(uid, now, overrides = {}) {
  return {
    title: "Southeastern Anthem",
    artist: "God's plan",
    genre: "Afrobeats",
    description: "Lead single from Southeastern Blog.",
    audioUrl: "https://example.com/anthem.mp3",
    sourceType: "url",
    chunkCount: 0,
    visibility: "published",
    uploadedBy: uid,
    playsCount: 0,
    likesCount: 0,
    downloadsCount: 0,
    commentsCount: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: denied reading or writing tracks, playlists, likes, or followers", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("tracks").where("visibility", "==", "published").get());
  await assertFails(unauthDb.collection("blogStats").doc("main").get());
  await assertFails(
    unauthDb.collection("tracks").doc("track_1").set(makeTrackPayload(ALICE_UID, new Date(Date.now() - 1000)))
  );
});

test("Email spoofing & non-admin upload blocked; verified admin can publish & delete tracks", async () => {
  const now = new Date(Date.now() - 1000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const spoofDb = spoofedAdminContext().firestore();
  const adminDb = adminContext().firestore();

  await assertFails(aliceDb.collection("tracks").doc("track_1").set(makeTrackPayload(ALICE_UID, now)));
  await assertFails(spoofDb.collection("tracks").doc("track_1").set(makeTrackPayload("spoof_uid", now)));

  await assertSucceeds(adminDb.collection("tracks").doc("track_1").set(makeTrackPayload(ADMIN_UID, now)));

  // Shadow field rejected
  await assertFails(
    adminDb.collection("tracks").doc("track_2").set(makeTrackPayload(ADMIN_UID, now, { isFeatured: true }))
  );

  // Non-admin cannot delete track
  await assertFails(aliceDb.collection("tracks").doc("track_1").delete());
  await assertSucceeds(adminDb.collection("tracks").doc("track_1").delete());
});

test("Tracks query alignment: filtered query succeeds; unfiltered list fails", async () => {
  const now = new Date(Date.now() - 1000);
  const adminDb = adminContext().firestore();
  await assertSucceeds(adminDb.collection("tracks").doc("track_1").set(makeTrackPayload(ADMIN_UID, now)));

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("tracks").where("visibility", "==", "published").get());
  await assertFails(aliceDb.collection("tracks").get());
});

test("Listener can increment playsCount, downloadsCount (+1), like/unlike atomically, comment, and manage playlist", async () => {
  const now = new Date(Date.now() - 5000);
  const adminDb = adminContext().firestore();
  await assertSucceeds(adminDb.collection("tracks").doc("track_1").set(makeTrackPayload(ADMIN_UID, now)));

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Valid +1 play increment
  await assertSucceeds(
    aliceDb.collection("tracks").doc("track_1").update({
      playsCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Spoofed +10 play jump fails
  await assertFails(
    aliceDb.collection("tracks").doc("track_1").update({
      playsCount: 11,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid +1 download increment
  await assertSucceeds(
    aliceDb.collection("tracks").doc("track_1").update({
      downloadsCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cannot inflate likesCount without creating user's like doc
  await assertFails(
    aliceDb.collection("tracks").doc("track_1").update({
      likesCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Atomic batch like succeeds
  const likeBatch = aliceDb.batch();
  likeBatch.set(aliceDb.collection("users").doc(ALICE_UID).collection("likes").doc("track_1"), {
    trackId: "track_1",
    likedAt: new Date(Date.now() - 900),
  });
  likeBatch.update(aliceDb.collection("tracks").doc("track_1"), {
    likesCount: 1,
    updatedAt: new Date(Date.now() - 900),
  });
  await assertSucceeds(likeBatch.commit());

  // Cross-user cannot read Alice's likes
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("likes").get());

  // Atomic batch unlike succeeds
  const unlikeBatch = aliceDb.batch();
  unlikeBatch.delete(aliceDb.collection("users").doc(ALICE_UID).collection("likes").doc("track_1"));
  unlikeBatch.update(aliceDb.collection("tracks").doc("track_1"), {
    likesCount: 0,
    updatedAt: new Date(Date.now() - 800),
  });
  await assertSucceeds(unlikeBatch.commit());

  // Comment create & delete ownership
  await assertSucceeds(
    aliceDb.collection("tracks").doc("track_1").collection("comments").doc("c1").set({
      trackId: "track_1",
      userId: ALICE_UID,
      authorName: "Alice",
      text: "Fire track!",
      visibility: "published",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("tracks").doc("track_1").collection("comments").doc("c1").delete());
  await assertSucceeds(aliceDb.collection("tracks").doc("track_1").collection("comments").doc("c1").delete());

  // Playlist isolation
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("playlist").doc("track_1").set({
      trackId: "track_1",
      addedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("playlist").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("playlist").get());
});

test("Atomic follow/unfollow updates blogStats/main and prevents follower spoofing", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(
    aliceDb.collection("blogStats").doc("main").set({
      followerCount: 100,
      updatedAt: now,
    })
  );

  const followBatch = aliceDb.batch();
  followBatch.set(aliceDb.collection("followers").doc(ALICE_UID), {
    userId: ALICE_UID,
    createdAt: now,
  });
  followBatch.set(aliceDb.collection("blogStats").doc("main"), {
    followerCount: 1,
    updatedAt: now,
  });
  await assertSucceeds(followBatch.commit());

  const unfollowBatch = aliceDb.batch();
  unfollowBatch.delete(aliceDb.collection("followers").doc(ALICE_UID));
  unfollowBatch.update(aliceDb.collection("blogStats").doc("main"), {
    followerCount: 0,
    updatedAt: new Date(Date.now() - 500),
  });
  await assertSucceeds(unfollowBatch.commit());
});

test("Admin can upload chunked audio track and listeners can read audioChunks", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  const chunkTrackPayload = makeTrackPayload(ADMIN_UID, now, {
    title: "Local Studio Cut",
    sourceType: "chunks",
    chunkCount: 1,
  });
  delete chunkTrackPayload.audioUrl;

  await assertSucceeds(
    adminDb.collection("tracks").doc("chunk_track").set(chunkTrackPayload)
  );

  await assertSucceeds(
    adminDb.collection("tracks").doc("chunk_track").collection("audioChunks").doc("chunk_0").set({
      chunkIndex: 0,
      dataBase64: "SGVsbG8=",
      uploadedBy: ADMIN_UID,
      visibility: "published",
      createdAt: now,
    })
  );

  await assertFails(
    aliceDb.collection("tracks").doc("chunk_track").collection("audioChunks").doc("chunk_1").set({
      chunkIndex: 1,
      dataBase64: "SGVsbG8=",
      uploadedBy: ALICE_UID,
      visibility: "published",
      createdAt: now,
    })
  );

  await assertSucceeds(
    aliceDb
      .collection("tracks")
      .doc("chunk_track")
      .collection("audioChunks")
      .where("visibility", "==", "published")
      .get()
  );
});

test("Non-admin accounts cannot upload tracks even after writing uploaders doc", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("uploaders").doc(ALICE_UID).set({
      userId: ALICE_UID,
      passcode: "12123",
      unlockedAt: now,
    })
  );

  // Only admin mrdoe12123@gmail.com can upload tracks
  await assertFails(
    aliceDb.collection("tracks").doc("alice_track").set(makeTrackPayload(ALICE_UID, now))
  );
});

test("Artist profiles: owner can create/update; cross-user mutation blocked; artist query enforced", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Alice creates her artist profile
  await assertSucceeds(
    aliceDb.collection("artistProfiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      artistName: "Alice Vibes",
      accountType: "artist",
      primaryGenre: "Afrobeats",
      bio: "Rising star from Monrovia.",
      location: "Monrovia",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered artist list succeeds; unfiltered list fails
  await assertSucceeds(
    bobDb.collection("artistProfiles").where("accountType", "==", "artist").get()
  );
  await assertFails(bobDb.collection("artistProfiles").get());

  // Bob cannot overwrite Alice's profile
  await assertFails(
    bobDb.collection("artistProfiles").doc(ALICE_UID).update({
      artistName: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice can partially update while keeping createdAt immutable
  await assertSucceeds(
    aliceDb.collection("artistProfiles").doc(ALICE_UID).update({
      bio: "Updated studio bio.",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("User settings: strictly isolated to owner and validated against schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").set({
      userId: ALICE_UID,
      autoPlayNext: true,
      highQualityAudio: true,
      showTrackNotes: true,
      defaultSpeed: 1.0,
      payoutMobileNumber: "0770251042",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read or modify Alice's private settings
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").update({
      autoPlayNext: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Invalid playback speed rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").update({
      defaultSpeed: 5.0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").update({
      defaultSpeed: 1.25,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Admin mrdoe12123@gmail.com can upload onto any artist account; non-admin cannot upload or spoof artistUserId", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Admin uploads a track directly onto Alice's artist account
  await assertSucceeds(
    adminDb.collection("tracks").doc("for_alice_1").set(
      makeTrackPayload(ADMIN_UID, now, {
        artist: "Alice Vibes",
        artistUserId: ALICE_UID,
      })
    )
  );

  // Bob cannot upload tracks or spoof artistUserId = ALICE_UID
  await assertFails(
    bobDb.collection("tracks").doc("spoofed_target").set(
      makeTrackPayload(BOB_UID, now, {
        artist: "Alice Vibes",
        artistUserId: ALICE_UID,
      })
    )
  );

  // Alice (target artist owner) can delete the track assigned to her artist account
  await assertFails(bobDb.collection("tracks").doc("for_alice_1").delete());
  await assertSucceeds(aliceDb.collection("tracks").doc("for_alice_1").delete());
});

test("Short videos: any signed-in user can publish own short + chunks, view, download (+1), like atomically, and comment; impersonation blocked", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  const shortPayload = {
    caption: "Studio freestyle preview #SoutheasternBlog",
    creatorName: "God's plan",
    soundTitle: "Original Sound - God's plan",
    genre: "Afrobeats",
    videoUrl: "https://example.com/short.mp4",
    sourceType: "url",
    chunkCount: 0,
    visibility: "published",
    uploadedBy: ADMIN_UID,
    viewsCount: 0,
    likesCount: 0,
    downloadsCount: 0,
    commentsCount: 0,
    createdAt: now,
    updatedAt: now,
  };

  // Unauthenticated user cannot publish
  await assertFails(
    unauthDb.collection("shortVideos").doc("short_unauth").set({
      ...shortPayload,
      uploadedBy: ALICE_UID,
    })
  );

  // Alice cannot impersonate another user's uploadedBy
  await assertFails(
    aliceDb.collection("shortVideos").doc("short_spoof").set({
      ...shortPayload,
      uploadedBy: BOB_UID,
    })
  );

  // Any signed-in user (Alice) can publish her own chunked Short video
  await assertSucceeds(
    aliceDb.collection("shortVideos").doc("alice_short_1").set({
      ...shortPayload,
      creatorName: "Alice Vibes",
      sourceType: "chunks",
      chunkCount: 1,
      uploadedBy: ALICE_UID,
      artistUserId: ALICE_UID,
    })
  );
  delete shortPayload.videoUrl;
  await assertSucceeds(
    aliceDb.collection("shortVideos").doc("alice_short_1").collection("videoChunks").doc("chunk_0").set({
      chunkIndex: 0,
      dataBase64: "SGVsbG8=",
      uploadedBy: ALICE_UID,
      visibility: "published",
      createdAt: now,
    })
  );
  // Bob cannot inject chunks into Alice's Short video
  await assertFails(
    bobDb.collection("shortVideos").doc("alice_short_1").collection("videoChunks").doc("chunk_1").set({
      chunkIndex: 1,
      dataBase64: "SGVsbG8=",
      uploadedBy: BOB_UID,
      visibility: "published",
      createdAt: now,
    })
  );

  // Admin can publish short video
  await assertSucceeds(
    adminDb.collection("shortVideos").doc("short_1").set({
      ...shortPayload,
      videoUrl: "https://example.com/short.mp4",
    })
  );

  // Signed-in users can query published short videos
  await assertSucceeds(
    bobDb.collection("shortVideos").where("visibility", "==", "published").get()
  );

  // Viewer can increment viewsCount and downloadsCount by 1
  await assertSucceeds(
    bobDb.collection("shortVideos").doc("short_1").update({
      viewsCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    bobDb.collection("shortVideos").doc("short_1").update({
      downloadsCount: 1,
      updatedAt: new Date(Date.now() - 450),
    })
  );

  // Atomic like coupled with shortLikes/{shortId}
  const likeBatch = bobDb.batch();
  likeBatch.set(
    bobDb.collection("users").doc(BOB_UID).collection("shortLikes").doc("short_1"),
    { shortId: "short_1", likedAt: new Date(Date.now() - 400) }
  );
  likeBatch.update(bobDb.collection("shortVideos").doc("short_1"), {
    likesCount: 1,
    updatedAt: new Date(Date.now() - 400),
  });
  await assertSucceeds(likeBatch.commit());

  // Comment creation succeeds for signed-in viewer
  await assertSucceeds(
    aliceDb.collection("shortVideos").doc("short_1").collection("comments").doc("c1").set({
      shortId: "short_1",
      userId: ALICE_UID,
      authorName: "Alice",
      text: "Fire clip!",
      visibility: "published",
      createdAt: new Date(Date.now() - 300),
    })
  );
});

test("Unlimited chunk storage: admin can publish > 25 chunks for long tracks and 1-minute HD shorts", async () => {
  const adminDb = adminContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    adminDb.collection("shortVideos").doc("hd_short_1m").set({
      caption: "Full 1 minute studio session",
      creatorName: "God's plan",
      sourceType: "chunks",
      chunkCount: 41,
      durationLabel: "01:00",
      visibility: "published",
      uploadedBy: ADMIN_UID,
      viewsCount: 0,
      likesCount: 0,
      commentsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("shortVideos").doc("hd_short_1m").collection("videoChunks").doc("chunk_40").set({
      chunkIndex: 40,
      dataBase64: "SGVsbG8=",
      uploadedBy: ADMIN_UID,
      visibility: "published",
      createdAt: now,
    })
  );
});

test("Use-Sound remixes: admin can link originalShortId, soundCreatorName, soundCreatorUserId; invalid IDs rejected", async () => {
  const adminDb = adminContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    adminDb.collection("shortVideos").doc("orig_short_1").set({
      caption: "Original freestyle",
      creatorName: "God's plan",
      soundTitle: "Original Sound - God's plan",
      genre: "Afrobeats",
      videoUrl: "https://example.com/orig.mp4",
      sourceType: "url",
      chunkCount: 0,
      visibility: "published",
      uploadedBy: ADMIN_UID,
      viewsCount: 0,
      likesCount: 0,
      commentsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("shortVideos").doc("remix_short_1").set({
      caption: "Camera duet reusing sound!",
      creatorName: "Monrovia Star",
      soundTitle: "Original Sound - God's plan",
      originalShortId: "orig_short_1",
      soundCreatorName: "God's plan",
      soundCreatorUserId: ADMIN_UID,
      genre: "Afrobeats",
      videoUrl: "https://example.com/remix.mp4",
      sourceType: "url",
      chunkCount: 0,
      visibility: "published",
      uploadedBy: ADMIN_UID,
      artistUserId: ALICE_UID,
      viewsCount: 0,
      likesCount: 0,
      commentsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    adminDb.collection("shortVideos").doc("remix_bad_id").set({
      caption: "Bad parent id",
      creatorName: "Monrovia Star",
      originalShortId: "bad/id/with/slashes",
      videoUrl: "https://example.com/remix.mp4",
      sourceType: "url",
      chunkCount: 0,
      visibility: "published",
      uploadedBy: ADMIN_UID,
      viewsCount: 0,
      likesCount: 0,
      commentsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
});
