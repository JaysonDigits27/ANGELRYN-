const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_poet_1";
const BOB_UID = "bob_writer_2";
const ADMIN_UID = "jayson_founder_admin";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
}

function validProfilePayload(uid, username = "alice_ink", displayName = "Alice Rivera") {
  const now = pastDate(5000);
  return {
    userId: uid,
    username,
    displayName,
    bio: "Writing verses in Tagalog and English.",
    favoriteCategory: "Filipino Poetry",
    avatarKey: "quill_navy",
    coverTheme: "midnight_lavender",
    publicAccount: true,
    followersCount: 0,
    followingCount: 0,
    likesReceivedCount: 0,
    poemsCount: 0,
    booksCount: 0,
    points: 0,
    badges: ["First Step"],
    suspended: false,
    createdAt: now,
    updatedAt: now,
  };
}

function validPostPayload(uid, postType = "POEM") {
  const now = pastDate(5000);
  return {
    authorId: uid,
    authorName: "Alice Rivera",
    authorUsername: "alice_ink",
    authorAvatarKey: "quill_navy",
    postType,
    category: "Love Poems",
    title: "Tala sa Dilim",
    body: "Sa pagitan ng mga bituin, ikaw ang tahimik na tula.",
    quoteBackground: "midnight_navy",
    quoteFontStyle: "SERIF",
    mediaType: "NONE",
    videoDurationSec: 0,
    hashtags: ["#Tula", "#GawangPinoy"],
    aiAssisted: false,
    visibility: "PUBLIC",
    featured: false,
    likesCount: 0,
    commentsCount: 0,
    sharesCount: 0,
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated users are denied all reads and writes", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("posts").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));
});

test("User profile creation, private PII isolation, and shadow/privilege attack prevention", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Owner creates valid public profile
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));

  // Reject suspended=true or ghost field on create
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      ...validProfilePayload(BOB_UID, "bob_pen", "Bob"),
      suspended: true,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      ...validProfilePayload(BOB_UID, "bob_pen", "Bob"),
      isVerified: true,
    })
  );

  // Owner stores PII in private subcollection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("account").set({
      userId: ALICE_UID,
      email: "alice@example.com",
      blockedUserIds: [],
      updatedAt: pastDate(1000),
    })
  );

  // Cross-user cannot read or write Alice's private PII doc
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("private").doc("account").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ bio: "Hacked bio", updatedAt: pastDate(1000) }));
});

test("Posts: valid create, reaction increment, comments, unfiltered query denial, and ID rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("posts").doc("post_1").set(validPostPayload(ALICE_UID)));

  // Reject @DocumentId 'id' leakage
  await assertFails(
    aliceDb.collection("posts").doc("post_bad").set({
      ...validPostPayload(ALICE_UID),
      id: "post_bad",
    })
  );

  // Filtered public list query succeeds; unfiltered query fails
  await assertSucceeds(aliceDb.collection("posts").where("visibility", "==", "PUBLIC").get());
  await assertFails(bobDb.collection("posts").get());

  // Bob likes post (delta +1) and comments
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").update({
      likesCount: 1,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      likesCount: 999,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("comments").doc("c_1").set({
      postId: "post_1",
      authorId: BOB_UID,
      authorName: "Bob",
      authorUsername: "bob_pen",
      body: "Beautiful imagery!",
      createdAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("comments").where("postId", "==", "post_1").get()
  );
});

