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
const CHARLIE_UID = "charlie_user_3";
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
    email: "angelesjayso333@gmail.com",
    email_verified: true,
  }).firestore();
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: "angelesjayso333@gmail.com",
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
    email: "angelesjayso333@gmail.com",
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

  // Invalid legacy mediaType ('SPOKEN_WORD') or excessive duration (>86400) must fail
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
      videoDurationSec: 99999,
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

test("Facebook-style profile details (nickname, gender, location, coverData) update & bounds validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastDate(1000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      nickname: "Binibining Tala",
      gender: "Female",
      location: "Manila, Philippines",
      coverData: "base64coverphoto",
      updatedAt: now,
    })
  );

  // Oversized location (> 80 chars) is rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      location: "x".repeat(90),
      updatedAt: now,
    })
  );
});

test("Posts: PRIVATE visibility creation, owner toggle PUBLIC<->PRIVATE, cross-user isolation, and owner delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(1000);

  // Create a PRIVATE post
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_priv_1").set({
      ...validPostPayload(ALICE_UID),
      visibility: "PRIVATE",
    })
  );

  // Owner can read own PRIVATE post, other users cannot read it
  await assertSucceeds(aliceDb.collection("posts").doc("post_priv_1").get());
  await assertFails(bobDb.collection("posts").doc("post_priv_1").get());

  // Owner toggles visibility to PUBLIC, then Bob can read it
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_priv_1").update({
      visibility: "PUBLIC",
      updatedAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("posts").doc("post_priv_1").get());

  // Non-owner cannot delete Alice's post; owner can delete
  await assertFails(bobDb.collection("posts").doc("post_priv_1").delete());
  await assertSucceeds(aliceDb.collection("posts").doc("post_priv_1").delete());
});

test("Messenger multimedia (IMAGE, VOICE), sender edit, non-sender edit denial, and unsend", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(2000);

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_mv").set({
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

  // Send IMAGE message
  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_mv").collection("messages").doc("m_img").set({
      conversationId: "conv_mv",
      senderId: ALICE_UID,
      senderName: "Alice",
      participantIds: [ALICE_UID, BOB_UID],
      text: "Check this verse card",
      messageType: "IMAGE",
      mediaData: "base64image",
      edited: false,
      createdAt: now,
    })
  );

  // Send VOICE message
  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_mv").collection("messages").doc("m_voice").set({
      conversationId: "conv_mv",
      senderId: ALICE_UID,
      senderName: "Alice",
      participantIds: [ALICE_UID, BOB_UID],
      text: "Voice message (0:08)",
      messageType: "VOICE",
      audioData: "base64audio",
      audioDurationSec: 8,
      edited: false,
      createdAt: now,
    })
  );

  // Sender can edit own message; receiver cannot edit Alice's message
  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_mv").collection("messages").doc("m_img").update({
      text: "Updated photo caption",
      edited: true,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    bobDb.collection("conversations").doc("conv_mv").collection("messages").doc("m_img").update({
      text: "Tampered",
      edited: true,
      updatedAt: pastDate(400),
    })
  );

  // Sender can unsend VOICE message
  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_mv").collection("messages").doc("m_voice").delete()
  );
});

test("Founder Gold Badge & dual founder email permissions vs regular user tampering prevention", async () => {
  const founderPrimaryDb = testEnv.authenticatedContext("founder_primary", {
    email: "angelesjayso333@gmail.com",
    email_verified: true,
  }).firestore();
  const founderAltDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "jaysonangeles549@gmail.com",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const now = pastDate(1000);

  // Regular user cannot self-assign BLUE or GOLD verifiedBadgeTier or anonymousRevealUnlocked on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validProfilePayload(ALICE_UID),
      verifiedBadgeTier: "BLUE",
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validProfilePayload(ALICE_UID),
      verifiedBadgeTier: "GOLD",
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validProfilePayload(ALICE_UID),
      anonymousRevealUnlocked: true,
    })
  );

  // Regular user creates normal profile, cannot escalate badge or disclosure later
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      verifiedBadgeTier: "BLUE",
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      anonymousRevealUnlocked: true,
      updatedAt: now,
    })
  );

  // Primary founder email (angelesjayso333@gmail.com) can create GOLD profile and update payment_config
  await assertSucceeds(
    founderPrimaryDb.collection("users").doc("founder_primary").set({
      ...validProfilePayload("founder_primary", "jaybenta_digits", "Jayson Angeles"),
      verifiedBadgeTier: "GOLD",
    })
  );
  await assertSucceeds(
    founderPrimaryDb.collection("payment_config").doc("official").set({
      gcashQrData: "real_gcash_qr_base64_data",
      gcashAccountName: "Jayson Angeles",
      stapayQrData: "",
      stapayAccountName: "Jayson Angeles",
      instructions: "Pay ₱49 via official QR and upload receipt.",
      feeAmountPhp: 49,
      updatedAt: now,
    })
  );

  // Unrelated email (jaysonangeles549@gmail.com) MUST NOT have admin permissions
  await assertFails(
    founderAltDb.collection("payment_config").doc("official").update({
      stapayQrData: "real_stapay_qr_base64_data",
      stapayAccountName: "Jayson Angeles StaPay",
      instructions: "Updated instructions",
      feeAmountPhp: 49,
      updatedAt: pastDate(500),
    })
  );
  // Founder (angelesjayso333@gmail.com) updates StaPay config
  await assertSucceeds(
    founderPrimaryDb.collection("payment_config").doc("official").update({
      stapayQrData: "real_stapay_qr_base64_data",
      stapayAccountName: "Jayson Angeles StaPay",
      instructions: "Updated instructions",
      feeAmountPhp: 49,
      updatedAt: pastDate(500),
    })
  );

  // Non-admin user can read payment_config/official, cannot list or write it
  await assertSucceeds(bobDb.collection("payment_config").doc("official").get());
  await assertFails(bobDb.collection("payment_config").get());
  await assertFails(
    bobDb.collection("payment_config").doc("official").update({
      gcashQrData: "attacker_qr",
      instructions: "Send money to me",
      feeAmountPhp: 49,
      updatedAt: pastDate(400),
    })
  );
});

