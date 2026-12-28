import React, { useMemo, useState } from 'react';
import {
  AlertTriangle,
  Ban,
  CheckCircle2,
  EyeOff,
  Lock,
  MessageSquare,
  Radio,
  Shield,
  ShieldAlert,
  Star,
  Trash2,
  Unlock,
  UserCheck,
  UserPlus,
} from 'lucide-react';
import type {
  CloudUserProfile,
  ForumConfig,
  ForumPost,
  ModWriteUp,
  ScannerFeed,
  UserRole,
} from '../types/models';
import { inferFeedCategory, isValidHttpUrl, looksLikeHlsUrl } from '../types/models';

interface MiniForumPanelProps {
  activeUser: CloudUserProfile | null;
  users: CloudUserProfile[];
  posts: ForumPost[];
  forumConfig: ForumConfig;
  writeUps: ModWriteUp[];
  feeds: ScannerFeed[];
  onSignIn: (user: CloudUserProfile) => void;
  onSignOut: () => void;
  onUpdateUsers: (next: CloudUserProfile[]) => void;
  onUpdatePosts: (next: ForumPost[]) => void;
  onUpdateConfig: (next: ForumConfig) => void;
  onUpdateWriteUps: (next: ModWriteUp[]) => void;
  onPublishGlobalFeed: (feed: ScannerFeed) => void;
  onDeleteGlobalFeed: (feedId: string) => void;
  onNotify: (msg: string) => void;
}

const ALERT_LABELS: Record<number, { label: string; color: string }> = {
  0: { label: 'All Clear', color: 'var(--accent2)' },
  1: { label: 'Level 1 · Advisory', color: 'var(--warning)' },
  2: { label: 'Level 2 · Elevated', color: '#f97316' },
  3: { label: 'Level 3 · Emergency', color: 'var(--danger)' },
};

