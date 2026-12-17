import type { Post } from '../types/models';

function hashString(str: string, seed: number): number {
  let h = 2166136261 ^ seed;
  for (let i = 0; i < str.length; i++) {
    h ^= str.charCodeAt(i);
    h = Math.imul(h, 16777619);
  }
  return (h >>> 0) / 4294967295;
}

/**
 * Ranks feed posts so refreshes avoid repeating the exact same top items.
 * Unseen posts rotate to the top, while highly-liked/popular posts may
 * occasionally resurface softly instead of disappearing completely.
 */
export function rankFeedPosts(
  posts: Post[],
  seenCounts: Record<string, number>,
  refreshNonce: number
): Post[] {
  if (posts.length <= 1) return posts;

  const nowMs = Date.now();
  const scored = posts.map((post) => {
    const seen = seenCounts[post.id] || 0;
    const createdMs = post.createdAt?.toDate ? post.createdAt.toDate().getTime() : nowMs - 86_400_000;
    const ageHours = Math.max(0, (nowMs - createdMs) / 3_600_000);
    const recencyBoost = Math.max(0, 36 - ageHours * 0.45);

    const engagement = post.likesCount * 2.2 + post.commentsCount * 1.6 + post.sharesCount * 1.5;
    const isPopular = post.likesCount >= 5 || post.featured || post.commentsCount >= 3;

    // Fresh/unseen posts stay prioritized; seen normal posts drop strongly,
    // while popular posts receive a lighter penalty so they only occasionally reappear.
    const seenPenalty =
      refreshNonce === 0
        ? 0
        : isPopular
        ? seen * 14 - Math.min(engagement, 26)
        : seen * 68;

    const jitter =
      refreshNonce === 0
        ? (post.featured ? 18 : 0)
        : hashString(post.id, refreshNonce * 131) * 44;

    const score = recencyBoost + Math.min(engagement, 30) - seenPenalty + jitter;
    return { post, score };
  });

  scored.sort((a, b) => b.score - a.score);
  return scored.map((item) => item.post);
}