test("Paid ₱49 Verification Requests: duplicate guard, manual founder review, separate Blue Badge & Reveal unlocks", async () => {
  const founderDb = testEnv.authenticatedContext("founder_primary", {
    email: "angelesjayso333@gmail.com",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(2000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));

  // Regular user cannot self-unlock blueBadgeEligible
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      blueBadgeEligible: true,
      updatedAt: pastDate(1800),
    })
  );

  // Unrecognized user (not yet kilala / not unlocked by Founder) CANNOT buy/submit BLUE_BADGE yet
  await assertFails(
    aliceDb.collection("verification_requests").doc(`${ALICE_UID}_BLUE_BADGE`).set({
      userId: ALICE_UID,
      username: "alice_ink",
      displayName: "Alice Rivera",
      featureType: "BLUE_BADGE",
      amountPhp: 49,
      paymentMethod: "GCASH",
      transactionReference: "GC123456789",
      proofImageData: "base64receiptimage_valid_payload_12345",
      status: "PENDING",
      adminNote: "",
      reviewedBy: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Verification request creation is locked while payment system is disabled
  await assertFails(
    aliceDb.collection("verification_requests").doc(`${ALICE_UID}_ANON_IDENTITY_REVEAL`).set({
      userId: ALICE_UID,
      username: "alice_ink",
      displayName: "Alice Rivera",
      featureType: "ANON_IDENTITY_REVEAL",
      amountPhp: 49,
      paymentMethod: "GCASH",
      transactionReference: "GC000111222",
      proofImageData: "base64receiptimage_reveal_payload_12345",
      status: "PENDING",
      adminNote: "",
      reviewedBy: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Founder recognizes Alice and unlocks Blue Badge access for her
  await assertSucceeds(
    founderDb.collection("users").doc(ALICE_UID).update({
      blueBadgeEligible: true,
      updatedAt: pastDate(1700),
    })
  );

  // Non-deterministic ID & create remain blocked while payments are locked
  await assertFails(
    aliceDb.collection("verification_requests").doc("random_dup_id").set({
      userId: ALICE_UID,
      username: "alice_ink",
      displayName: "Alice Rivera",
      featureType: "BLUE_BADGE",
      amountPhp: 49,
      paymentMethod: "GCASH",
      transactionReference: "GC123456789",
      proofImageData: "base64receiptimage_valid_payload_12345",
      status: "PENDING",
      adminNote: "",
      reviewedBy: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // User cannot self-approve
  await assertFails(
    aliceDb.collection("verification_requests").doc(`${ALICE_UID}_BLUE_BADGE`).set({
      userId: ALICE_UID,
      username: "alice_ink",
      displayName: "Alice Rivera",
      featureType: "BLUE_BADGE",
      amountPhp: 49,
      paymentMethod: "GCASH",
      transactionReference: "GC123456789",
      proofImageData: "base64receiptimage_valid_payload_12345",
      status: "APPROVED",
      adminNote: "",
      reviewedBy: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Seed historical request so Founder review and read-isolation can be verified
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("verification_requests").doc(`${ALICE_UID}_BLUE_BADGE`).set({
      userId: ALICE_UID,
      username: "alice_ink",
      displayName: "Alice Rivera",
      featureType: "BLUE_BADGE",
      amountPhp: 49,
      paymentMethod: "GCASH",
      transactionReference: "GC123456789",
      proofImageData: "base64receiptimage_valid_payload_12345",
      status: "PENDING",
      adminNote: "",
      reviewedBy: "",
      createdAt: now,
      updatedAt: now,
    });
  });

  // Owner can read own request; non-owner cannot read; owner cannot tamper
  await assertSucceeds(aliceDb.collection("verification_requests").doc(`${ALICE_UID}_BLUE_BADGE`).get());
  await assertFails(
    aliceDb.collection("verification_requests").doc(`${ALICE_UID}_BLUE_BADGE`).update({
      paymentMethod: "STAPAY",
      transactionReference: "SP999",
      proofImageData: "base64receiptimage_new_payload_12345",
      status: "PENDING",
      adminNote: "",
      reviewedBy: "",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(bobDb.collection("verification_requests").doc(`${ALICE_UID}_BLUE_BADGE`).get());

  // Founder rejects then approves historical verification request
  await assertSucceeds(
    founderDb.collection("verification_requests").doc(`${ALICE_UID}_BLUE_BADGE`).update({
      status: "REJECTED",
      adminNote: "Blurry screenshot",
      reviewedBy: "founder_primary",
      reviewedAt: pastDate(900),
      updatedAt: pastDate(900),
    })
  );
  await assertSucceeds(
    founderDb.collection("verification_requests").doc(`${ALICE_UID}_BLUE_BADGE`).update({
      status: "APPROVED",
      adminNote: "Verified GCash ref",
      reviewedBy: "founder_primary",
      reviewedAt: pastDate(700),
      updatedAt: pastDate(700),
    })
  );

  // Founder grants Blue Badge on user doc, keeps anonymousRevealUnlocked untouched (separate ₱49 feature)
  await assertSucceeds(
    founderDb.collection("users").doc(ALICE_UID).update({
      verifiedBadgeTier: "BLUE",
      updatedAt: pastDate(600),
    })
  );
});

test("Anonymous NGL Messaging: privacy isolation, strict no-secret-identity guard, consented reveal, and ANONYMOUS_MESSAGE notifications", async () => {
  const founderDb = testEnv.authenticatedContext("founder_primary", {
    email: "angelesjayso333@gmail.com",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(2000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).set(validProfilePayload(BOB_UID, "bob_ink", "Bob Santos")));

  // Strictly anonymous message MUST NOT secretly attach revealedSenderId or revealedSenderName
  await assertFails(
    bobDb.collection("anonymous_messages").doc("ngl_bad_secret").set({
      recipientId: ALICE_UID,
      recipientUsername: "alice_ink",
      recipientName: "Alice Rivera",
      promptQuestion: "Send me an anonymous verse",
      messageText: "Secretly tracking sender fails",
      blocked: false,
      repliedText: "",
      isSharedAsPost: false,
      senderConsentedReveal: false,
      identityRevealed: false,
      revealedSenderId: BOB_UID,
      revealedSenderName: "Bob Santos",
      revealedSenderUsername: "bob_ink",
      revealedSenderAvatarKey: "quill_navy",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Strictly anonymous message succeeds with empty revealed fields
  await assertSucceeds(
    bobDb.collection("anonymous_messages").doc("ngl_strict_1").set({
      recipientId: ALICE_UID,
      recipientUsername: "alice_ink",
      recipientName: "Alice Rivera",
      promptQuestion: "Send me an anonymous verse",
      messageText: "Your midnight verses healed me.",
      blocked: false,
      repliedText: "",
      isSharedAsPost: false,
      senderConsentedReveal: false,
      identityRevealed: false,
      revealedSenderId: "",
      revealedSenderName: "",
      revealedSenderUsername: "",
      revealedSenderAvatarKey: "quill_navy",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Consented message from Bob to Alice
  await assertSucceeds(
    bobDb.collection("anonymous_messages").doc("ngl_consented_2").set({
      recipientId: ALICE_UID,
      recipientUsername: "alice_ink",
      recipientName: "Alice Rivera",
      promptQuestion: "Send me an anonymous verse",
      messageText: "Loved your poetry reading!",
      blocked: false,
      repliedText: "",
      isSharedAsPost: false,
      senderConsentedReveal: true,
      identityRevealed: false,
      revealedSenderId: BOB_UID,
      revealedSenderName: "Bob Santos",
      revealedSenderUsername: "bob_ink",
      revealedSenderAvatarKey: "quill_navy",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Sender Bob cannot read Alice's NGL inbox or edit/delete
  await assertFails(bobDb.collection("anonymous_messages").doc("ngl_strict_1").get());
  await assertFails(bobDb.collection("anonymous_messages").where("recipientId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("anonymous_messages").doc("ngl_strict_1").delete());

  // Alice can reply & block her inbox messages, and report ANON_MESSAGE
  await assertSucceeds(
    aliceDb.collection("anonymous_messages").doc("ngl_strict_1").update({
      repliedText: "Thank you for reading with an open heart.",
      repliedAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_ngl_1").set({
      reporterId: ALICE_UID,
      targetType: "ANON_MESSAGE",
      targetId: "ngl_strict_1",
      targetOwnerId: "",
      reason: "Testing NGL message report flow",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice cannot reveal strict anonymous message even if disclosure was unlocked, nor reveal consented before paying
  await assertFails(
    aliceDb.collection("anonymous_messages").doc("ngl_consented_2").update({
      identityRevealed: true,
      updatedAt: pastDate(900),
    })
  );

  // Founder unlocks Alice's ₱49 Anonymous Identity Disclosure
  await assertSucceeds(
    founderDb.collection("users").doc(ALICE_UID).update({
      anonymousRevealUnlocked: true,
      updatedAt: pastDate(800),
    })
  );

  // Still cannot reveal strict anonymous message without sender consent
  await assertFails(
    aliceDb.collection("anonymous_messages").doc("ngl_strict_1").update({
      identityRevealed: true,
      updatedAt: pastDate(700),
    })
  );

  // Can reveal consented message now that both sender consented AND recipient unlocked ₱49 disclosure
  await assertSucceeds(
    aliceDb.collection("anonymous_messages").doc("ngl_consented_2").update({
      identityRevealed: true,
      updatedAt: pastDate(600),
    })
  );

  // Anonymous NGL notification with secondaryTargetId & comment notification succeed; spoofed actorAvatarData on ANONYMOUS_MESSAGE fails
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n_anon_bad").set({
      recipientId: ALICE_UID,
      actorId: "anonymous",
      actorName: "Anonymous Whisper",
      actorUsername: "anonymous",
      actorAvatarKey: "anonymous",
      actorAvatarData: "leaked_avatar",
      type: "ANONYMOUS_MESSAGE",
      message: "New anonymous note",
      targetId: "ngl_strict_1",
      readStatus: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n_anon_ok").set({
      recipientId: ALICE_UID,
      actorId: "anonymous",
      actorName: "Anonymous Whisper",
      actorUsername: "anonymous",
      actorAvatarKey: "anonymous",
      type: "ANONYMOUS_MESSAGE",
      message: "New anonymous NGL note!",
      targetId: "ngl_strict_1",
      readStatus: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n_comment_ok").set({
      recipientId: ALICE_UID,
      actorId: BOB_UID,
      actorName: "Bob Santos",
      actorUsername: "bob_ink",
      actorAvatarKey: "quill_navy",
      type: "COMMENT",
      message: "Bob commented on your poem.",
      targetId: "post_1",
      secondaryTargetId: "comment_1",
      readStatus: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Group Chats, Invite-Code Joining, Polls (Duplicate Vote Guard), Creative Studio Features, and Message-to-Poem Permission", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(2000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).set(validProfilePayload(BOB_UID, "bob_ink", "Bob Santos")));

  // Alice creates a Group Circle
  await assertSucceeds(
    aliceDb.collection("conversations").doc("grp_1").set({
      conversationType: "GROUP",
      participantIds: [ALICE_UID],
      participantNames: { [ALICE_UID]: "Alice Rivera" },
      lastMessageText: "Group created",
      lastSenderId: ALICE_UID,
      blockedBy: [],
      unreadBy: [],
      typingBy: [],
      pinnedBy: [],
      archivedBy: [],
      mutedBy: [],
      groupName: "Midnight Poets Circle",
      groupDescription: "Tagalog & English verse workshop",
      groupAnnouncement: "",
      inviteCode: "ANG-7788",
      createdBy: ALICE_UID,
      adminIds: [ALICE_UID],
      moderatorIds: [],
      featuredGroup: false,
      pinnedMessageId: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Regular user cannot set featuredGroup = true
  await assertFails(
    aliceDb.collection("conversations").doc("grp_1").update({
      featuredGroup: true,
      updatedAt: pastDate(1500),
    })
  );

  // Bob joins via shareable invite code (only participantIds, participantNames, updatedAt)
  await assertSucceeds(
    bobDb.collection("conversations").doc("grp_1").update({
      participantIds: [ALICE_UID, BOB_UID],
      participantNames: { [ALICE_UID]: "Alice Rivera", [BOB_UID]: "Bob Santos" },
      updatedAt: pastDate(1400),
    })
  );

  // Group Poll: create, Bob votes once (succeeds), Bob tries voting second time (fails!)
  await assertSucceeds(
    aliceDb.collection("conversations").doc("grp_1").collection("polls").doc("poll_1").set({
      conversationId: "grp_1",
      creatorId: ALICE_UID,
      creatorName: "Alice Rivera",
      question: "Theme for tonight's Poetry Together?",
      options: ["Moonlight", "Ocean"],
      allowMultiple: false,
      isAnonymous: false,
      closesAtMs: Date.now() + 86400000,
      closed: false,
      votesByUser: {},
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("conversations").doc("grp_1").collection("polls").doc("poll_1").update({
      votesByUser: { [BOB_UID]: [0] },
      updatedAt: pastDate(1200),
    })
  );
  await assertFails(
    bobDb.collection("conversations").doc("grp_1").collection("polls").doc("poll_1").update({
      votesByUser: { [BOB_UID]: [1] },
      updatedAt: pastDate(1100),
    })
  );

  // Collaborative Poem, QOTD, Reading Room, Group Event, and Message-to-Poem permission flow
  await assertSucceeds(
    bobDb.collection("conversations").doc("grp_1").collection("collab_poems").doc("cp_1").set({
      conversationId: "grp_1",
      title: "Stars Over Manila",
      theme: "Filipino Poetry",
      creatorId: BOB_UID,
      creatorName: "Bob Santos",
      stanzas: [{ id: "st_1", authorId: BOB_UID, authorName: "Bob Santos", lines: "Sa ilalim ng buwan...", createdAtMs: Date.now() }],
      completed: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("conversations").doc("grp_1").collection("daily_questions").doc("qotd_1").set({
      conversationId: "grp_1",
      authorId: ALICE_UID,
      authorName: "Alice Rivera",
      question: "What line stays with you today?",
      responses: [],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("conversations").doc("grp_1").collection("reading_room").doc("rr_1").set({
      conversationId: "grp_1",
      sharedById: BOB_UID,
      sharedByName: "Bob Santos",
      itemType: "POEM",
      refId: "post_1",
      title: "Tala sa Dilim",
      authorName: "Alice Rivera",
      excerpt: "Sa pagitan ng mga bituin...",
      currentReaderCount: 1,
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("conversations").doc("grp_1").collection("events").doc("ev_1").set({
      conversationId: "grp_1",
      creatorId: ALICE_UID,
      creatorName: "Alice Rivera",
      title: "Open Mic Verse Night",
      description: "Share two original stanzas live",
      eventType: "Poetry Session",
      scheduledAtLabel: "Sat 8:00 PM",
      attendeeIds: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice requests permission to turn Bob's message into a poem; Bob approves
  await assertSucceeds(
    aliceDb.collection("conversations").doc("grp_1").collection("poem_requests").doc("pr_1").set({
      conversationId: "grp_1",
      messageId: "msg_1",
      messageText: "Rain writes sonnets on my tin roof.",
      authorId: BOB_UID,
      authorName: "Bob Santos",
      requesterId: ALICE_UID,
      requesterName: "Alice Rivera",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );
  // Alice cannot approve her own request
  await assertFails(
    aliceDb.collection("conversations").doc("grp_1").collection("poem_requests").doc("pr_1").update({
      status: "APPROVED",
      updatedAt: pastDate(1000),
    })
  );
  // Author Bob can approve
  await assertSucceeds(
    bobDb.collection("conversations").doc("grp_1").collection("poem_requests").doc("pr_1").update({
      status: "APPROVED",
      updatedAt: pastDate(900),
    })
  );
});

test("Founder Exclusive Control Panel: free Blue Badge grant/revoke, nominations, featuring users & groups, and NGL safety moderation", async () => {
  const founderDb = testEnv.authenticatedContext("founder_primary", {
    email: "angelesjayso333@gmail.com",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(2000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).set(validProfilePayload(BOB_UID, "bob_ink", "Bob Santos")));

  // Regular user cannot nominate/feature/restrict/grant badges
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({
      verifiedBadgeTier: "BLUE",
      featured: true,
      nominatedTitle: "Makata Laureate",
      restricted: true,
      updatedAt: pastDate(1500),
    })
  );

  // Exclusive Founder can grant free Blue Badge, nominate, feature, restrict, and revoke
  await assertSucceeds(
    founderDb.collection("users").doc(BOB_UID).update({
      verifiedBadgeTier: "BLUE",
      featured: true,
      nominatedTitle: "Makata Laureate",
      restricted: true,
      updatedAt: pastDate(1400),
    })
  );
  await assertSucceeds(
    founderDb.collection("users").doc(BOB_UID).update({
      verifiedBadgeTier: "NONE",
      updatedAt: pastDate(1300),
    })
  );

  // Founder can moderate anonymous message content without revealing sender
  await assertSucceeds(
    bobDb.collection("anonymous_messages").doc("ngl_mod_1").set({
      recipientId: ALICE_UID,
      recipientUsername: "alice_ink",
      recipientName: "Alice Rivera",
      promptQuestion: "Send me an anonymous verse",
      messageText: "Reported test message",
      blocked: false,
      moderationStatus: "ACTIVE",
      adminSafetyNote: "",
      safetyDigest: "1234abcd5678ef90",
      repliedText: "",
      isSharedAsPost: false,
      senderConsentedReveal: false,
      identityRevealed: false,
      revealedSenderId: "",
      revealedSenderName: "",
      revealedSenderUsername: "",
      revealedSenderAvatarKey: "quill_navy",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    founderDb.collection("anonymous_messages").doc("ngl_mod_1").update({
      moderationStatus: "REMOVED",
      blocked: true,
      adminSafetyNote: "Removed under anti-harassment policy.",
      updatedAt: pastDate(1100),
    })
  );
});

test("Anonymous Safety Audit (Founder-only), Angel-Verified Separate Help Tickets, and Dual HELP_SUPPORT Notifications", async () => {
  const founderDb = testEnv.authenticatedContext("founder_primary", {
    email: "angelesjayso333@gmail.com",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(2000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).set(validProfilePayload(BOB_UID, "bob_ink", "Bob Santos")));

  // Bob sends anonymous NGL message with optional Urgent Help escalation
  await assertSucceeds(
    bobDb.collection("anonymous_messages").doc("ngl_help_1").set({
      recipientId: ALICE_UID,
      recipientUsername: "alice_ink",
      recipientName: "Alice Rivera",
      promptQuestion: "Send me an anonymous verse",
      messageText: "Someone has been harassing me, please help.",
      blocked: false,
      moderationStatus: "ACTIVE",
      adminSafetyNote: "",
      safetyDigest: "abcdef1234567890",
      needsHelp: true,
      angelVerified: true,
      angelHelpSummary: "User reports ongoing harassment and requests Founder support.",
      helpTicketId: "help_bob_1",
      repliedText: "",
      isSharedAsPost: false,
      senderConsentedReveal: false,
      identityRevealed: false,
      revealedSenderId: "",
      revealedSenderName: "",
      revealedSenderUsername: "",
      revealedSenderAvatarKey: "quill_navy",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Write safety_audit record for Founder-only lookup
  await assertSucceeds(
    bobDb.collection("anonymous_messages").doc("ngl_help_1").collection("safety_audit").doc("sender_ref").set({
      messageId: "ngl_help_1",
      senderId: BOB_UID,
      senderName: "Bob Santos",
      senderUsername: "bob_ink",
      senderAvatarKey: "quill_navy",
      needsHelp: true,
      angelVerified: true,
      angelSummary: "User reports ongoing harassment and requests Founder support.",
      createdAt: now,
    })
  );

  // CRITICAL: Recipient (Alice) AND sender (Bob) CANNOT read safety_audit; ONLY Founder can!
  await assertFails(
    aliceDb.collection("anonymous_messages").doc("ngl_help_1").collection("safety_audit").doc("sender_ref").get()
  );
  await assertFails(
    bobDb.collection("anonymous_messages").doc("ngl_help_1").collection("safety_audit").doc("sender_ref").get()
  );
  await assertFails(aliceDb.collectionGroup("safety_audit").get());
  await assertSucceeds(
    founderDb.collection("anonymous_messages").doc("ngl_help_1").collection("safety_audit").doc("sender_ref").get()
  );
  await assertSucceeds(founderDb.collectionGroup("safety_audit").get());

  // Separate Help Ticket (Angel-verified) created by Bob, isolated from Alice
  await assertSucceeds(
    bobDb.collection("help_tickets").doc("help_bob_1").set({
      requesterId: BOB_UID,
      requesterName: "Bob Santos",
      requesterUsername: "bob_ink",
      requesterAvatarKey: "quill_navy",
      sourceType: "SETTINGS_HELP",
      relatedAnonMessageId: "",
      subject: "Account & Safety Support",
      initialConcern: "Please help me check a suspicious message.",
      category: "SAFETY_URGENT",
      urgency: "HIGH",
      angelVerified: true,
      angelReply: "Verified by Angel. I have prepared your concern for Founder Jayson Angeles.",
      angelSummary: "User requests safety review.",
      status: "VERIFIED_FOR_FOUNDER",
      lastMessageText: "Please help me check a suspicious message.",
      lastSenderId: BOB_UID,
      unreadByFounder: true,
      unreadByUser: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Unverified help ticket (angelVerified: false) is rejected
  await assertFails(
    bobDb.collection("help_tickets").doc("help_unverified").set({
      requesterId: BOB_UID,
      requesterName: "Bob Santos",
      requesterUsername: "bob_ink",
      requesterAvatarKey: "quill_navy",
      sourceType: "SETTINGS_HELP",
      relatedAnonMessageId: "",
      subject: "Unverified",
      initialConcern: "Bypass test",
      category: "GENERAL_INQUIRY",
      urgency: "NORMAL",
      angelVerified: false,
      angelReply: "",
      angelSummary: "",
      status: "VERIFIED_FOR_FOUNDER",
      lastMessageText: "Bypass test",
      lastSenderId: BOB_UID,
      unreadByFounder: true,
      unreadByUser: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice cannot read Bob's help ticket; Founder can list and reply
  await assertFails(aliceDb.collection("help_tickets").doc("help_bob_1").get());
  await assertSucceeds(founderDb.collection("help_tickets").get());
  await assertSucceeds(
    founderDb.collection("help_tickets").doc("help_bob_1").update({
      status: "IN_PROGRESS",
      lastMessageText: "Founder is checking this now.",
      lastSenderId: "founder_primary",
      unreadByFounder: false,
      unreadByUser: true,
      updatedAt: pastDate(1000),
    })
  );

  // Help messages: Bob writes USER & ANGEL_AI messages, Founder writes FOUNDER message, Alice cannot write or read
  await assertSucceeds(
    bobDb.collection("help_tickets").doc("help_bob_1").collection("messages").doc("hm_1").set({
      ticketId: "help_bob_1",
      requesterId: BOB_UID,
      senderId: BOB_UID,
      senderName: "Bob Santos",
      senderRole: "USER",
      text: "Please help me check a suspicious message.",
      createdAt: now,
    })
  );
  await assertFails(
    bobDb.collection("help_tickets").doc("help_bob_1").collection("messages").doc("hm_spoof_founder").set({
      ticketId: "help_bob_1",
      requesterId: BOB_UID,
      senderId: BOB_UID,
      senderName: "Fake Founder",
      senderRole: "FOUNDER",
      text: "Spoofing founder",
      createdAt: now,
    })
  );
  await assertSucceeds(
    founderDb.collection("help_tickets").doc("help_bob_1").collection("messages").doc("hm_2").set({
      ticketId: "help_bob_1",
      requesterId: BOB_UID,
      senderId: "founder_primary",
      senderName: "Jayson Angeles",
      senderRole: "FOUNDER",
      text: "Hi Bob, I'm on it now.",
      createdAt: pastDate(900),
    })
  );
  await assertFails(aliceDb.collection("help_tickets").doc("help_bob_1").collection("messages").get());

  // HELP_SUPPORT notification to Founder succeeds via AI Assistant (Angel) or user actorId
  await assertSucceeds(
    bobDb.collection("users").doc("founder_primary").collection("notifications").doc("n_help_1").set({
      recipientId: "founder_primary",
      actorId: "angel_assistant",
      actorName: "AI Assistant (Angel)",
      actorUsername: "angel_support",
      actorAvatarKey: "sampaguita_gold",
      type: "HELP_SUPPORT",
      message: "Angel-verified Help Request from Bob Santos: Safety urgent.",
      targetId: "help_bob_1",
      secondaryTargetId: "HIGH",
      readStatus: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Upgraded Digital Bookshelf: PDF/EPUB upload, coverData, metadata, copyrightConfirmed validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(3000);

  await assertSucceeds(
    aliceDb.collection("books").doc("book_pdf_1").set({
      authorId: ALICE_UID,
      authorName: "Alice Rivera",
      authorUsername: "alice_ink",
      title: "Liwanag ng Makata (Digital Edition)",
      synopsis: "Original anthology formatted as a PDF digital edition.",
      category: "Filipino Poetry",
      coverKey: "moonlight",
      coverData: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      language: "Tagalog",
      genre: "Anthology",
      publicationDate: "2026-12-17",
      readingCategory: "Tagalog Poetry",
      fileType: "PDF",
      fileName: "liwanag_ng_makata.pdf",
      fileData: "JVBERi0xLjQK...",
      previewText: "Kabanata I: Sa ilalim ng mga tala...",
      copyrightConfirmed: true,
      chapterCount: 1,
      averageRating: 0.0,
      reviewsCount: 0,
      featured: false,
      visibility: "PUBLIC",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject invalid fileType
  await assertFails(
    aliceDb.collection("books").doc("book_bad_type").set({
      authorId: ALICE_UID,
      authorName: "Alice Rivera",
      authorUsername: "alice_ink",
      title: "Bad File Type",
      synopsis: "Testing invalid fileType.",
      category: "Filipino Poetry",
      coverKey: "moonlight",
      fileType: "EXE",
      chapterCount: 1,
      averageRating: 0.0,
      reviewsCount: 0,
      featured: false,
      visibility: "PUBLIC",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user cannot alter metadata/fileData on Alice's book
  await assertFails(
    bobDb.collection("books").doc("book_pdf_1").update({
      language: "Hijacked",
      updatedAt: pastDate(1000),
    })
  );
});

test("Blue Check Badge Recognition Gate: Founder payment_config rules, auto-unlock milestones, and open/locked toggle", async () => {
  const founderDb = testEnv.authenticatedContext("founder_primary", {
    email: "angelesjayso333@gmail.com",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(2000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).set(validProfilePayload(BOB_UID, "bob_ink", "Bob Santos")));

  // Founder configures strict lock with autoUnlockRecognizedWriters enabled (featured/nominated OR >= 50 followers & >= 10 poems)
  await assertSucceeds(
    founderDb.collection("payment_config").doc("official").set({
      instructions: "Pay ₱49 via official GCash/StaPay QR.",
      feeAmountPhp: 49,
      blueBadgeRequireFounderUnlock: true,
      autoUnlockRecognizedWriters: true,
      minFollowersForBlueBadge: 25,
      minPoemsForBlueBadge: 5,
      blueBadgeLockReason: "Hindi pa kilala ang account mo. Kailangan munang makilala o ma-approve ng Founder.",
      updatedAt: now,
    })
  );

  // Regular user cannot update payment_config gate
  await assertFails(
    aliceDb.collection("payment_config").doc("official").update({
      blueBadgeRequireFounderUnlock: false,
      updatedAt: pastDate(1500),
    })
  );

  // Bob is featured/nominated by Founder, while new verification_requests creates remain locked
  await assertSucceeds(
    founderDb.collection("users").doc(BOB_UID).update({
      featured: true,
      nominatedTitle: "Rising Makata",
      updatedAt: pastDate(1400),
    })
  );
  await assertFails(
    bobDb.collection("verification_requests").doc(`${BOB_UID}_BLUE_BADGE`).set({
      userId: BOB_UID,
      username: "bob_ink",
      displayName: "Bob Santos",
      featureType: "BLUE_BADGE",
      amountPhp: 49,
      paymentMethod: "GCASH",
      transactionReference: "GC777888999",
      proofImageData: "base64receiptimage_bob_recognized_12345",
      status: "PENDING",
      adminNote: "",
      reviewedBy: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice is NOT featured/nominated/unlocked and has 0 followers -> blocked
  await assertFails(
    aliceDb.collection("verification_requests").doc(`${ALICE_UID}_BLUE_BADGE`).set({
      userId: ALICE_UID,
      username: "alice_ink",
      displayName: "Alice Rivera",
      featureType: "BLUE_BADGE",
      amountPhp: 49,
      paymentMethod: "GCASH",
      transactionReference: "GC111222333",
      proofImageData: "base64receiptimage_alice_blocked_12345",
      status: "PENDING",
      adminNote: "",
      reviewedBy: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Founder can toggle blueBadgeRequireFounderUnlock on payment_config while payments lock remains active
  await assertSucceeds(
    founderDb.collection("payment_config").doc("official").update({
      blueBadgeRequireFounderUnlock: false,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(aliceDb.collection("payment_config").doc("official").get());
});

test("Private account security hashes are owner-only and /usernames enforces uniqueness", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(5000);

  // Alice writes PBKDF2-hashed security fields into her owner-only private doc
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("account").set({
      userId: ALICE_UID,
      email: "alice@example.com",
      blockedUserIds: [],
      birthYear: 1998,
      securityConfigured: true,
      securityMethod: "PIN",
      pinHash: "a".repeat(64),
      pinSalt: "b".repeat(32),
      failedAttempts: 0,
      lockoutUntilMs: 0,
      registrationCompleted: true,
      securityUpdatedAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read or overwrite Alice's private security doc
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("private").doc("account").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("private").doc("account").update({
      failedAttempts: 0,
      updatedAt: now,
    })
  );

  // Raw/invalid securityMethod rejected
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).collection("private").doc("account").set({
      userId: BOB_UID,
      email: "bob@example.com",
      blockedUserIds: [],
      securityMethod: "PLAINTEXT",
      updatedAt: now,
    })
  );

  // Username reservation works for owner, blocks hijacking by another user
  await assertSucceeds(
    aliceDb.collection("usernames").doc("alice_ink").set({
      username: "alice_ink",
      userId: ALICE_UID,
      createdAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("usernames").doc("alice_ink").get());
  await assertFails(
    bobDb.collection("usernames").doc("alice_ink").set({
      username: "alice_ink",
      userId: BOB_UID,
      createdAt: now,
    })
  );
  await assertFails(bobDb.collection("usernames").doc("alice_ink").delete());
  await assertSucceeds(aliceDb.collection("usernames").doc("alice_ink").delete());
});

test("ANGEL AI native chat: strict per-user isolation (even Founder denied private chats) and Founder-only controls/stats/errors", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const founderDb = testEnv.authenticatedContext("founder_primary", {
    email: "angelesjayso333@gmail.com",
    email_verified: true,
  }).firestore();
  const now = pastDate(2000);
  const dateKey = "2026-12-19";

  // Owner writes private Angel AI meta, thread, message, and usage
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_chat").doc("meta").set({
      userId: ALICE_UID,
      conversationId: `angel_ai_${ALICE_UID}`,
      activeThreadId: "default",
      lastMessagePreview: "Kumusta Angel!",
      lastSenderRole: "USER",
      hasUnread: false,
      messageCount: 1,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_chat").doc("meta").collection("threads").doc("default").set({
      userId: ALICE_UID,
      title: "Kumusta Angel!",
      lastMessagePreview: "Kumusta Angel!",
      messageCount: 1,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_chat").doc("meta").collection("messages").doc("msg_1").set({
      userId: ALICE_UID,
      threadId: "default",
      role: "USER",
      text: "Kumusta Angel!",
      modelUsed: "",
      isError: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_usage").doc(dateKey).set({
      userId: ALICE_UID,
      dateKey,
      messageCount: 1,
      errorCount: 0,
      updatedAt: now,
    })
  );

  // Owner can list their own threads & messages (matches real app queries!) and hide from inbox
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_chat").doc("meta").collection("threads").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_chat").doc("meta").collection("messages")
      .where("threadId", "==", "default").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_chat").doc("meta").update({
      hiddenFromInbox: true,
      updatedAt: pastDate(500),
    })
  );

  // Another user AND even the Founder CANNOT read/write/list Alice's private AI chat
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("ai_chat").doc("meta").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("ai_chat").doc("meta").collection("threads").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("ai_chat").doc("meta").collection("messages").where("threadId", "==", "default").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("ai_chat").doc("meta").collection("messages").doc("msg_1").get());
  await assertFails(founderDb.collection("users").doc(ALICE_UID).collection("ai_chat").doc("meta").get());
  await assertFails(founderDb.collection("users").doc(ALICE_UID).collection("ai_chat").doc("meta").collection("threads").doc("default").get());
  await assertFails(founderDb.collection("users").doc(ALICE_UID).collection("ai_chat").doc("meta").collection("messages").doc("msg_1").get());
  await assertFails(founderDb.collection("users").doc(ALICE_UID).collection("ai_usage").doc(dateKey).get());

  // Founder configures official ANGEL AI settings; signed-in user can read doc only
  await assertSucceeds(
    founderDb.collection("angel_ai_config").doc("official").set({
      enabled: true,
      availabilityStatus: "ONLINE",
      availabilityNotice: "",
      personalityPreset: "FRIENDLY",
      systemInstruction: "Be warm and natural.",
      dailyMessageLimit: 0,
      maxHistoryTurns: 16,
      maxOutputTokens: 1024,
      welcomeMessage: "Hi! Ako si ANGEL AI.",
      updatedBy: "founder_primary",
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("angel_ai_config").doc("official").get());
  await assertFails(aliceDb.collection("angel_ai_config").get());
  await assertFails(
    aliceDb.collection("angel_ai_config").doc("official").update({
      enabled: false,
      updatedAt: pastDate(500),
    })
  );

  // Aggregated stats: users can increment with no private text, cannot read; Founder can read/list
  await assertSucceeds(
    aliceDb.collection("angel_ai_stats").doc(dateKey).set({
      dateKey,
      totalMessages: 1,
      totalRegenerations: 0,
      totalErrors: 0,
      lastErrorType: "",
      updatedAt: now,
    })
  );
  await assertFails(aliceDb.collection("angel_ai_stats").doc(dateKey).get());
  await assertFails(
    aliceDb.collection("angel_ai_stats").doc(dateKey).update({
      totalMessages: 2,
      privatePrompt: "should fail",
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(founderDb.collection("angel_ai_stats").get());

  // Sanitized error logs: users can create sanitized entry, cannot read; Founder can read/delete
  await assertSucceeds(
    aliceDb.collection("angel_ai_errors").doc("err_1").set({
      errorType: "TIMEOUT",
      modelName: "gemini-4-hydrogen",
      sanitizedMessage: "Model response timed out.",
      dateKey,
      createdAt: now,
    })
  );
  await assertFails(aliceDb.collection("angel_ai_errors").doc("err_1").get());
  await assertSucceeds(founderDb.collection("angel_ai_errors").get());
  await assertSucceeds(founderDb.collection("angel_ai_errors").doc("err_1").delete());
});

test("Atomic new-user registration transaction (usernames + users + private/account) stays under expression limit and enforces security", async () => {
  const newUid = "new_user_reg_tx_1";
  const otherUid = "other_user_reg_tx_2";
  const founderUid = "founder_reg_tx_3";
  const now = pastDate(3000);

  const newDb = testEnv.authenticatedContext(newUid, {
    email: "jaysonangeles549@gmail.com",
    email_verified: true,
  }).firestore();
  const otherDb = testEnv.authenticatedContext(otherUid, {
    email: "other@gmail.com",
    email_verified: true,
  }).firestore();
  const founderDb = testEnv.authenticatedContext(founderUid, {
    email: "angelesjayso333@gmail.com",
    email_verified: true,
  }).firestore();

  const regProfile = (uid, username, overrides = {}) => ({
    userId: uid,
    username,
    displayName: "Jayson Angeles",
    nickname: "",
    gender: "",
    location: "",
    bio: "Sharing original words on ANGELRYN.",
    favoriteCategory: "Filipino Poetry",
    avatarKey: "quill_navy",
    coverTheme: "midnight_lavender",
    publicAccount: true,
    followersCount: 0,
    followingCount: 0,
    likesReceivedCount: 0,
    poemsCount: 0,
    booksCount: 0,
    points: 10,
    badges: ["Poetry Contributor"],
    suspended: false,
    restricted: false,
    featured: false,
    nominatedTitle: "",
    verifiedBadgeTier: "NONE",
    blueBadgeEligible: false,
    anonymousRevealUnlocked: false,
    nglPrompt: "Send me an anonymous message about my poems or stories!",
    allowAnonymousMessages: true,
    nglBlockedWords: [],
    online: true,
    activityStatus: "",
    birthMonth: 5,
    birthDay: 14,
    birthdayVisible: true,
    birthdayNotifyFriends: true,
    birthdayShowInFeed: true,
    showBirthYear: false,
    publicBirthYear: 0,
    lastActiveAt: now,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  });

  const regPrivate = (uid, email) => ({
    userId: uid,
    email,
    blockedUserIds: [],
    birthYear: 1998,
    securityConfigured: true,
    securityMethod: "BOTH",
    pinHash: "a".repeat(64),
    pinSalt: "b".repeat(32),
    passwordHash: "c".repeat(64),
    passwordSalt: "d".repeat(32),
    failedAttempts: 0,
    lockoutUntilMs: 0,
    registrationCompleted: true,
    securityUpdatedAt: now,
    updatedAt: now,
  });

  await assertSucceeds(newDb.runTransaction(async (tx) => {
    const uRef = newDb.collection("users").doc(newUid);
    const hRef = newDb.collection("usernames").doc("new_angel_poet");
    const pRef = uRef.collection("private").doc("account");
    await tx.get(uRef);
    await tx.get(hRef);
    tx.set(hRef, { username: "new_angel_poet", userId: newUid, createdAt: now });
    tx.set(uRef, regProfile(newUid, "new_angel_poet", { avatarData: "data:image/jpeg;base64," + "A".repeat(4000) }));
    tx.set(pRef, regPrivate(newUid, "jaysonangeles549@gmail.com"));
  }));

  await assertFails(otherDb.collection("users").doc(otherUid).set(regProfile(otherUid, "spoof_handle", { verifiedBadgeTier: "GOLD" })));
  await assertFails(otherDb.collection("users").doc(otherUid).set(regProfile(otherUid, "spoof_handle", { featured: true })));
  await assertFails(otherDb.collection("users").doc(otherUid).set(regProfile(otherUid, "spoof_handle", { blueBadgeEligible: true })));

  await assertSucceeds(founderDb.collection("users").doc(founderUid).set(
    regProfile(founderUid, "founder_reg_handle", { verifiedBadgeTier: "GOLD", blueBadgeEligible: true })
  ));

  await assertFails(otherDb.collection("usernames").doc("new_angel_poet").set({
    username: "new_angel_poet",
    userId: otherUid,
    createdAt: now,
  }));
  await assertFails(otherDb.collection("users").doc(newUid).collection("private").doc("account").get());

  await assertSucceeds(newDb.collection("users").doc(newUid).update({
    nickname: "Jay",
    gender: "Male",
    location: "Manila",
    coverData: "data:image/jpeg;base64," + "B".repeat(2000),
    profileTheme: "violet_night",
    favoriteQuote: "Keep writing every day.",
    featuredPostIds: ["p1", "p2"],
    featuredBookIds: ["b1"],
    profileMusicVideoId: "dQw4w9WgXcQ",
    profileMusicTitle: "Song Title",
    profileMusicArtist: "Artist Name",
    profileMusicStartSec: 12,
    nglBlockedWords: ["spam"],
    online: true,
    activityStatus: "Writing",
    showBirthYear: true,
    publicBirthYear: 1998,
    lastActiveAt: now,
    updatedAt: now,
  }));
});



test("Private Notes, Shared Notes, Note Forms, NOTE_SHARE/NOTE_FORM notifications, SocialPlus filtered queries, and Group last-member delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = pastDate(3000);

  // 1. Private Notes & Folders owner isolation + soft/permanent delete
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private_notes").doc("pn_1").set({
      ownerId: ALICE_UID,
      title: "Secret Poem",
      body: "Silent moon over Manila",
      isDeleted: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private_notes").doc("pn_1").update({
      isDeleted: true,
      deletedAtMs: Date.now(),
      updatedAt: pastDate(2000),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("private_notes").doc("pn_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("private_notes").doc("pn_1").delete()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private_notes").doc("pn_1").delete()
  );

  // 2. Shared Note & Replies with non-existent share guard
  await assertSucceeds(
    aliceDb.collection("shared_notes").doc("sn_1").set({
      originalNoteId: "pn_1",
      ownerId: ALICE_UID,
      recipientIds: [BOB_UID],
      editorIds: [BOB_UID],
      title: "Collab Note",
      body: "Initial draft",
      revoked: false,
      reactions: {},
      viewedBy: {},
      viewerNames: {},
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("shared_notes").doc("sn_1").update({
      title: "Updated Collab Note",
      body: "Bob helped edit",
      lastEditedById: BOB_UID,
      lastEditedByName: "Bob Santos",
      updatedAt: pastDate(1500),
    })
  );
  await assertFails(
    charlieDb.collection("shared_notes").doc("sn_1").collection("replies").get()
  );
  await assertFails(
    bobDb.collection("shared_notes").doc("nonexistent_share").collection("replies").doc("r_bad").set({
      shareId: "nonexistent_share",
      senderId: BOB_UID,
      text: "Hello",
      createdAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("shared_notes").doc("sn_1").collection("replies").doc("r_1").set({
      shareId: "sn_1",
      senderId: BOB_UID,
      text: "Love this draft!",
      createdAt: now,
    })
  );

  // 3. Note Forms & Responses + NOTE_SHARE / NOTE_FORM notifications under users/{id}/notifications
  await assertSucceeds(
    aliceDb.collection("note_forms").doc("nf_1").set({
      ownerId: ALICE_UID,
      title: "Club Bio Form",
      acceptingResponses: true,
      responseCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("note_forms").doc("nf_1").collection("responses").doc("nr_1").set({
      formId: "nf_1",
      respondentId: BOB_UID,
      respondentName: "Bob Santos",
      answers: { q_1: "22" },
      checked: false,
      ownerNote: "",
      createdAt: now,
    })
  );
  await assertFails(
    bobDb.collection("note_forms").doc("nf_1").collection("responses").get()
  );
  await assertSucceeds(
    aliceDb.collection("note_forms").doc("nf_1").collection("responses").get()
  );
  await assertFails(
    bobDb.collection("note_forms").doc("missing_form").collection("responses").doc("nr_bad").set({
      formId: "missing_form",
      respondentId: BOB_UID,
      answers: {},
      createdAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(BOB_UID).collection("notifications").doc("nt_share_1").set({
      recipientId: BOB_UID,
      actorId: ALICE_UID,
      actorName: "Alice Rivera",
      type: "NOTE_SHARE",
      message: "shared a private note: \"Collab Note\"",
      targetId: "sn_1",
      secondaryTargetId: "",
      readStatus: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).collection("notifications").doc("nt_form_1").set({
      recipientId: ALICE_UID,
      actorId: BOB_UID,
      actorName: "Bob Santos",
      type: "NOTE_FORM",
      message: "answered your form \"Club Bio Form\"",
      targetId: "nf_1",
      secondaryTargetId: "",
      readStatus: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 4. SocialPlus filtered queries for collections & collab_projects (unfiltered denied, filtered allowed)
  await assertSucceeds(
    aliceDb.collection("collections").doc("col_priv_1").set({
      ownerId: ALICE_UID,
      name: "My Private Drafts",
      description: "",
      isPublic: false,
      postIds: [],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("collections").get());
  await assertSucceeds(bobDb.collection("collections").where("isPublic", "==", true).get());
  await assertSucceeds(aliceDb.collection("collections").where("ownerId", "==", ALICE_UID).get());

  await assertSucceeds(
    aliceDb.collection("collab_projects").doc("cp_draft_1").set({
      ownerId: ALICE_UID,
      title: "Secret Collab",
      draftBody: "Line 1",
      collaboratorIds: [ALICE_UID, CHARLIE_UID],
      status: "DRAFT",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("collab_projects").get());
  await assertSucceeds(bobDb.collection("collab_projects").where("status", "==", "PUBLISHED").get());
  await assertSucceeds(charlieDb.collection("collab_projects").where("collaboratorIds", "array-contains", CHARLIE_UID).get());

  // 5. Group conversation: last remaining non-creator member can leave/delete cleanly
  await assertSucceeds(
    aliceDb.collection("conversations").doc("grp_last_1").set({
      conversationType: "GROUP",
      participantIds: [ALICE_UID, BOB_UID],
      participantNames: { [ALICE_UID]: "Alice Rivera", [BOB_UID]: "Bob Santos" },
      lastMessageText: "Circle ready",
      lastSenderId: ALICE_UID,
      blockedBy: [],
      createdBy: ALICE_UID,
      featuredGroup: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("conversations").doc("grp_last_1").update({
      participantIds: [BOB_UID],
      participantNames: { [BOB_UID]: "Bob Santos" },
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(charlieDb.collection("conversations").doc("grp_last_1").delete());
  await assertSucceeds(bobDb.collection("conversations").doc("grp_last_1").delete());
});

test("Pyramid 2D Kahoot Quiz Rooms: invite/link isolation, question_sets, player score isolation, and QUIZ_INVITE notifications", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = pastDate(2000);

  // Alice creates a 2D Quiz room inviting Bob (All/Custom friends)
  await assertSucceeds(
    aliceDb.collection("pyramid_quiz_rooms").doc("pquiz_test1").set({
      ownerId: ALICE_UID,
      hostId: ALICE_UID,
      hostName: "Alice Rivera",
      title: "School Science Race",
      topic: "Science",
      sourceType: "AI_TOPIC",
      inviteAllFriends: false,
      invitedUserIds: [ALICE_UID, BOB_UID],
      status: "LOBBY",
      eliminateOnWrong: true,
      secondsPerQuestion: 20,
      questionCount: 2,
      currentQuestionIndex: 0,
      questionStartedAtMs: 0,
      questionEndsAtMs: 0,
      feedShared: false,
      winnerName: "",
      winnerScore: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Host Alice uploads question set (supports up to 250 questions for custom 100+)
  await assertSucceeds(
    aliceDb.collection("pyramid_quiz_rooms").doc("pquiz_test1").collection("question_sets").doc("main").set({
      roomId: "pquiz_test1",
      hostId: ALICE_UID,
      questions: [
        { id: "q_1", prompt: "H2O is?", type: "IDENTIFICATION", options: [], correctIndex: 0, acceptedAnswer: "Water" }
      ],
    })
  );

  // Invited Bob can list rooms where he is invited; uninvited Charlie cannot list Bob/Alice's private room
  await assertSucceeds(bobDb.collection("pyramid_quiz_rooms").where("invitedUserIds", "array-contains", BOB_UID).get());
  await assertFails(charlieDb.collection("pyramid_quiz_rooms").where("hostId", "==", ALICE_UID).get());

  // Bob joins with his own nickname & 2D animal, but cannot overwrite Alice's player doc
  await assertSucceeds(
    bobDb.collection("pyramid_quiz_rooms").doc("pquiz_test1").collection("players").doc(BOB_UID).set({
      roomId: "pquiz_test1",
      displayName: "Bob Santos",
      nickname: "SpeedyFox",
      animalKey: "fox",
      score: 0,
      eliminated: false,
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("pyramid_quiz_rooms").doc("pquiz_test1").collection("players").doc(ALICE_UID).set({
      roomId: "pquiz_test1",
      nickname: "Hacker",
      score: 99999,
    })
  );

  // Bob cannot hijack host status or advance questions; host Alice can start & advance
  await assertFails(
    bobDb.collection("pyramid_quiz_rooms").doc("pquiz_test1").update({
      status: "PLAYING",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("pyramid_quiz_rooms").doc("pquiz_test1").update({
      status: "PLAYING",
      updatedAt: pastDate(1000),
    })
  );

  // QUIZ_INVITE notification succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(BOB_UID).collection("notifications").doc("nq_1").set({
      recipientId: BOB_UID,
      actorId: ALICE_UID,
      actorName: "Alice Rivera",
      type: "QUIZ_INVITE",
      message: "invited you to 2D Quiz Race: \"School Science Race\"!",
      targetId: "pquiz_test1",
      secondaryTargetId: ALICE_UID,
      readStatus: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Profile Pyramid Connection: owner syncs connectedFriendIds + summaries, any signed-in stalker can view, non-owner cannot tamper", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = pastDate(2000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));

  // Single-field public username query succeeds without composite index (no Error Code 9)
  await assertSucceeds(
    bobDb.collection("users").where("publicAccount", "==", true).get()
  );

  // Owner Alice syncs her Pyramid Connection including non-mutual friend summaries
  await assertSucceeds(
    aliceDb.collection("profile_pyramids").doc(ALICE_UID).set({
      ownerId: ALICE_UID,
      title: "Alice Circle",
      motto: "Open to all friends",
      ownerNote: "Chat",
      layout: "UNLIMITED",
      theme: "ROYAL_NAVY",
      pinnedFriendIds: [BOB_UID],
      connectedFriendIds: [BOB_UID, "dan_private_1"],
      connectedFriendSummaries: {
        [BOB_UID]: "Bob Santos|bob_ink|quill_navy",
        dan_private_1: "Dan Cruz|dan_cruz|quill_navy",
      },
      chatEnabled: true,
      updatedAt: now,
    })
  );

  // Stalker Charlie (who is not friends with Dan) can read Alice's Pyramid config & friend roster
  const snap = await assertSucceeds(charlieDb.collection("profile_pyramids").doc(ALICE_UID).get());
  const data = snap.data();
  if (!data || !Array.isArray(data.connectedFriendIds) || !data.connectedFriendIds.includes("dan_private_1")) {
    throw new Error("Expected connectedFriendIds to include dan_private_1");
  }

  // Non-owner Charlie cannot overwrite Alice's Pyramid config
  await assertFails(
    charlieDb.collection("profile_pyramids").doc(ALICE_UID).update({
      connectedFriendIds: [CHARLIE_UID],
      updatedAt: pastDate(1000),
    })
  );

  // Oversized connectedFriendIds (> 300) is rejected
  const oversized = Array.from({ length: 301 }, (_, i) => `user_${i}`);
  await assertFails(
    aliceDb.collection("profile_pyramids").doc(ALICE_UID).update({
      connectedFriendIds: oversized,
      updatedAt: pastDate(1000),
    })
  );
});