test("Digital Bookshelf: author creates book & chapters, reader reviews and tracks reading progress", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(3000);

  await assertSucceeds(
    aliceDb.collection("books").doc("book_1").set({
      authorId: ALICE_UID,
      authorName: "Alice Rivera",
      authorUsername: "alice_ink",
      title: "Mga Tula ng Umaga",
      synopsis: "Collection of dawn poems.",
      category: "Filipino Poetry",
      coverKey: "tahanan",
      chapterCount: 1,
      averageRating: 0.0,
      reviewsCount: 0,
      featured: false,
      visibility: "PUBLIC",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("books").doc("book_1").collection("chapters").doc("ch_1").set({
      bookId: "book_1",
      authorId: ALICE_UID,
      chapterNumber: 1,
      title: "Unang Liwanag",
      content: "Gumising ang araw sa lilim ng bundok.",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot add chapters to Alice's book
  await assertFails(
    bobDb.collection("books").doc("book_1").collection("chapters").doc("ch_hack").set({
      bookId: "book_1",
      authorId: BOB_UID,
      chapterNumber: 2,
      title: "Hijack",
      content: "Not allowed",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob leaves a review and tracks reading progress
  await assertSucceeds(
    bobDb.collection("books").doc("book_1").collection("reviews").doc(BOB_UID).set({
      bookId: "book_1",
      userId: BOB_UID,
      reviewerName: "Bob",
      rating: 5,
      comment: "Deeply moving verses.",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("reading_lists").doc("book_1").set({
      userId: BOB_UID,
      bookId: "book_1",
      bookTitle: "Mga Tula ng Umaga",
      authorName: "Alice Rivera",
      listName: "Favorites",
      currentChapterIndex: 1,
      progressPercent: 100,
      updatedAt: now,
    })
  );
});

test("Private messaging: participant isolation and non-participant denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext("eve_intruder").firestore();
  const now = pastDate(2000);

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_1").set({
      participantIds: [ALICE_UID, BOB_UID],
      participantNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      lastMessageText: "Kumusta kaibigan?",
      lastSenderId: ALICE_UID,
      blockedBy: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_1").collection("messages").doc("m_1").set({
      conversationId: "conv_1",
      senderId: ALICE_UID,
      senderName: "Alice",
      participantIds: [ALICE_UID, BOB_UID],
      text: "Kumusta kaibigan?",
      createdAt: now,
    })
  );

  // Bob can query conversations and messages; Eve cannot read conversation, message, unfiltered list, or send message
  await assertSucceeds(bobDb.collection("conversations").where("participantIds", "array-contains", BOB_UID).get());
  await assertSucceeds(
    bobDb.collection("conversations").doc("conv_1").collection("messages").where("participantIds", "array-contains", BOB_UID).get()
  );
  await assertFails(eveDb.collection("conversations").doc("conv_1").get());
  await assertFails(eveDb.collection("conversations").doc("conv_1").collection("messages").get());
  await assertFails(eveDb.collection("conversations").doc("conv_1").collection("messages").doc("m_1").get());
  await assertFails(
    eveDb.collection("conversations").doc("conv_1").collection("messages").doc("m_hack").set({
      conversationId: "conv_1",
      senderId: "eve_intruder",
      senderName: "Eve",
      participantIds: [ALICE_UID, "eve_intruder"],
      text: "Intruding",
      createdAt: now,
    })
  );
});

test("Admin & Email Spoofing Guard: verified admin email succeeds, unverified spoof fails", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "jaysonangeles549@gmail.com",
    email_verified: true,
  }).firestore();
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: "jaysonangeles549@gmail.com",
    email_verified: false,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastDate(2000);

  await assertSucceeds(aliceDb.collection("posts").doc("post_feat").set(validPostPayload(ALICE_UID)));

  // Spoofed unverified email cannot feature posts or create announcements
  await assertFails(
    spoofDb.collection("posts").doc("post_feat").update({ featured: true, updatedAt: pastDate(500) })
  );
  await assertFails(
    spoofDb.collection("announcements").doc("ann_1").set({
      title: "Fake",
      body: "Spoof",
      active: true,
      authorName: "Spoof",
      createdAt: now,
    })
  );

  // Verified founder/publisher admin succeeds
  await assertSucceeds(
    adminDb.collection("posts").doc("post_feat").update({ featured: true, updatedAt: pastDate(500) })
  );
  await assertSucceeds(
    adminDb.collection("announcements").doc("ann_1").set({
      title: "Welcome to ANGELRYN",
      body: "Gawang Pinoy literary community!",
      active: true,
      authorName: "Jayson Angeles AKA JayBenta Digits",
      createdAt: now,
    })
  );
});

test("Developer Profile: admin writes public and private docs, readers view public profile only", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "jaysonangeles549@gmail.com",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastDate(1000);

  await assertSucceeds(
    adminDb.collection("developer_profile").doc("founder").set({
      name: "Jayson Angeles",
      publicIdentity: "Jayson Angeles AKA JayBenta Digits",
      role: "Founder, Creator & Publisher of ANGELRYN",
      brand: "JayBenta Digits",
      origin: "Philippines",
      shortBio: "Founder of ANGELRYN.",
      educationHistory: ["Capo Elementary School", "ISAT – TESDA Diploma in Restaurant Operations Technology"],
      personalIntroduction: "Hello! I'm Jayson Angeles.",
      aboutAngelryn: "Where Words Find Their Way.",
      messageFromFounder: "Keep writing.",
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("developer_profile").doc("founder_private").set({
      birthday: "1998-01-01",
      privateNotes: "Private note",
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("developer_profile").doc("founder").get());
  await assertFails(aliceDb.collection("developer_profile").doc("founder_private").get());
  await assertFails(
    aliceDb.collection("developer_profile").doc("founder").update({
      shortBio: "Tampered",
      updatedAt: now,
    })
  );
});

test("User online presence: owner updates online/activityStatus/lastActiveAt, cross-user & oversized status denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(1000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));

  // Owner updates presence and live mood
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      online: true,
      activityStatus: "Writing a poem ✨",
      lastActiveAt: now,
      updatedAt: now,
    })
  );

  // Oversized activityStatus (> 60 chars) is rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activityStatus: "a".repeat(65),
      updatedAt: now,
    })
  );

  // Cross-user cannot alter Alice's online status
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      online: false,
      updatedAt: now,
    })
  );
});