export const MiniForumPanel: React.FC<MiniForumPanelProps> = ({
  activeUser,
  users,
  posts,
  forumConfig,
  writeUps,
  feeds,
  onSignIn,
  onSignOut,
  onUpdateUsers,
  onUpdatePosts,
  onUpdateConfig,
  onUpdateWriteUps,
  onPublishGlobalFeed,
  onDeleteGlobalFeed,
  onNotify,
}) => {
  const [subTab, setSubTab] = useState<'FORUM' | 'MOD'>('FORUM');
  const [loginName, setLoginName] = useState('');
  const [loginEmail, setLoginEmail] = useState('');
  const [loginRole, setLoginRole] = useState<UserRole>('user');

  const [newPostText, setNewPostText] = useState('');
  const [commentDrafts, setCommentDrafts] = useState<Record<string, string>>({});

  // Moderation & Admin controls
  const [passcodeInput, setPasscodeInput] = useState('');
  const [isUnlocked, setIsUnlocked] = useState(false);
  const [alertLevelDraft, setAlertLevelDraft] = useState(forumConfig.activeAlertLevel);
  const [alertMsgDraft, setAlertMsgDraft] = useState(forumConfig.activeAlertMessage);

  // Write-up composer
  const [writeUpTargetUid, setWriteUpTargetUid] = useState('');
  const [writeUpCategory, setWriteUpCategory] = useState('Harassment / Spam');
  const [writeUpReason, setWriteUpReason] = useState('');

  // Global radio source publisher
  const [srcName, setSrcName] = useState('');
  const [srcUrl, setSrcUrl] = useState('');
  const [srcTags, setSrcTags] = useState('Cleveland TN, Bradley County');

  const role: UserRole = activeUser?.role ?? 'user';
  const isMod = role === 'moderator' || role === 'admin';
  const isAdmin = role === 'admin';

  const visiblePosts = useMemo(() => {
    const sorted = [...posts].sort((a, b) => b.createdAtMs - a.createdAtMs);
    if (isMod) return sorted;
    return sorted.filter((p) => p.status === 'approved' || (activeUser && p.authorUid === activeUser.uid));
  }, [posts, isMod, activeUser]);

  const pendingWriteUps = writeUps.filter((w) => w.status === 'pending');

  const handleLocalSignIn = (e: React.FormEvent) => {
    e.preventDefault();
    const cleanName = loginName.trim();
    const cleanEmail = loginEmail.trim().toLowerCase() || `${cleanName.toLowerCase().replace(/\W+/g, '') || 'neighbor'}@trill.local`;
    if (!cleanName) {
      onNotify('Enter a display name to sign in.');
      return;
    }
    const existing = users.find((u) => u.email.toLowerCase() === cleanEmail);
    if (existing) {
      if (existing.isBanned) {
        onNotify(`Account suspended: ${existing.banReason || 'Community guideline violation'}`);
        return;
      }
      onSignIn(existing);
      onNotify(`Signed in as ${existing.displayName} (${existing.role})`);
      return;
    }
    const created: CloudUserProfile = {
      uid: `local-${crypto.randomUUID().slice(0, 8)}`,
      email: cleanEmail,
      displayName: cleanName,
      role: loginRole,
      isBanned: false,
      banReason: '',
      createdAtMs: Date.now(),
      updatedAtMs: Date.now(),
    };
    onUpdateUsers([created, ...users]);
    onSignIn(created);
    setLoginName('');
    setLoginEmail('');
    onNotify(`Created local profile: ${created.displayName}`);
  };

  const handleQuickAdmin = () => {
    const admin = users.find((u) => u.uid === 'admin-local') ?? users.find((u) => u.role === 'admin');
    if (admin) {
      onSignIn(admin);
      onNotify(`Switched to ${admin.displayName} (admin)`);
    }
  };

  const handleSubmitPost = (e: React.FormEvent) => {
    e.preventDefault();
    if (!activeUser) {
      onNotify('Sign in locally to post in the community forum.');
      return;
    }
    if (activeUser.isBanned) {
      onNotify('This account cannot post while suspended.');
      return;
    }
    const body = newPostText.trim();
    if (!body) return;
    const now = Date.now();
    const post: ForumPost = {
      id: `post-${crypto.randomUUID().slice(0, 8)}`,
      authorUid: activeUser.uid,
      authorName: activeUser.displayName,
      body,
      status: isMod ? 'approved' : 'pending',
      ratingCount: 0,
      ratingSum: 0,
      userRatings: {},
      comments: [],
      createdAtMs: now,
      updatedAtMs: now,
    };
    onUpdatePosts([post, ...posts]);
    setNewPostText('');
    onNotify(isMod ? 'Update published.' : 'Update submitted for moderator approval.');
  };

  const handleRate = (postId: string, score: number) => {
    if (!activeUser) {
      onNotify('Sign in to rate updates.');
      return;
    }
    onUpdatePosts(
      posts.map((p) => {
        if (p.id !== postId) return p;
        const prev = p.userRatings[activeUser.uid];
        const nextRatings = { ...p.userRatings, [activeUser.uid]: score };
        const values = Object.values(nextRatings);
        const sum = values.reduce((acc, v) => acc + v, 0);
        if (prev === score) return p;
        return { ...p, userRatings: nextRatings, ratingCount: values.length, ratingSum: sum, updatedAtMs: Date.now() };
      })
    );
  };

  const handleAddComment = (postId: string) => {
    if (!activeUser) {
      onNotify('Sign in to comment.');
      return;
    }
    const text = (commentDrafts[postId] ?? '').trim();
    if (!text) return;
    onUpdatePosts(
      posts.map((p) => {
        if (p.id !== postId) return p;
        return {
          ...p,
          comments: [
            ...p.comments,
            {
              id: `cmt-${crypto.randomUUID().slice(0, 8)}`,
              authorUid: activeUser.uid,
              authorName: activeUser.displayName,
              body: text,
              status: isMod ? 'approved' : 'pending',
              createdAtMs: Date.now(),
            },
          ],
          updatedAtMs: Date.now(),
        };
      })
    );
    setCommentDrafts((prev) => ({ ...prev, [postId]: '' }));
    onNotify(isMod ? 'Reply posted.' : 'Reply queued for approval.');
  };

  const updatePostStatus = (postId: string, status: ForumPost['status']) => {
    onUpdatePosts(posts.map((p) => (p.id === postId ? { ...p, status, updatedAtMs: Date.now() } : p)));
    onNotify(`Post marked ${status}.`);
  };

  const deletePost = (postId: string) => {
    onUpdatePosts(posts.filter((p) => p.id !== postId));
    onNotify('Post removed.');
  };

  const handleUnlockAlertControls = () => {
    if (!forumConfig.passcodeHash) {
      if (passcodeInput.trim().length < 4) {
        onNotify('Set a passcode of at least 4 characters to unlock broadcast controls.');
        return;
      }
      onUpdateConfig({ ...forumConfig, passcodeHash: btoa(passcodeInput.trim()), updatedAtMs: Date.now() });
      setIsUnlocked(true);
      setPasscodeInput('');
      onNotify('Admin alert passcode saved & unlocked.');
      return;
    }
    if (btoa(passcodeInput.trim()) === forumConfig.passcodeHash) {
      setIsUnlocked(true);
      setPasscodeInput('');
      onNotify('Alert broadcast controls unlocked.');
    } else {
      onNotify('Passcode does not match.');
    }
  };

  const handleBroadcastAlert = () => {
    if (!isAdmin) return;
    if (!isUnlocked) {
      onNotify('Unlock broadcast controls with your passcode first.');
      return;
    }
    onUpdateConfig({
      ...forumConfig,
      activeAlertLevel: alertLevelDraft,
      activeAlertMessage: alertMsgDraft.trim(),
      updatedAtMs: Date.now(),
    });
    onNotify(alertLevelDraft === 0 ? 'Urgency banner cleared.' : `Level ${alertLevelDraft} alert broadcasted.`);
  };

  const handleSubmitWriteUp = (e: React.FormEvent) => {
    e.preventDefault();
    if (!activeUser || !isMod) return;
    const target = users.find((u) => u.uid === writeUpTargetUid);
    if (!target || !writeUpReason.trim()) {
      onNotify('Select a user and describe the issue.');
      return;
    }
    const writeUp: ModWriteUp = {
      id: `wu-${crypto.randomUUID().slice(0, 8)}`,
      targetUid: target.uid,
      targetName: target.displayName,
      reporterUid: activeUser.uid,
      reporterName: activeUser.displayName,
      category: writeUpCategory,
      reason: writeUpReason.trim(),
      status: 'pending',
      createdAtMs: Date.now(),
      updatedAtMs: Date.now(),
    };
    onUpdateWriteUps([writeUp, ...writeUps]);
    setWriteUpReason('');
    onNotify('Moderator write-up sent to Admin queue.');
  };

  const handleResolveWriteUp = (wu: ModWriteUp, decision: 'approved_ban' | 'dismissed') => {
    if (!isAdmin) return;
    onUpdateWriteUps(
      writeUps.map((w) => (w.id === wu.id ? { ...w, status: decision, updatedAtMs: Date.now() } : w))
    );
    if (decision === 'approved_ban') {
      onUpdateUsers(
        users.map((u) =>
          u.uid === wu.targetUid
            ? { ...u, isBanned: true, banReason: `${wu.category}: ${wu.reason}`, updatedAtMs: Date.now() }
            : u
        )
      );
      onNotify(`${wu.targetName} suspended.`);
    } else {
      onNotify('Write-up dismissed.');
    }
  };

  const handleUpdateUserRole = (uid: string, nextRole: UserRole) => {
    if (!isAdmin) return;
    onUpdateUsers(users.map((u) => (u.uid === uid ? { ...u, role: nextRole, updatedAtMs: Date.now() } : u)));
    onNotify(`Updated role to ${nextRole}.`);
  };

  const handleToggleBan = (uid: string) => {
    if (!isAdmin || uid === 'admin-local') return;
    onUpdateUsers(
      users.map((u) =>
        u.uid === uid
          ? { ...u, isBanned: !u.isBanned, banReason: !u.isBanned ? 'Suspended by admin' : '', updatedAtMs: Date.now() }
          : u
      )
    );
  };

  const handleAddGlobalSource = (e: React.FormEvent) => {
    e.preventDefault();
    if (!isAdmin) return;
    if (!srcName.trim() || !isValidHttpUrl(srcUrl)) {
      onNotify('Provide a valid name and http(s) stream URL.');
      return;
    }
    const cleanUrl = srcUrl.trim();
    const feed: ScannerFeed = {
      id: `global-${crypto.randomUUID().slice(0, 8)}`,
      name: srcName.trim(),
      streamUrl: cleanUrl,
      category: inferFeedCategory(srcName, srcTags),
      isHls: looksLikeHlsUrl(cleanUrl),
      sourceType: 'MANUAL_HLS',
      country: 'United States',
      countryCode: 'US',
      state: 'TN',
      tags: srcTags.trim() || 'Cleveland TN',
      codec: looksLikeHlsUrl(cleanUrl) ? 'HLS' : 'AUDIO',
      bitrateKbps: 64,
      clickCount: 0,
      votes: 0,
      isOnline: true,
      isFavorite: false,
      isCustom: false,
      homepageUrl: '',
      lastPlayedAt: 0,
    };
    onPublishGlobalFeed(feed);
    setSrcName('');
    setSrcUrl('');
    onNotify(`Published radio source: ${feed.name}`);
  };

  const activeAlertMeta = ALERT_LABELS[forumConfig.activeAlertLevel] ?? ALERT_LABELS[0];

  return (
    <section
      className="rounded-2xl border p-4 sm:p-5 space-y-4"
      style={{ backgroundColor: 'var(--card)', borderColor: 'var(--line)' }}
    >
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-2.5">
          <MessageSquare className="w-5 h-5 shrink-0" style={{ color: 'var(--accent)' }} />
          <div>
            <h2 className="font-display font-bold text-base sm:text-lg" style={{ color: 'var(--txt)' }}>
              Community Mini Forum
            </h2>
            <p className="text-xs" style={{ color: 'var(--dim2)' }}>
              Local neighborhood updates &amp; moderation tools saved on this device
            </p>
          </div>
        </div>

        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => setSubTab('FORUM')}
            className="min-h-[38px] px-3.5 rounded-xl text-xs font-semibold border cursor-pointer whitespace-nowrap"
            style={{
              backgroundColor: subTab === 'FORUM' ? 'var(--accent)' : 'transparent',
              color: subTab === 'FORUM' ? 'var(--on-accent)' : 'var(--dim)',
              borderColor: subTab === 'FORUM' ? 'var(--accent)' : 'var(--line)',
            }}
          >
            Feed ({visiblePosts.length})
          </button>
          <button
            type="button"
            onClick={() => setSubTab('MOD')}
            className="min-h-[38px] px-3.5 rounded-xl text-xs font-semibold border cursor-pointer whitespace-nowrap flex items-center gap-1.5"
            style={{
              backgroundColor: subTab === 'MOD' ? 'var(--accent)' : 'transparent',
              color: subTab === 'MOD' ? 'var(--on-accent)' : 'var(--dim)',
              borderColor: subTab === 'MOD' ? 'var(--accent)' : 'var(--line)',
            }}
          >
            <Shield className="w-3.5 h-3.5" />
            Moderation
            {pendingWriteUps.length > 0 && isAdmin && (
              <span className="font-mono-tabular">({pendingWriteUps.length})</span>
            )}
          </button>
        </div>
      </div>

      {/* Urgency Banner */}
      {forumConfig.activeAlertLevel > 0 && forumConfig.activeAlertMessage && (
        <div
          className="rounded-xl border px-4 py-3 flex items-start gap-3"
          style={{
            borderColor: activeAlertMeta.color,
            backgroundColor: `color-mix(in srgb, ${activeAlertMeta.color} 14%, var(--card2))`,
          }}
          role="status"
        >
          <AlertTriangle className="w-5 h-5 shrink-0 mt-0.5" style={{ color: activeAlertMeta.color }} />
          <div className="min-w-0">
            <p className="text-xs font-bold font-mono-tabular" style={{ color: activeAlertMeta.color }}>
              {activeAlertMeta.label}
            </p>
            <p className="text-sm mt-0.5" style={{ color: 'var(--txt)' }}>{forumConfig.activeAlertMessage}</p>
          </div>
        </div>
      )}

      {/* Account Bar */}
      {activeUser ? (
        <div
          className="flex flex-wrap items-center justify-between gap-2 rounded-xl border px-3.5 py-2.5"
          style={{ borderColor: 'var(--line)', backgroundColor: 'var(--card2)' }}
        >
          <div className="flex items-center gap-2 text-xs min-w-0">
            <UserCheck className="w-4 h-4 shrink-0" style={{ color: 'var(--accent2)' }} />
            <span className="font-semibold truncate" style={{ color: 'var(--txt)' }}>
              {activeUser.displayName}
            </span>
            <span className="px-2 py-0.5 rounded-md font-mono-tabular border text-[11px]" style={{ borderColor: 'var(--line2)', color: 'var(--accent)' }}>
              {activeUser.role.toUpperCase()}
            </span>
          </div>
          <button
            type="button"
            onClick={onSignOut}
            className="min-h-[34px] px-3 rounded-lg text-xs font-medium border cursor-pointer"
            style={{ borderColor: 'var(--line)', color: 'var(--dim)' }}
          >
            Sign Out
          </button>
        </div>
      ) : (
        <form
          onSubmit={handleLocalSignIn}
          className="rounded-xl border p-3.5 space-y-3"
          style={{ borderColor: 'var(--line)', backgroundColor: 'var(--card2)' }}
        >
          <div className="flex flex-wrap items-center justify-between gap-2">
            <p className="text-xs font-semibold flex items-center gap-1.5" style={{ color: 'var(--txt)' }}>
              <UserPlus className="w-4 h-4" style={{ color: 'var(--accent)' }} />
              Local Profile Sign-In
            </p>
            <button
              type="button"
              onClick={handleQuickAdmin}
              className="text-xs font-semibold underline cursor-pointer"
              style={{ color: 'var(--accent)' }}
            >
              Demo as Admin
            </button>
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
            <input
              type="text"
              value={loginName}
              onChange={(e) => setLoginName(e.target.value)}
              placeholder="Display name"
              className="min-h-[40px] rounded-xl border px-3 text-xs bg-transparent"
              style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
            />
            <input
              type="email"
              value={loginEmail}
              onChange={(e) => setLoginEmail(e.target.value)}
              placeholder="Email (optional)"
              className="min-h-[40px] rounded-xl border px-3 text-xs bg-transparent"
              style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
            />
            <div className="flex gap-2">
              <select
                value={loginRole}
                onChange={(e) => setLoginRole(e.target.value as UserRole)}
                className="flex-1 min-h-[40px] rounded-xl border px-2 text-xs"
                style={{ backgroundColor: 'var(--bg2)', borderColor: 'var(--line)', color: 'var(--txt)' }}
              >
                <option value="user">Neighbor</option>
                <option value="moderator">Moderator</option>
                <option value="admin">Admin</option>
              </select>
              <button
                type="submit"
                className="min-h-[40px] px-4 rounded-xl text-xs font-bold cursor-pointer whitespace-nowrap"
                style={{ backgroundColor: 'var(--accent)', color: 'var(--on-accent)' }}
              >
                Enter
              </button>
            </div>
          </div>
        </form>
      )}

      {subTab === 'FORUM' ? (
        <div className="space-y-4">
          {activeUser && (
            <form onSubmit={handleSubmitPost} className="space-y-2">
              <textarea
                value={newPostText}
                onChange={(e) => setNewPostText(e.target.value)}
                rows={2}
                placeholder="Share a road closure, power outage, or Cleveland neighborhood heads-up..."
                className="w-full rounded-xl border px-3.5 py-2.5 text-sm bg-transparent resize-y"
                style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
              />
              <div className="flex items-center justify-between gap-2">
                <span className="text-[11px]" style={{ color: 'var(--dim2)' }}>
                  {isMod ? 'Moderator posts publish immediately.' : 'Neighbor posts appear after moderator approval.'}
                </span>
                <button
                  type="submit"
                  disabled={!newPostText.trim()}
                  className="min-h-[40px] px-4 rounded-xl text-xs font-bold cursor-pointer disabled:opacity-40 whitespace-nowrap"
                  style={{ backgroundColor: 'var(--accent)', color: 'var(--on-accent)' }}
                >
                  Post Update
                </button>
              </div>
            </form>
          )}

          {visiblePosts.length === 0 ? (
            <div className="rounded-xl border border-dashed p-6 text-center text-sm" style={{ borderColor: 'var(--line)', color: 'var(--dim2)' }}>
              No community updates yet. Sign in above to share a local alert.
            </div>
          ) : (
            <div className="space-y-3">
              {visiblePosts.map((post) => {
                const avg = post.ratingCount > 0 ? (post.ratingSum / post.ratingCount).toFixed(1) : '—';
                const myRating = activeUser ? post.userRatings[activeUser.uid] : undefined;
                const statusColor =
                  post.status === 'approved'
                    ? 'var(--accent2)'
                    : post.status === 'pending'
                    ? 'var(--warning)'
                    : 'var(--danger)';

                return (
                  <article
                    key={post.id}
                    className="rounded-xl border p-4 space-y-3"
                    style={{ borderColor: 'var(--line)', backgroundColor: 'var(--card2)' }}
                  >
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div className="flex items-center gap-2 text-xs">
                        <span className="font-bold" style={{ color: 'var(--txt)' }}>{post.authorName}</span>
                        <span className="font-mono-tabular" style={{ color: 'var(--dim2)' }}>
                          {new Date(post.createdAtMs).toLocaleString([], { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' })}
                        </span>
                      </div>
                      <div className="flex items-center gap-2 text-[11px] font-semibold">
                        {post.status !== 'approved' && (
                          <span className="px-2 py-0.5 rounded border" style={{ borderColor: statusColor, color: statusColor }}>
                            {post.status.toUpperCase()}
                          </span>
                        )}
                        <span className="flex items-center gap-1 font-mono-tabular" style={{ color: 'var(--accent)' }}>
                          <Star className="w-3.5 h-3.5" />
                          {avg} ({post.ratingCount})
                        </span>
                      </div>
                    </div>

                    <p className="text-sm whitespace-pre-wrap" style={{ color: 'var(--txt)' }}>{post.body}</p>

                    {/* Rating bar 1-10 */}
                    <div className="flex flex-wrap items-center gap-1">
                      <span className="text-[11px] mr-1" style={{ color: 'var(--dim2)' }}>Rate helpfulness:</span>
                      {[1, 2, 3, 4, 5, 6, 7, 8, 9, 10].map((n) => (
                        <button
                          key={n}
                          type="button"
                          onClick={() => handleRate(post.id, n)}
                          className="min-w-[28px] min-h-[28px] rounded-md text-[11px] font-mono-tabular font-semibold border cursor-pointer"
                          style={{
                            borderColor: myRating === n ? 'var(--accent)' : 'var(--line)',
                            backgroundColor: myRating === n ? 'var(--accent)' : 'transparent',
                            color: myRating === n ? 'var(--on-accent)' : 'var(--dim)',
                          }}
                        >
                          {n}
                        </button>
                      ))}
                    </div>

                    {/* Moderator Controls */}
                    {isMod && (
                      <div className="flex flex-wrap items-center gap-2 pt-1 border-t" style={{ borderColor: 'var(--line)' }}>
                        <button
                          type="button"
                          onClick={() => updatePostStatus(post.id, 'approved')}
                          className="min-h-[32px] px-2.5 rounded-lg text-[11px] font-semibold flex items-center gap-1 border cursor-pointer"
                          style={{ borderColor: 'var(--accent2)', color: 'var(--accent2)' }}
                        >
                          <CheckCircle2 className="w-3.5 h-3.5" /> Approve
                        </button>
                        <button
                          type="button"
                          onClick={() => updatePostStatus(post.id, 'hidden')}
                          className="min-h-[32px] px-2.5 rounded-lg text-[11px] font-semibold flex items-center gap-1 border cursor-pointer"
                          style={{ borderColor: 'var(--warning)', color: 'var(--warning)' }}
                        >
                          <EyeOff className="w-3.5 h-3.5" /> Hide
                        </button>
                        <button
                          type="button"
                          onClick={() => deletePost(post.id)}
                          className="min-h-[32px] px-2.5 rounded-lg text-[11px] font-semibold flex items-center gap-1 border cursor-pointer"
                          style={{ borderColor: 'var(--danger)', color: 'var(--danger)' }}
                        >
                          <Trash2 className="w-3.5 h-3.5" /> Delete
                        </button>
                      </div>
                    )}

                    {/* Comments */}
                    {post.comments.length > 0 && (
                      <div className="space-y-1.5 pt-2 border-t" style={{ borderColor: 'var(--line)' }}>
                        {post.comments
                          .filter((c) => isMod || c.status === 'approved' || c.authorUid === activeUser?.uid)
                          .map((c) => (
                            <div key={c.id} className="text-xs pl-3 border-l-2" style={{ borderColor: 'var(--line2)' }}>
                              <span className="font-semibold" style={{ color: 'var(--txt)' }}>{c.authorName}: </span>
                              <span style={{ color: 'var(--dim)' }}>{c.body}</span>
                              {c.status !== 'approved' && (
                                <span className="ml-2 text-[10px]" style={{ color: 'var(--warning)' }}>({c.status})</span>
                              )}
                            </div>
                          ))}
                      </div>
                    )}

                    {activeUser && (
                      <div className="flex gap-2 pt-1">
                        <input
                          type="text"
                          value={commentDrafts[post.id] ?? ''}
                          onChange={(e) => setCommentDrafts((prev) => ({ ...prev, [post.id]: e.target.value }))}
                          placeholder="Add a reply..."
                          className="flex-1 min-h-[38px] rounded-lg border px-3 text-xs bg-transparent"
                          style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
                        />
                        <button
                          type="button"
                          onClick={() => handleAddComment(post.id)}
                          className="min-h-[38px] px-3 rounded-lg text-xs font-semibold border cursor-pointer"
                          style={{ borderColor: 'var(--line2)', color: 'var(--accent2)' }}
                        >
                          Reply
                        </button>
                      </div>
                    )}
                  </article>
                );
              })}
            </div>
          )}
        </div>
      ) : (
        <div className="space-y-5">
          {!isMod ? (
            <div className="rounded-xl border border-dashed p-6 text-center text-sm" style={{ borderColor: 'var(--line)', color: 'var(--dim)' }}>
              Sign in as a <strong>Moderator</strong> or <strong>Admin</strong> to manage community safety, alerts, write-ups, and global radio streams.
            </div>
          ) : (
            <>
              {/* Admin Alert Broadcast */}
              {isAdmin && (
                <div className="rounded-xl border p-4 space-y-3" style={{ borderColor: 'var(--line)', backgroundColor: 'var(--card2)' }}>
                  <div className="flex items-center justify-between gap-2">
                    <h3 className="text-sm font-bold flex items-center gap-2" style={{ color: 'var(--txt)' }}>
                      <ShieldAlert className="w-4 h-4" style={{ color: 'var(--warning)' }} />
                      Urgency Alert Banner (L1–L3)
                    </h3>
                    <span className="text-xs flex items-center gap-1" style={{ color: isUnlocked ? 'var(--accent2)' : 'var(--dim2)' }}>
                      {isUnlocked ? <Unlock className="w-3.5 h-3.5" /> : <Lock className="w-3.5 h-3.5" />}
                      {isUnlocked ? 'Unlocked' : 'Locked'}
                    </span>
                  </div>
                  {!isUnlocked ? (
                    <div className="flex flex-wrap gap-2">
                      <input
                        type="password"
                        value={passcodeInput}
                        onChange={(e) => setPasscodeInput(e.target.value)}
                        placeholder={forumConfig.passcodeHash ? 'Enter admin passcode' : 'Create passcode (4+ chars)'}
                        className="flex-1 min-h-[40px] rounded-xl border px-3 text-xs bg-transparent"
                        style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
                      />
                      <button
                        type="button"
                        onClick={handleUnlockAlertControls}
                        className="min-h-[40px] px-4 rounded-xl text-xs font-bold cursor-pointer"
                        style={{ backgroundColor: 'var(--accent)', color: 'var(--on-accent)' }}
                      >
                        {forumConfig.passcodeHash ? 'Unlock' : 'Set & Unlock'}
                      </button>
                    </div>
                  ) : (
                    <div className="space-y-2.5">
                      <div className="flex flex-wrap gap-2">
                        {[0, 1, 2, 3].map((lvl) => (
                          <button
                            key={lvl}
                            type="button"
                            onClick={() => setAlertLevelDraft(lvl)}
                            className="min-h-[36px] px-3 rounded-lg text-xs font-semibold border cursor-pointer"
                            style={{
                              borderColor: alertLevelDraft === lvl ? ALERT_LABELS[lvl].color : 'var(--line)',
                              backgroundColor: alertLevelDraft === lvl ? `color-mix(in srgb, ${ALERT_LABELS[lvl].color} 18%, transparent)` : 'transparent',
                              color: alertLevelDraft === lvl ? ALERT_LABELS[lvl].color : 'var(--dim)',
                            }}
                          >
                            {lvl === 0 ? 'Clear' : `Level ${lvl}`}
                          </button>
                        ))}
                      </div>
                      <input
                        type="text"
                        value={alertMsgDraft}
                        onChange={(e) => setAlertMsgDraft(e.target.value)}
                        placeholder="Alert banner message (e.g., Avoid 25th St & Ocoee due to road closure)"
                        className="w-full min-h-[40px] rounded-xl border px-3 text-xs bg-transparent"
                        style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
                      />
                      <button
                        type="button"
                        onClick={handleBroadcastAlert}
                        className="min-h-[40px] px-4 rounded-xl text-xs font-bold cursor-pointer"
                        style={{ backgroundColor: 'var(--warning)', color: '#050505' }}
                      >
                        Publish Banner
                      </button>
                    </div>
                  )}
                </div>
              )}

              {/* Moderator Write-Up Submission */}
              <form onSubmit={handleSubmitWriteUp} className="rounded-xl border p-4 space-y-3" style={{ borderColor: 'var(--line)', backgroundColor: 'var(--card2)' }}>
                <h3 className="text-sm font-bold" style={{ color: 'var(--txt)' }}>Submit Moderator Write-Up</h3>
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                  <select
                    value={writeUpTargetUid}
                    onChange={(e) => setWriteUpTargetUid(e.target.value)}
                    className="min-h-[40px] rounded-xl border px-3 text-xs"
                    style={{ backgroundColor: 'var(--bg2)', borderColor: 'var(--line)', color: 'var(--txt)' }}
                  >
                    <option value="">Select user…</option>
                    {users.map((u) => (
                      <option key={u.uid} value={u.uid}>
                        {u.displayName} ({u.role})
                      </option>
                    ))}
                  </select>
                  <select
                    value={writeUpCategory}
                    onChange={(e) => setWriteUpCategory(e.target.value)}
                    className="min-h-[40px] rounded-xl border px-3 text-xs"
                    style={{ backgroundColor: 'var(--bg2)', borderColor: 'var(--line)', color: 'var(--txt)' }}
                  >
                    <option>Harassment / Spam</option>
                    <option>False Emergency Report</option>
                    <option>Privacy Violation</option>
                    <option>Other Misconduct</option>
                  </select>
                </div>
                <div className="flex gap-2">
                  <input
                    type="text"
                    value={writeUpReason}
                    onChange={(e) => setWriteUpReason(e.target.value)}
                    placeholder="Reason for write-up..."
                    className="flex-1 min-h-[40px] rounded-xl border px-3 text-xs bg-transparent"
                    style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
                  />
                  <button
                    type="submit"
                    className="min-h-[40px] px-4 rounded-xl text-xs font-bold cursor-pointer"
                    style={{ backgroundColor: 'var(--danger)', color: '#fff' }}
                  >
                    Send
                  </button>
                </div>
              </form>

              {/* Admin Queues */}
              {isAdmin && (
                <>
                  <div className="rounded-xl border p-4 space-y-3" style={{ borderColor: 'var(--line)', backgroundColor: 'var(--card2)' }}>
                    <h3 className="text-sm font-bold" style={{ color: 'var(--txt)' }}>
                      Pending Write-Ups ({pendingWriteUps.length})
                    </h3>
                    {pendingWriteUps.length === 0 ? (
                      <p className="text-xs" style={{ color: 'var(--dim2)' }}>No pending write-ups.</p>
                    ) : (
                      pendingWriteUps.map((wu) => (
                        <div key={wu.id} className="rounded-lg border p-3 flex flex-wrap items-center justify-between gap-2" style={{ borderColor: 'var(--line)' }}>
                          <div className="text-xs">
                            <p className="font-bold" style={{ color: 'var(--txt)' }}>{wu.targetName} · {wu.category}</p>
                            <p style={{ color: 'var(--dim)' }}>{wu.reason} — by {wu.reporterName}</p>
                          </div>
                          <div className="flex gap-2">
                            <button
                              type="button"
                              onClick={() => handleResolveWriteUp(wu, 'approved_ban')}
                              className="min-h-[34px] px-3 rounded-lg text-xs font-semibold cursor-pointer"
                              style={{ backgroundColor: 'var(--danger)', color: '#fff' }}
                            >
                              Ban User
                            </button>
                            <button
                              type="button"
                              onClick={() => handleResolveWriteUp(wu, 'dismissed')}
                              className="min-h-[34px] px-3 rounded-lg text-xs font-semibold border cursor-pointer"
                              style={{ borderColor: 'var(--line)', color: 'var(--dim)' }}
                            >
                              Dismiss
                            </button>
                          </div>
                        </div>
                      ))
                    )}
                  </div>

                  {/* User Role Manager */}
                  <div className="rounded-xl border p-4 space-y-2" style={{ borderColor: 'var(--line)', backgroundColor: 'var(--card2)' }}>
                    <h3 className="text-sm font-bold" style={{ color: 'var(--txt)' }}>Users &amp; Roles</h3>
                    <div className="space-y-2">
                      {users.map((u) => (
                        <div key={u.uid} className="flex flex-wrap items-center justify-between gap-2 py-2 border-b text-xs" style={{ borderColor: 'var(--line)' }}>
                          <div>
                            <p className="font-semibold" style={{ color: 'var(--txt)' }}>
                              {u.displayName} {u.isBanned && <span style={{ color: 'var(--danger)' }}>(BANNED)</span>}
                            </p>
                            <p style={{ color: 'var(--dim2)' }}>{u.email}</p>
                          </div>
                          <div className="flex items-center gap-2">
                            <select
                              value={u.role}
                              onChange={(e) => handleUpdateUserRole(u.uid, e.target.value as UserRole)}
                              className="min-h-[34px] rounded-lg border px-2 text-xs"
                              style={{ backgroundColor: 'var(--bg2)', borderColor: 'var(--line)', color: 'var(--txt)' }}
                            >
                              <option value="user">user</option>
                              <option value="moderator">moderator</option>
                              <option value="admin">admin</option>
                            </select>
                            {u.uid !== 'admin-local' && (
                              <button
                                type="button"
                                onClick={() => handleToggleBan(u.uid)}
                                className="min-h-[34px] px-2.5 rounded-lg border flex items-center gap-1 cursor-pointer"
                                style={{ borderColor: 'var(--danger)', color: 'var(--danger)' }}
                              >
                                <Ban className="w-3.5 h-3.5" /> {u.isBanned ? 'Unban' : 'Ban'}
                              </button>
                            )}
                          </div>
                        </div>
                      ))}
                    </div>
                  </div>

                  {/* Global Radio Sources Publisher */}
                  <div className="rounded-xl border p-4 space-y-3" style={{ borderColor: 'var(--line)', backgroundColor: 'var(--card2)' }}>
                    <h3 className="text-sm font-bold flex items-center gap-2" style={{ color: 'var(--txt)' }}>
                      <Radio className="w-4 h-4" style={{ color: 'var(--accent2)' }} />
                      Publish Radio Sources
                    </h3>
                    <form onSubmit={handleAddGlobalSource} className="grid grid-cols-1 sm:grid-cols-4 gap-2">
                      <input
                        type="text"
                        value={srcName}
                        onChange={(e) => setSrcName(e.target.value)}
                        placeholder="Agency name"
                        className="min-h-[40px] rounded-xl border px-3 text-xs bg-transparent"
                        style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
                      />
                      <input
                        type="url"
                        value={srcUrl}
                        onChange={(e) => setSrcUrl(e.target.value)}
                        placeholder="https://.../stream.m3u8"
                        className="sm:col-span-2 min-h-[40px] rounded-xl border px-3 text-xs bg-transparent"
                        style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
                      />
                      <button
                        type="submit"
                        className="min-h-[40px] px-4 rounded-xl text-xs font-bold cursor-pointer"
                        style={{ backgroundColor: 'var(--accent2)', color: 'var(--on-accent)' }}
                      >
                        Publish
                      </button>
                    </form>
                    <input
                      type="text"
                      value={srcTags}
                      onChange={(e) => setSrcTags(e.target.value)}
                      placeholder="Tags (e.g., Cleveland TN, Fire, Police)"
                      className="w-full min-h-[36px] rounded-lg border px-3 text-xs bg-transparent"
                      style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
                    />
                    {feeds.length > 0 && (
                      <div className="space-y-1.5 pt-1">
                        {feeds.map((f) => (
                          <div key={f.id} className="flex items-center justify-between gap-2 text-xs py-1">
                            <span className="truncate" style={{ color: 'var(--dim)' }}>{f.name} · {f.streamUrl}</span>
                            <button
                              type="button"
                              onClick={() => onDeleteGlobalFeed(f.id)}
                              className="text-xs px-2 py-1 rounded border cursor-pointer shrink-0"
                              style={{ borderColor: 'var(--danger)', color: 'var(--danger)' }}
                            >
                              Remove
                            </button>
                          </div>
                        ))}
                      </div>
                    )}
                  </div>
                </>
              )}
            </>
          )}
        </div>
      )}
    </section>
  );
};