test("Add Friend: friend_requests & friendships lifecycle and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext("eve_intruder").firestore();
  const now = pastDate(1000);
  const reqId = `${ALICE_UID}_to_${BOB_UID}`;
  const friendshipId = `fr_${ALICE_UID}_${BOB_UID}`;

  await assertSucceeds(
    aliceDb.collection("friend_requests").doc(reqId).set({
      fromUserId: ALICE_UID,
      fromName: "Alice Rivera",
      fromUsername: "alice_ink",
      fromAvatarKey: "quill_navy",
      toUserId: BOB_UID,
      toName: "Bob Writer",
      toUsername: "bob_pen",
      toAvatarKey: "crescent_lavender",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Eve cannot read or accept Alice->Bob request, and Alice cannot self-accept her own outgoing request
  await assertFails(eveDb.collection("friend_requests").doc(reqId).get());
  await assertFails(
    aliceDb.collection("friend_requests").doc(reqId).update({
      status: "ACCEPTED",
      updatedAt: pastDate(500),
    })
  );

  // Bob accepts and creates mutual friendship
  await assertSucceeds(
    bobDb.collection("friend_requests").doc(reqId).update({
      status: "ACCEPTED",
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    bobDb.collection("friendships").doc(friendshipId).set({
      userIds: [ALICE_UID, BOB_UID],
      userNames: { [ALICE_UID]: "Alice Rivera", [BOB_UID]: "Bob Writer" },
      createdAt: now,
    })
  );

  // Participant queries succeed; Eve cannot list or delete
  await assertSucceeds(aliceDb.collection("friendships").where("userIds", "array-contains", ALICE_UID).get());
  await assertFails(eveDb.collection("friendships").doc(friendshipId).get());
  await assertFails(eveDb.collection("friendships").doc(friendshipId).delete());
});

test("Messenger upgrades: typingBy, unreadBy, shared post attachments, and unsend own message", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(2000);

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_up").set({
      participantIds: [ALICE_UID, BOB_UID],
      participantNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      lastMessageText: "",
      lastSenderId: "",
      blockedBy: [],
      unreadBy: [],
      typingBy: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Typing & unread updates succeed for participants
  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_up").update({
      typingBy: [ALICE_UID],
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_up").collection("messages").doc("m_poem").set({
      conversationId: "conv_up",
      senderId: ALICE_UID,
      senderName: "Alice",
      participantIds: [ALICE_UID, BOB_UID],
      text: "Shared a poem with you",
      sharedPostId: "post_1",
      sharedPostTitle: "Tala sa Dilim",
      sharedPostExcerpt: "Sa pagitan ng mga bituin...",
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_up").update({
      lastMessageText: "Shared a poem with you",
      lastSenderId: ALICE_UID,
      unreadBy: [BOB_UID],
      typingBy: [],
      updatedAt: pastDate(500),
    })
  );

  // Bob cannot delete Alice's message; Alice can unsend her own message
  await assertFails(bobDb.collection("conversations").doc("conv_up").collection("messages").doc("m_poem").delete());
  await assertSucceeds(aliceDb.collection("conversations").doc("conv_up").collection("messages").doc("m_poem").delete());
});

test("Non-existent document .get() checks for Add Friend, Messenger, Follow, Review, and Profile succeed without PERMISSION_DENIED", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Brand-new user reading own non-existent profile doc before creation
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  // Checking a missing conversation before getOrCreateConversation sets it
  await assertSucceeds(aliceDb.collection("conversations").doc(`conv_${ALICE_UID}_${BOB_UID}`).get());
  // Checking missing friend request & inverse request & friendship before sending
  await assertSucceeds(aliceDb.collection("friend_requests").doc(`${ALICE_UID}_to_${BOB_UID}`).get());
  await assertSucceeds(aliceDb.collection("friend_requests").doc(`${BOB_UID}_to_${ALICE_UID}`).get());
  await assertSucceeds(aliceDb.collection("friendships").doc(`fr_${ALICE_UID}_${BOB_UID}`).get());
  // Checking missing follow and book review before creation
  await assertSucceeds(aliceDb.collection("follows").doc(`${ALICE_UID}_${BOB_UID}`).get());
  await assertSucceeds(bobDb.collection("books").doc("book_missing").collection("reviews").doc(BOB_UID).get());

  // Cross-user probe of another user's private profile ID must still fail if private or non-existent
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
});

test("Stalking / Viewing another writer's portfolio: filtered PUBLIC query succeeds, unfiltered query fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("posts").doc("post_stalk_1").set(validPostPayload(ALICE_UID)));

  // Matches SocialFeedRepository.observeUserPosts(otherUid)
  await assertSucceeds(
    bobDb.collection("posts").where("authorId", "==", ALICE_UID).where("visibility", "==", "PUBLIC").get()
  );
  // Owner reading all of their own posts succeeds
  await assertSucceeds(
    aliceDb.collection("posts").where("authorId", "==", ALICE_UID).get()
  );
  // Unfiltered authorId query by another user is denied by rules
  await assertFails(
    bobDb.collection("posts").where("authorId", "==", ALICE_UID).get()
  );
});

test("TikTok-style Reels: VIDEO and IMAGE reel posts succeed while invalid mediaType is rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Valid VIDEO reel with extracted duration and thumbnail
  await assertSucceeds(
    aliceDb.collection("posts").doc("reel_vid_1").set({
      ...validPostPayload(ALICE_UID, "VIDEO"),
      mediaType: "VIDEO",
      mediaData: "base64thumb",
      mediaUri: "file:///data/user/0/com.example/files/reels/reel_1.mp4",
      videoDurationSec: 95,
    })
  );

  // Valid spoken-word reel with NONE mediaType
  await assertSucceeds(
    aliceDb.collection("posts").doc("reel_spoken_1").set({
      ...validPostPayload(ALICE_UID, "VIDEO"),
      mediaType: "NONE",
      videoDurationSec: 45,
    })
  );

  // Valid Photo Reel / Image Post
  await assertSucceeds(
    aliceDb.collection("posts").doc("reel_img_1").set({
      ...validPostPayload(ALICE_UID, "VIDEO"),
      mediaType: "IMAGE",
      mediaData: "base64photo",
      videoDurationSec: 30,
    })
  );

  // Invalid legacy mediaType ('SPOKEN_WORD') or excessive duration (>3600) must fail
  await assertFails(
    aliceDb.collection("posts").doc("reel_bad_type").set({
      ...validPostPayload(ALICE_UID, "VIDEO"),
      mediaType: "SPOKEN_WORD",
      videoDurationSec: 45,
    })
  );
  await assertFails(
    aliceDb.collection("posts").doc("reel_bad_duration").set({
      ...validPostPayload(ALICE_UID, "VIDEO"),
      mediaType: "VIDEO",
      videoDurationSec: 9999,
    })
  );
});

test("Live Poetry Stage & 1v1 PK Battle: create, opponent join, verse updates, gifts/cheers, chat, and tamper guards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext("eve_viewer").firestore();
  const now = pastDate(2000);

  const baseRoom = {
    title: "Midnight Makata PK",
    category: "Tagalog Poetry",
    roomType: "PK_BATTLE",
    status: "WAITING_OPPONENT",
    hostId: ALICE_UID,
    hostName: "Alice Rivera",
    hostUsername: "alice_ink",
    hostAvatarKey: "quill_navy",
    hostVerse: "Sa ilalim ng buwan, salita ay sandata.",
    hostScore: 0,
    opponentId: "",
    opponentName: "",
    opponentUsername: "",
    opponentAvatarKey: "crescent_lavender",
    opponentVerse: "",
    opponentScore: 0,
    roundDurationSec: 120,
    battleStartedAtMs: 0,
    battleEndsAtMs: 0,
    viewerCount: 1,
    likesCount: 0,
    winnerSide: "",
    createdAt: now,
    updatedAt: now,
  };

  // Alice hosts open PK Battle
  await assertSucceeds(aliceDb.collection("live_rooms").doc("live_pk_1").set(baseRoom));

  // Host cannot join their own battle as opponent
  await assertFails(
    aliceDb.collection("live_rooms").doc("live_pk_1").update({
      opponentId: ALICE_UID,
      opponentName: "Alice",
      opponentUsername: "alice_ink",
      opponentAvatarKey: "quill_navy",
      opponentVerse: "Self",
      status: "LIVE",
      battleStartedAtMs: 1000,
      battleEndsAtMs: 121000,
      updatedAt: pastDate(1000),
    })
  );

  // Bob joins as Challenger B
  await assertSucceeds(
    bobDb.collection("live_rooms").doc("live_pk_1").update({
      opponentId: BOB_UID,
      opponentName: "Bob Writer",
      opponentUsername: "bob_pen",
      opponentAvatarKey: "crescent_lavender",
      opponentVerse: "Handa na ang tugma ko!",
      status: "LIVE",
      battleStartedAtMs: 1000,
      battleEndsAtMs: 121000,
      updatedAt: pastDate(1000),
    })
  );

  // Bob updates his own live verse; Eve cannot hijack Bob's verse
  await assertSucceeds(
    bobDb.collection("live_rooms").doc("live_pk_1").update({
      opponentVerse: "Bagong saknong sa gitna ng laban!",
      updatedAt: pastDate(800),
    })
  );
  await assertFails(
    eveDb.collection("live_rooms").doc("live_pk_1").update({
      opponentVerse: "Hacked verse",
      updatedAt: pastDate(800),
    })
  );

  // Audience (Eve) sends a Golden Quill (+50) and cheer (+3 likes) to Alice
  await assertSucceeds(
    eveDb.collection("live_rooms").doc("live_pk_1").update({
      hostScore: 50,
      likesCount: 3,
      updatedAt: pastDate(500),
    })
  );

  // Excessive single-action score jump (>100) is denied
  await assertFails(
    eveDb.collection("live_rooms").doc("live_pk_1").update({
      hostScore: 5000,
      updatedAt: pastDate(400),
    })
  );

  // Live chat and gift shoutout work for signed-in users
  await assertSucceeds(
    eveDb.collection("live_rooms").doc("live_pk_1").collection("messages").doc("lm_1").set({
      roomId: "live_pk_1",
      senderId: "eve_viewer",
      senderName: "Eve",
      senderAvatarKey: "starlight_ink",
      messageType: "GIFT",
      targetSide: "HOST",
      text: "Golden Quill sent to Alice!",
      createdAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("live_rooms").doc("live_pk_1").collection("messages").where("roomId", "==", "live_pk_1").get()
  );
});





